/**
 * One email, one role (PRD R-ROLE-1): an email joins either as a devotee or as a Panditji.
 * The only exception is the short list in DUAL_ROLE_EMAILS (comma separated), kept as a Worker
 * secret because this repository is public: `wrangler secret put DUAL_ROLE_EMAILS`.
 */
export const ROLES = ['devotee', 'panditji'] as const;
export type Role = (typeof ROLES)[number];

/** True only for a listed email that Google has verified. */
export function mayHoldBothRoles(fb: { email?: string; emailVerified: boolean }, list: string | undefined): boolean {
  const email = fb.email?.trim().toLowerCase();
  if (!email || !fb.emailVerified || !list) return false;
  return list.split(',').some((e) => e.trim().toLowerCase() === email);
}

/** The second account of a listed person is stored under "uid#role", so firebase_uid stays unique. */
const secondKey = (uid: string, role: Role) => `${uid}#${role}`;

/** The firebase_uid values that belong to this login. */
export const roleKeys = (uid: string, dual: boolean): string[] => (dual ? [uid, ...ROLES.map((r) => secondKey(uid, r))] : [uid]);

export const uidForNewAccount = (uid: string, role: Role, hasFirstAccount: boolean): string =>
  hasFirstAccount ? secondKey(uid, role) : uid;

/**
 * Which of [rows] (oldest first) answers a request for [asked]. One-role people always get their
 * one account. Two-role people get the asked one, or null if they have not joined in that role yet.
 */
export function pickAccount<T extends { role: string }>(rows: T[], asked: Role | null, dual: boolean): T | null {
  if (dual && asked) return rows.find((r) => r.role === asked) ?? null;
  return rows[0] ?? null;
}
