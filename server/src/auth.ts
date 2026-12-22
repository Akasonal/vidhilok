import { createMiddleware } from 'hono/factory';
import { createRemoteJWKSet, jwtVerify, type JWTPayload } from 'jose';

/**
 * Firebase login check.
 *
 * The app signs in with Google through Firebase and receives a signed "ID token".
 * It sends that token on every request as:  Authorization: Bearer <token>
 * Here we check, without calling any paid service, that the token:
 *   - was signed by Google's Firebase keys (fetched from Google and cached),
 *   - was issued for OUR Firebase project,
 *   - has not expired.
 * Only then does the request continue, with the caller's Firebase uid attached.
 */

const FIREBASE_JWKS = createRemoteJWKSet(
  new URL('https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com'),
);

export type FirebaseUser = {
  uid: string;
  email?: string;
  emailVerified: boolean;
  name?: string;
  signInProvider?: string;
};

export type AuthEnv = {
  Bindings: { FIREBASE_PROJECT_ID: string };
  Variables: { user: FirebaseUser };
};

export async function verifyFirebaseToken(token: string, projectId: string): Promise<FirebaseUser> {
  const { payload } = await jwtVerify(token, FIREBASE_JWKS, {
    issuer: `https://securetoken.google.com/${projectId}`,
    audience: projectId,
    algorithms: ['RS256'],
    clockTolerance: 30,
  });
  return toUser(payload);
}

function toUser(p: JWTPayload & Record<string, unknown>): FirebaseUser {
  if (!p.sub) throw new Error('token has no subject');
  const firebase = (p.firebase ?? {}) as { sign_in_provider?: string };
  return {
    uid: p.sub,
    email: typeof p.email === 'string' ? p.email : undefined,
    emailVerified: p.email_verified === true,
    name: typeof p.name === 'string' ? p.name : undefined,
    signInProvider: firebase.sign_in_provider,
  };
}

/** Middleware: rejects requests without a valid Firebase login. */
export const requireLogin = createMiddleware<AuthEnv>(async (c, next) => {
  const header = c.req.header('Authorization') ?? '';
  const token = header.startsWith('Bearer ') ? header.slice(7).trim() : '';
  if (!token) return c.json({ error: 'login_required' }, 401);
  try {
    c.set('user', await verifyFirebaseToken(token, c.env.FIREBASE_PROJECT_ID));
  } catch {
    return c.json({ error: 'invalid_login' }, 401);
  }
  await next();
});
