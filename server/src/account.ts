import { Hono } from 'hono';
import { requireLogin, type FirebaseUser } from './auth';
import { CITIES, findCity } from './cities';

type Bindings = { DB_CORE: D1Database; FIREBASE_PROJECT_ID: string };
type Env = { Bindings: Bindings; Variables: { user: FirebaseUser } };

export const PROFESSIONS = ['job', 'business', 'farming', 'student', 'homemaker', 'retired', 'other'] as const;
const LANGUAGES = ['mai', 'hi', 'en'] as const;
const ROLES = ['devotee', 'panditji'] as const;

/** Time-sortable id: 9 chars of time + 10 random chars (base36). */
export function newId(): string {
  const time = Date.now().toString(36).padStart(9, '0');
  const rand = Array.from(crypto.getRandomValues(new Uint8Array(10)), (b) => (b % 36).toString(36)).join('');
  return time + rand;
}

const oneOf = <T extends readonly string[]>(list: T, v: unknown): v is T[number] =>
  typeof v === 'string' && (list as readonly string[]).includes(v);

/** Trims and checks a display name: 2–60 characters, no control characters. */
function cleanName(v: unknown): string | null {
  if (typeof v !== 'string') return null;
  const name = v.replace(/\s+/g, ' ').trim();
  if (name.length < 2 || name.length > 60 || /[\u0000-\u001f<>]/.test(name)) return null;
  return name;
}

const USER_COLUMNS = `id, role, status, language, city, city_tier, profession, is_minor,
  json_extract(profile, '$.name') AS name`;

async function loadUser(db: D1Database, uid: string) {
  return db
    .prepare(`SELECT ${USER_COLUMNS} FROM users WHERE firebase_uid = ? AND deleted_at IS NULL`)
    .bind(uid)
    .first();
}

export const account = new Hono<Env>();

/** City list for the profile screen. Public; cached by phones and Cloudflare for a day. */
account.get('/v1/cities', (c) => {
  c.header('Cache-Control', 'public, max-age=86400');
  return c.json({ cities: CITIES.map(({ id, group, name }) => ({ id, group, name })) });
});

/** Who am I? `registered: false` tells the app to show the profile screen. */
account.get('/v1/me', requireLogin, async (c) => {
  const fb = c.get('user');
  const row = await loadUser(c.env.DB_CORE, fb.uid);
  if (!row) return c.json({ registered: false, google_name: fb.name ?? null });
  return c.json({ registered: true, user: row });
});

/**
 * Create the Vidhilok account after onboarding (role, consent, profile).
 * The user row and every consent record are written together or not at all.
 */
account.post('/v1/register', requireLogin, async (c) => {
  const fb = c.get('user');
  const body = await c.req.json<Record<string, unknown>>().catch(() => null);
  if (!body) return c.json({ error: 'invalid_body' }, 400);

  const name = cleanName(body.name);
  const city = findCity(body.city);
  const role = body.role;
  const language = body.language;
  const isAdult = body.is_adult === true;
  const consent = (body.consent ?? {}) as Record<string, unknown>;
  const noticeVersion = typeof consent.notice_version === 'string' ? consent.notice_version.slice(0, 20) : '';

  if (!name) return c.json({ error: 'invalid_name' }, 400);
  if (!city) return c.json({ error: 'invalid_city' }, 400);
  if (!oneOf(ROLES, role)) return c.json({ error: 'invalid_role' }, 400);
  if (!oneOf(LANGUAGES, language)) return c.json({ error: 'invalid_language' }, 400);
  if (!noticeVersion) return c.json({ error: 'consent_required' }, 400);
  if (role === 'panditji' && !isAdult) return c.json({ error: 'panditji_must_be_adult' }, 400);

  const professionConsent = role === 'devotee' && consent.profession_analytics === true;
  const profession = professionConsent && oneOf(PROFESSIONS, body.profession) ? body.profession : null;

  const db = c.env.DB_CORE;
  if (await loadUser(db, fb.uid)) return c.json({ error: 'already_registered' }, 409);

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
  try {
    await db.batch([
      db
        .prepare(
          `INSERT INTO users (id, firebase_uid, role, status, language, city, city_tier, is_minor, profession, profile, created_at, updated_at)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, json_object('name', ?), ?, ?)`,
        )
        .bind(userId, fb.uid, role, status, language, city.id, city.tier, isAdult ? 0 : 1, profession, name, now, now),
      ...purposes.map(([purpose, granted]) =>
        consentInsert.bind(newId(), userId, purpose, granted ? 1 : 0, noticeVersion, now),
      ),
    ]);
  } catch (err) {
    // Two taps at once: the second insert hits the UNIQUE firebase_uid rule.
    if (String(err).includes('UNIQUE')) return c.json({ error: 'already_registered' }, 409);
    throw err;
  }
  return c.json({ registered: true, user: await loadUser(db, fb.uid) }, 201);
});

/** Update my profile from the app: name, city, language, profession (any subset). */
account.patch('/v1/me', requireLogin, async (c) => {
  const fb = c.get('user');
  const body = await c.req.json<Record<string, unknown>>().catch(() => null);
  if (!body) return c.json({ error: 'invalid_body' }, 400);

  const db = c.env.DB_CORE;
  const current = await db
    .prepare('SELECT id, role FROM users WHERE firebase_uid = ? AND deleted_at IS NULL')
    .bind(fb.uid)
    .first<{ id: string; role: string }>();
  if (!current) return c.json({ error: 'not_registered' }, 404);

  const sets: string[] = [];
  const values: unknown[] = [];
  if ('name' in body) {
    const name = cleanName(body.name);
    if (!name) return c.json({ error: 'invalid_name' }, 400);
    sets.push("profile = json_set(profile, '$.name', ?)");
    values.push(name);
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
  if (sets.length > 0) {
    sets.push('updated_at = ?');
    values.push(Date.now());
    await db.prepare(`UPDATE users SET ${sets.join(', ')} WHERE id = ?`).bind(...values, current.id).run();
  }
  return c.json({ registered: true, user: await loadUser(db, fb.uid) });
});
