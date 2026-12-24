import { Hono, type Context } from 'hono';
import { requireLogin, type FirebaseUser } from './auth';
import { CITIES, findCity } from './cities';
import { ROLES, mayHoldBothRoles, pickAccount, roleKeys, uidForNewAccount, type Role } from './roles';

/** PHONE_KEY: 32 random bytes in base64, set with `wrangler secret put PHONE_KEY` (never in the repo). */
type Bindings = { DB_CORE: D1Database; FIREBASE_PROJECT_ID: string; PHONE_KEY?: string; DUAL_ROLE_EMAILS?: string };
type Env = { Bindings: Bindings; Variables: { user: FirebaseUser } };

export const PROFESSIONS = ['job', 'business', 'farming', 'student', 'homemaker', 'retired', 'other'] as const;
export const GENDERS = ['female', 'male', 'other'] as const;
const LANGUAGES = ['mai', 'hi', 'en'] as const;

/** Time-sortable id: 9 chars of time + 10 random chars (base36). */
export function newId(): string {
  const time = Date.now().toString(36).padStart(9, '0');
  const rand = Array.from(crypto.getRandomValues(new Uint8Array(10)), (b) => (b % 36).toString(36)).join('');
  return time + rand;
}

const oneOf = <T extends readonly string[]>(list: T, v: unknown): v is T[number] =>
  typeof v === 'string' && (list as readonly string[]).includes(v);

/** Trims and checks free text such as a name or a place: [min]–[max] characters, no control characters. */
function cleanText(v: unknown, min: number, max: number): string | null {
  if (typeof v !== 'string') return null;
  const text = v.replace(/\s+/g, ' ').trim();
  if (text.length < min || text.length > max || /[\u0000-\u001f<>]/.test(text)) return null;
  return text;
}

/** Indian mobile number: accepts "+91 98765 43210", "098765-43210" and so on; returns the 10 digits. */
function cleanPhone(v: unknown): string | null {
  if (typeof v !== 'string') return null;
  let digits = v.replace(/[\s\-()]/g, '');
  if (digits.startsWith('+91')) digits = digits.slice(3);
  else if (digits.length === 12 && digits.startsWith('91')) digits = digits.slice(2);
  else if (digits.length === 11 && digits.startsWith('0')) digits = digits.slice(1);
  return /^[6-9]\d{9}$/.test(digits) ? digits : null;
}

/** Birth year from 1920 up to 10 years ago (young devotees join with a parent's approval). */
function cleanBirthYear(v: unknown): number | null {
  const year = typeof v === 'number' ? v : typeof v === 'string' ? Number(v) : NaN;
  const now = new Date().getUTCFullYear();
  return Number.isInteger(year) && year >= 1920 && year <= now - 10 ? year : null;
}

/** Counted the careful way: someone born in [birthYear] may not have had this year's birthday yet. */
const isMinor = (birthYear: number) => new Date().getUTCFullYear() - birthYear <= 18;

// ───────── phone encryption (AES-GCM; the key lives only in the Worker secret) ─────────

const b64 = (bytes: Uint8Array) => btoa(String.fromCharCode(...bytes));
const unb64 = (text: string) => Uint8Array.from(atob(text), (ch) => ch.charCodeAt(0));

async function phoneKey(secret: string | undefined): Promise<CryptoKey | null> {
  if (!secret) return null;
  const raw = unb64(secret.trim());
  if (raw.length !== 32) return null;
  return crypto.subtle.importKey('raw', raw, 'AES-GCM', false, ['encrypt', 'decrypt']);
}

/** "v1:" + base64(12-byte iv + ciphertext). */
async function encryptPhone(key: CryptoKey, phone: string): Promise<string> {
  const iv = crypto.getRandomValues(new Uint8Array(12));
  const sealed = new Uint8Array(await crypto.subtle.encrypt({ name: 'AES-GCM', iv }, key, new TextEncoder().encode(phone)));
  const out = new Uint8Array(iv.length + sealed.length);
  out.set(iv);
  out.set(sealed, iv.length);
  return 'v1:' + b64(out);
}

async function decryptPhone(key: CryptoKey | null, enc: unknown): Promise<string | null> {
  if (!key || typeof enc !== 'string' || !enc.startsWith('v1:')) return null;
  try {
    const all = unb64(enc.slice(3));
    const plain = await crypto.subtle.decrypt({ name: 'AES-GCM', iv: all.slice(0, 12) }, key, all.slice(12));
    return new TextDecoder().decode(plain);
  } catch {
    return null;
  }
}

// ───────── reading the account ─────────

const USER_COLUMNS = `id, role, status, language, city, city_tier, profession, is_minor, birth_year, phone_enc,
  json_extract(profile, '$.name') AS name,
  json_extract(profile, '$.gender') AS gender,
  json_extract(profile, '$.native_place') AS native_place,
  json_extract(profile, '$.gotra') AS gotra`;

type UserRow = Record<string, unknown> & { id: string; role: string; phone_enc: string | null };

/**
 * The caller's account. Everyone has one, whatever role the app asks for. Only the people listed in
 * DUAL_ROLE_EMAILS can have two (R-ROLE-1 exception); for them the asked role picks which one.
 */
async function loadRow(db: D1Database, fb: FirebaseUser, asked: Role | null, dual: boolean): Promise<UserRow | null> {
  const keys = roleKeys(fb.uid, dual);
  const { results } = await db
    .prepare(`SELECT ${USER_COLUMNS} FROM users WHERE firebase_uid IN (${keys.map(() => '?').join(', ')}) AND deleted_at IS NULL ORDER BY created_at`)
    .bind(...keys)
    .all<UserRow>();
  return pickAccount(results, asked, dual);
}

/** The door the person came through: "X-Vidhilok-Role: devotee | panditji". Older apps do not send it. */
function askedRole(c: Context<Env>): Role | null {
  const v = c.req.header('X-Vidhilok-Role');
  return oneOf(ROLES, v) ? v : null;
}

/**
 * The account as the app sees it: the phone decrypted (only ever sent to its owner), the Google email
 * from the login token (not stored by us), and `complete`: false until every required field is filled.
 */
async function publicUser(row: UserRow, fb: FirebaseUser, key: CryptoKey | null, dual: boolean) {
  const { phone_enc, ...rest } = row;
  const complete = Boolean(rest.name && rest.city && phone_enc && rest.gender && rest.birth_year && rest.native_place);
  return { ...rest, phone: await decryptPhone(key, phone_enc), email: fb.email ?? null, complete, both_roles: dual };
}

type Extras = { phone?: string; gender?: string; birthYear?: number; nativePlace?: string; gotra?: string | null };

/** The newer profile fields, each only if present in [body]. Returns an error code or the cleaned values. */
function readExtras(body: Record<string, unknown>): { error: string } | { values: Extras } {
  const out: Extras = {};
  if ('phone' in body) {
    const phone = cleanPhone(body.phone);
    if (!phone) return { error: 'invalid_phone' };
    out.phone = phone;
  }
  if ('gender' in body) {
    if (!oneOf(GENDERS, body.gender)) return { error: 'invalid_gender' };
    out.gender = body.gender;
  }
  if ('birth_year' in body) {
    const year = cleanBirthYear(body.birth_year);
    if (!year) return { error: 'invalid_birth_year' };
    out.birthYear = year;
  }
  if ('native_place' in body) {
    const place = cleanText(body.native_place, 2, 80);
    if (!place) return { error: 'invalid_native_place' };
    out.nativePlace = place;
  }
  if ('gotra' in body) {
    if (body.gotra === null || body.gotra === '') {
      out.gotra = null;
    } else {
      const gotra = cleanText(body.gotra, 2, 40);
      if (!gotra) return { error: 'invalid_gotra' };
      out.gotra = gotra;
    }
  }
  return { values: out };
}

export const account = new Hono<Env>();

/** City list for the profile screen. Public; cached by phones and Cloudflare for a day. */
account.get('/v1/cities', (c) => {
  c.header('Cache-Control', 'public, max-age=86400');
  return c.json({ cities: CITIES.map(({ id, group, name }) => ({ id, group, name })) });
});

/** Who am I? `registered: false` → the app shows the profile screen; `complete: false` → it asks for the missing fields. */
account.get('/v1/me', requireLogin, async (c) => {
  const fb = c.get('user');
  const dual = mayHoldBothRoles(fb, c.env.DUAL_ROLE_EMAILS);
  const row = await loadRow(c.env.DB_CORE, fb, askedRole(c), dual);
  if (!row) return c.json({ registered: false, google_name: fb.name ?? null, email: fb.email ?? null });
  return c.json({ registered: true, user: await publicUser(row, fb, await phoneKey(c.env.PHONE_KEY), dual) });
});

/**
 * Create the Vidhilok account in one step: role, consent and the full profile.
 * With `skip_details: true` (the "Skip for now" button) only role, language and consent are needed:
 * any details sent are still checked and saved, the name falls back to the Google name, and the
 * account stays `complete: false` until the person fills in the rest from their profile.
 * The user row and every consent record are written together or not at all.
 */
account.post('/v1/register', requireLogin, async (c) => {
  const fb = c.get('user');
  const body = await c.req.json<Record<string, unknown>>().catch(() => null);
  if (!body) return c.json({ error: 'invalid_body' }, 400);

  const skip = body.skip_details === true;
  const name = cleanText(body.name, 2, 60) ?? (skip ? cleanText(fb.name, 2, 60) : null);
  const city = 'city' in body || !skip ? findCity(body.city) : null;
  const role = body.role;
  const language = body.language;
  const consent = (body.consent ?? {}) as Record<string, unknown>;
  const noticeVersion = typeof consent.notice_version === 'string' ? consent.notice_version.slice(0, 20) : '';

  if (!name && !skip) return c.json({ error: 'invalid_name' }, 400);
  if (!city && (!skip || 'city' in body)) return c.json({ error: 'invalid_city' }, 400);
  if (!oneOf(ROLES, role)) return c.json({ error: 'invalid_role' }, 400);
  if (!oneOf(LANGUAGES, language)) return c.json({ error: 'invalid_language' }, 400);
  if (!noticeVersion) return c.json({ error: 'consent_required' }, 400);

  const extras = readExtras(body);
  if ('error' in extras) return c.json({ error: extras.error }, 400);
  const { phone, gender, birthYear, nativePlace, gotra } = extras.values;
  if (!skip) {
    if (!phone) return c.json({ error: 'invalid_phone' }, 400);
    if (!gender) return c.json({ error: 'invalid_gender' }, 400);
    if (!birthYear) return c.json({ error: 'invalid_birth_year' }, 400);
    if (!nativePlace) return c.json({ error: 'invalid_native_place' }, 400);
  }
  const minor = birthYear ? isMinor(birthYear) : false;
  if (role === 'panditji' && minor) return c.json({ error: 'panditji_must_be_adult' }, 400);

  const key = await phoneKey(c.env.PHONE_KEY);
  if (!key && phone) return c.json({ error: 'phone_key_missing' }, 503);

  const professionConsent = role === 'devotee' && consent.profession_analytics === true;
  const profession = professionConsent && oneOf(PROFESSIONS, body.profession) ? body.profession : null;

  const db = c.env.DB_CORE;
  // One email, one role: a devotee's email cannot also join as a Panditji, nor the other way round.
  const dual = mayHoldBothRoles(fb, c.env.DUAL_ROLE_EMAILS);
  const existing = await loadRow(db, fb, null, false);
  const taken = dual ? await loadRow(db, fb, role, true) : existing;
  if (taken) return c.json({ error: taken.role === role ? 'already_registered' : 'other_role', role: taken.role }, 409);

  const now = Date.now();
  const userId = newId();
  // Panditji accounts wait for verification (photo, Aadhaar, knowledge check) before getting bookings.
  const status = role === 'panditji' ? 'pending' : 'active';
  const purposes: [string, boolean][] = [
    ['account', true],
    ['bookings_payments', true],
    ['reminders', consent.reminders === true],
    ['app_analytics', consent.app_analytics === true],
  ];
  if (role === 'devotee') purposes.push(['profession_analytics', professionConsent]);
  if (role === 'panditji') purposes.push(['aadhaar_verification', true]);

  const consentInsert = db.prepare(
    'INSERT INTO consents (id, user_id, purpose, granted, notice_version, at) VALUES (?, ?, ?, ?, ?, ?)',
  );
  const phoneEnc = phone && key ? await encryptPhone(key, phone) : null;
  try {
    await db.batch([
      db
        .prepare(
          `INSERT INTO users (id, firebase_uid, role, status, language, city, city_tier, phone_enc, birth_year, is_minor,
                              profession, profile, created_at, updated_at)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?,
                   json_object('name', ?, 'gender', ?, 'native_place', ?, 'gotra', ?), ?, ?)`,
        )
        .bind(
          userId, uidForNewAccount(fb.uid, role, existing !== null), role, status, language, city?.id ?? null, city?.tier ?? null, phoneEnc, birthYear ?? null,
          minor ? 1 : 0, profession, name ?? null, gender ?? null, nativePlace ?? null, gotra ?? null, now, now,
        ),
      ...purposes.map(([purpose, granted]) =>
        consentInsert.bind(newId(), userId, purpose, granted ? 1 : 0, noticeVersion, now),
      ),
    ]);
  } catch (err) {
    // Two taps at once: the second insert hits the UNIQUE firebase_uid rule.
    if (String(err).includes('UNIQUE')) return c.json({ error: 'already_registered' }, 409);
    throw err;
  }
  const row = await loadRow(db, fb, role, dual);
  return c.json({ registered: true, user: row && (await publicUser(row, fb, key, dual)) }, 201);
});

/** Update my profile: any of name, city, language, profession, phone, gender, birth_year, native_place, gotra. */
account.patch('/v1/me', requireLogin, async (c) => {
  const fb = c.get('user');
  const body = await c.req.json<Record<string, unknown>>().catch(() => null);
  if (!body) return c.json({ error: 'invalid_body' }, 400);

  const db = c.env.DB_CORE;
  const dual = mayHoldBothRoles(fb, c.env.DUAL_ROLE_EMAILS);
  const current = await loadRow(db, fb, askedRole(c), dual);
  if (!current) return c.json({ error: 'not_registered' }, 404);

  const extras = readExtras(body);
  if ('error' in extras) return c.json({ error: extras.error }, 400);
  const { phone, gender, birthYear, nativePlace, gotra } = extras.values;
  const key = await phoneKey(c.env.PHONE_KEY);
  if (phone && !key) return c.json({ error: 'phone_key_missing' }, 503);

  const sets: string[] = [];
  const values: unknown[] = [];
  // Profile JSON changes are collected and written with one json_set, so they cannot overwrite each other.
  const profile: [string, unknown][] = [];

  if ('name' in body) {
    const name = cleanText(body.name, 2, 60);
    if (!name) return c.json({ error: 'invalid_name' }, 400);
    profile.push(['name', name]);
  }
  if ('city' in body) {
    const city = findCity(body.city);
    if (!city) return c.json({ error: 'invalid_city' }, 400);
    sets.push('city = ?', 'city_tier = ?');
    values.push(city.id, city.tier);
  }
  if ('language' in body) {
    if (!oneOf(LANGUAGES, body.language)) return c.json({ error: 'invalid_language' }, 400);
    sets.push('language = ?');
    values.push(body.language);
  }
  if ('profession' in body && current.role === 'devotee') {
    if (body.profession !== null && !oneOf(PROFESSIONS, body.profession)) return c.json({ error: 'invalid_profession' }, 400);
    sets.push('profession = ?');
    values.push(body.profession);
  }
  if (birthYear) {
    if (current.role === 'panditji' && isMinor(birthYear)) return c.json({ error: 'panditji_must_be_adult' }, 400);
    sets.push('birth_year = ?', 'is_minor = ?');
    values.push(birthYear, isMinor(birthYear) ? 1 : 0);
  }
  if (phone && key) {
    sets.push('phone_enc = ?');
    values.push(await encryptPhone(key, phone));
  }
  if (gender) profile.push(['gender', gender]);
  if (nativePlace) profile.push(['native_place', nativePlace]);
  if (gotra !== undefined) profile.push(['gotra', gotra]);

  if (profile.length > 0) {
    sets.push(`profile = json_set(profile, ${profile.map(([k]) => `'$.${k}', ?`).join(', ')})`);
    values.push(...profile.map(([, v]) => v));
  }
  if (sets.length > 0) {
    sets.push('updated_at = ?');
    values.push(Date.now());
    await db.prepare(`UPDATE users SET ${sets.join(', ')} WHERE id = ?`).bind(...values, current.id).run();
  }
  const row = await loadRow(db, fb, askedRole(c), dual);
  return c.json({ registered: true, user: row && (await publicUser(row, fb, key, dual)) });
});
