import { Hono } from 'hono';
import { requireLogin, type FirebaseUser } from './auth';

type Bindings = {
  DB_CORE: D1Database;
  DB_CONTENT: D1Database;
  DB_LOGS: D1Database;
  CACHE: KVNamespace;
  FIREBASE_PROJECT_ID: string;
};

const app = new Hono<{ Bindings: Bindings; Variables: { user: FirebaseUser } }>();

app.get('/', (c) => c.json({ name: 'vidhilok-api', status: 'ok' }));

/**
 * Health check: proves the Worker can reach every database and the cache.
 * Returns only counts — never user data.
 */
app.get('/health', async (c) => {
  const started = Date.now();
  const [core, content, logs] = await Promise.all([
    c.env.DB_CORE.prepare("SELECT count(*) AS tables FROM sqlite_master WHERE type = 'table'").first<{ tables: number }>(),
    c.env.DB_CONTENT.prepare('SELECT count(*) AS services FROM services').first<{ services: number }>(),
    c.env.DB_LOGS.prepare("SELECT count(*) AS tables FROM sqlite_master WHERE type = 'table'").first<{ tables: number }>(),
  ]);
  const cacheOk = (await c.env.CACHE.get('health:ping')) !== null || (await c.env.CACHE.put('health:ping', '1', { expirationTtl: 3600 }), true);

  return c.json({
    status: 'ok',
    core_tables: core?.tables ?? 0,
    content_services: content?.services ?? 0,
    logs_tables: logs?.tables ?? 0,
    cache: cacheOk ? 'ok' : 'error',
    took_ms: Date.now() - started,
  });
});

/** Price list for one city tier — a first real endpoint, read-only and public. */
app.get('/v1/services', async (c) => {
  const tier = c.req.query('tier') ?? 'delhi_ncr';
  if (!['delhi_ncr', 'patna', 'bihar_other'].includes(tier)) {
    return c.json({ error: 'unknown_tier' }, 400);
  }
  const { results } = await c.env.DB_CONTENT.prepare(
    `SELECT s.id, s.kind, s.name, s.duration_min, s.size, p.dakshina_paise, p.kit_paise
       FROM services s JOIN prices p ON p.service_id = s.id
      WHERE s.active = 1 AND p.city_tier = ?
      ORDER BY s.sort_order`,
  )
    .bind(tier)
    .all();
  const services = results.map((r) => ({ ...r, name: JSON.parse(String(r.name)) }));
  c.header('Cache-Control', 'public, max-age=300');
  return c.json({ tier, services });
});

/**
 * Who am I? Needs a valid Firebase login.
 * Returns the Vidhilok account if onboarding is done, otherwise `registered: false`
 * so the app knows to show language → role → consent → profile.
 */
app.get('/v1/me', requireLogin, async (c) => {
  const fb = c.get('user');
  const row = await c.env.DB_CORE.prepare(
    'SELECT id, role, status, language, city, city_tier FROM users WHERE firebase_uid = ? AND deleted_at IS NULL',
  )
    .bind(fb.uid)
    .first();
  if (!row) return c.json({ registered: false, google_name: fb.name ?? null });
  return c.json({ registered: true, user: row });
});

app.notFound((c) => c.json({ error: 'not_found' }, 404));
app.onError((err, c) => {
  console.error(err);
  return c.json({ error: 'internal_error' }, 500);
});

export default app;
