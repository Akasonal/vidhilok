// The one-role rule (R-ROLE-1), run against the real SQL schema in memory.  node --test test/
import { test, before } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { DatabaseSync } from 'node:sqlite';
import { build } from 'esbuild';

/** The login check is replaced by "Bearer uid|email|verified"; everything else is the real code. */
const fakeAuth = `export const requireLogin = async (c, next) => {
  const [uid, email, ok] = (c.req.header('Authorization') ?? '').slice(7).split('|');
  c.set('user', { uid, email, emailVerified: ok === '1', name: 'Test Person' });
  await next();
};`;

let account;
before(async () => {
  const out = await build({
    entryPoints: ['src/account.ts'], bundle: true, write: false, format: 'esm', platform: 'node',
    plugins: [{
      name: 'fake-auth',
      setup(b) {
        b.onResolve({ filter: /^\.\/auth$/ }, () => ({ path: 'auth', namespace: 'fake' }));
        b.onLoad({ filter: /.*/, namespace: 'fake' }, () => ({ contents: fakeAuth }));
      },
    }],
  });
  ({ account } = await import('data:text/javascript;base64,' + Buffer.from(out.outputFiles[0].text).toString('base64')));
});

function d1() {
  const db = new DatabaseSync(':memory:');
  db.exec(readFileSync('migrations/core/0001_initial.sql', 'utf8'));
  const stmt = (sql, args = []) => ({
    bind: (...a) => stmt(sql, a),
    first: async () => db.prepare(sql).get(...args) ?? null,
    all: async () => ({ results: db.prepare(sql).all(...args) }),
    run: async () => db.prepare(sql).run(...args),
  });
  return { prepare: (sql) => stmt(sql), batch: async (list) => { for (const s of list) await s.run(); } };
}

const BOTH = 'both@example.com';
function world() {
  const env = { DB_CORE: d1(), FIREBASE_PROJECT_ID: 'x', DUAL_ROLE_EMAILS: ` ${BOTH.toUpperCase()} , other@example.com` };
  const call = async (method, path, who, body, role) => {
    const res = await account.request(path, {
      method, body: body && JSON.stringify(body),
      headers: { Authorization: `Bearer ${who}`, ...(role ? { 'X-Vidhilok-Role': role } : {}) },
    }, env);
    return { status: res.status, body: await res.json() };
  };
  const join = (who, role) => call('POST', '/v1/register', who, { role, language: 'hi', skip_details: true, consent: { notice_version: 't' } }, role);
  return { call, join };
}

for (const [first, second] of [['devotee', 'panditji'], ['panditji', 'devotee']]) {
  test(`an ordinary ${first} email cannot also join as ${second}`, async () => {
    const { call, join } = world();
    const who = 'u1|a@example.com|1';
    assert.equal((await join(who, first)).status, 201);
    const again = await join(who, second);
    assert.deepEqual([again.status, again.body.error, again.body.role], [409, 'other_role', first]);
    assert.equal((await join(who, first)).body.error, 'already_registered');
    const me = await call('GET', '/v1/me', who, null, second);
    assert.deepEqual([me.body.user.role, me.body.user.both_roles], [first, false]);
  });

  test(`the listed email can be ${first} and then ${second}, kept apart`, async () => {
    const { call, join } = world();
    const who = `u2|${BOTH}|1`;
    assert.equal((await join(who, first)).status, 201);
    assert.equal((await call('GET', '/v1/me', who, null, second)).body.registered, false);
    assert.equal((await join(who, second)).status, 201);
    assert.equal((await join(who, second)).body.error, 'already_registered');
    await call('PATCH', '/v1/me', who, { name: 'Only Second' }, second);
    const a = (await call('GET', '/v1/me', who, null, first)).body.user;
    const b = (await call('GET', '/v1/me', who, null, second)).body.user;
    assert.deepEqual([a.role, a.name, b.role, b.name, a.both_roles], [first, 'Test Person', second, 'Only Second', true]);
    assert.notEqual(a.id, b.id);
    // An older app sends no role: it gets the first account.
    assert.equal((await call('GET', '/v1/me', who)).body.user.role, first);
  });
}

test('the listed email must be verified by Google', async () => {
  const { join } = world();
  assert.equal((await join(`u3|${BOTH}|0`, 'devotee')).status, 201);
  assert.equal((await join(`u3|${BOTH}|0`, 'panditji')).body.error, 'other_role');
});
