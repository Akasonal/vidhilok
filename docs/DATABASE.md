# Vidhilok (विधिलोक) — Database Design

| | |
|---|---|
| Version | **1.0** |
| Date | 22 Dec 2026 |
| Owner | Akhil Anand |
| Status | Matches the live databases (migrations `core/0001`, `content/0001`, `content/0002`, `logs/0001`). |
| Related | [PRD](PRD.md) · [Engineering Requirements](ENGINEERING.md) · [API Design](API.md) |

**How to read this document:** section 1 explains where the data lives and the rules every table follows. Sections 3–5 describe each table: what it holds, its columns and the rules the database itself enforces. Section 6 shows how the main processes move through the tables. Sections 7–9 cover privacy, size and how changes are made.

---

## 1. Where the data lives

Vidhilok uses **Cloudflare D1** (SQLite databases run by Cloudflare). There are three databases, kept apart by the kind of data and how often it changes:

| Database | Binding (in code) | Holds | Expected size at 20k users |
|---|---|---|---|
| `vidhilok-core` | `DB_CORE` | People, Panditji, consultations, bookings, money, feedback, compliance | ~150 MB |
| `vidhilok-content` | `DB_CONTENT` | Books and verses, festivals, services and prices, card templates, FAQs | ~50 MB |
| `vidhilok-logs` | `DB_LOGS` | Audit trail, notifications sent, daily metrics | ~100 MB (older than a year archived) |

Each database can grow to 500 MB on the free plan. Location: Asia-Pacific. Only the API can reach them (no public address, no password).

**Also used (not D1):**

- **KV cache** (`CACHE`): service switches per city, cached price lists, health ping.
- **Firebase Authentication**: Google sign-in accounts. Our database keeps only the Firebase user id (`firebase_uid`), not passwords.
- **Google Drive** (private folder): encrypted backups; Panditji documents if any are ever needed (only a file id would be kept in D1).

### 1.1 Rules every table follows

| Rule | Example |
|---|---|
| Ids are text, created by the API, sortable by time | `mjh3k2x0a7b9c1d2e3f` |
| Times are whole milliseconds since 1 Jan 1970 (UTC) | `created_at = 1766400000000`; shown in Indian time in the app |
| Money is whole **paise**, never decimals | ₹1,001 → `100100` |
| Text shown to users is JSON with one entry per language | `{"mai":"…","hi":"…","en":"…"}` |
| Flexible data in JSON columns, always checked as valid JSON | `profile`, `summary`, `names` |
| Columns ending in `_enc` hold encrypted text | `phone_enc`, `address_enc`, `payout_upi_enc` |
| Allowed values are listed in the table itself (`CHECK`) | `status IN ('active','pending',…)` |
| Rows are not deleted for business records; a status or `deleted_at` marks them | Account deletion erases personal fields but keeps payment rows (law) |

---

## 2. How the tables connect

```
                                   ┌──────────────┐
             ┌────────────────────►│    users     │◄───────────────────────┐
             │                     └──────┬───────┘                        │
             │        ┌───────────────────┼───────────────────┬────────────┤
             │        ▼                   ▼                   ▼            │
        consents   panditji ──► photos   availability   role_change_requests
                      │
   consultations ◄────┤ (family_id, panditji_id → users)
        │             │
        ▼             ▼
     bookings ──► booking_events
        │  ├────► payments ──► refunds
        │  └────► payouts (panditji)
        │
   group_puja_events ──► group_puja_enrolments ──► payments
        │
   feedback · reports · grievances · data_requests (→ users)

 content DB:  books ──► chapters ──► verses (+ verses_fts search)
              services ──► prices (per city tier)     festivals · card_templates · faqs
 logs DB:     audit_log · notifications_log · daily_metrics
```

`bookings.service_id` refers to `services.id` in the content database. D1 can't enforce a link across databases, so the API checks it when a booking is created.

---

## 3. Core database (`vidhilok-core`)

### 3.1 `users` — every account (Devotee or Panditji)

| Column | Type | Rules / meaning |
|---|---|---|
| `id` | text | Primary key |
| `firebase_uid` | text | Unique; links to the Google sign-in |
| `role` | text | `devotee` or `panditji` — one role per account (R-ROLE-1) |
| `status` | text | `active`, `pending`, `verified`, `rejected`, `suspended`, `deactivated`. Devotees start `active`; Panditji start `pending`. |
| `language` | text | `mai`, `hi`, `en` |
| `city` | text | City id from the API's city list (e.g. `darbhanga`, `noida`, `other`) |
| `city_tier` | text | `delhi_ncr`, `patna`, `bihar_other`, `other` — decides prices |
| `phone_enc` | text | Encrypted (AES-GCM, Worker secret `PHONE_KEY`); required in the profile since v0.5 |
| `birth_year` | integer | 1900–2100 |
| `is_minor` | 0/1 | 1 if the user said they are under 18 |
| `parent_consent_at` | time | When a parent approved (R-AGE-1) |
| `profession` | text | Optional, analytics only (R-PROF-1) |
| `profile` | JSON | `name`, `gender`, `native_place`, `gotra`; later family members, addresses (encrypted inside) |
| `on_time_bookings` | integer | Counts towards Vishwasniya Parivar |
| `vishwasniya` | 0/1 | 1 after 2 bookings paid on time (R-TRUST-1) |
| `created_at`, `updated_at` | time | |
| `deleted_at` | time | Set when the account is deleted |

Indexes: `(role, status)`, `(city_tier, city)`.

### 3.2 `consents` — what each person agreed to

One row per purpose per decision, so the full history is kept (R-CONSENT-1).

| Column | Rules / meaning |
|---|---|
| `user_id` | → `users` |
| `purpose` | `account`, `bookings_payments`, `reminders`, `profession_analytics`, `app_analytics`, `parent_consent`, `aadhaar_verification` |
| `granted` | 1 = yes, 0 = no |
| `notice_version` | Version of the consent text shown (e.g. `2026-12-22`) |
| `given_by` | For parent consent: who gave it |
| `at` | When |

Written at sign-up: account and bookings (always yes), reminders, app analytics, profession (devotees), Aadhaar verification (Panditji).

### 3.3 `panditji` — extra details for Panditji accounts

| Column | Rules / meaning |
|---|---|
| `user_id` | Primary key, → `users` |
| `traditions`, `languages`, `service_ids`, `areas` | JSON lists |
| `experience_years`, `intro` | Intro is JSON per language |
| `has_photo` | 0/1 — photo is mandatory |
| `aadhaar_last4` | Exactly 4 characters, never the full number (R-PAN-ID-5) |
| `aadhaar_verified_at` | When Aadhaar was verified |
| `knowledge_check_at`, `_by`, `_pass`, `_notes` | Call with the lead Panditji chosen by the admin |
| `payout_upi_enc` | Encrypted payout UPI/bank detail |
| `reliability_score` | Starts at 1.0 (R-PAN-ID-3) |
| `consultations_given` | Raises preference for bookings (R-CON-7) |
| `rating_sum`, `rating_count` | For the average rating |
| `verified_at`, `verified_by` | Verification |

**Database rule:** a Panditji can be verified only if `has_photo = 1`, Aadhaar is verified and the knowledge check passed (PRD F16). The database refuses anything else.

### 3.4 `photos`, `availability`, `role_change_requests`

| Table | Holds | Rules |
|---|---|---|
| `photos` | One profile photo per user, WebP | ≤ 60 KB (target 30 KB) |
| `availability` | Panditji weekly hours and blocked dates (JSON) | One row per Panditji |
| `role_change_requests` | Requests to switch role (R-ROLE-1) | `open`, `approved`, `rejected`; who decided |

### 3.5 `consultations` — free consultations (F6)

| Column | Rules / meaning |
|---|---|
| `family_id`, `panditji_id` | → `users` |
| `topic` | `puja_guidance`, `sanskar`, `festival`, `other` |
| `note`, `language`, `slot_start` | |
| `status` | `booked`, `in_call`, `completed`, `missed_family`, `missed_panditji`, `cancelled` |
| `call_started_at`, `call_ended_at` | No time limit (R-CON-1) |
| `summary` | JSON: suggested puja, date window, notes (R-CON-4) |
| `followups_sent` | 0–2 (R-CON-5) |
| `followups_stopped` | Family stopped them |

The "1 free per family per month" rule (R-CON-2) is checked by the API.

### 3.6 `bookings` — Panditji at Home and Brahman Bhoj (F7, F10)

| Column | Rules / meaning |
|---|---|
| `kind` | `home_puja` or `brahman_bhoj` |
| `family_id`, `panditji_id` | Panditji is empty until the admin assigns (R-ASSIGN-1) |
| `service_id` | → content `services` |
| `consultation_id` | If the request came from a consultation summary |
| `city`, `city_tier` | Booking cities only: `delhi_ncr`, `patna`, `bihar_other` |
| `address_enc` | Encrypted |
| `puja_start`, `size` | `small` or `large` |
| `brahman_count` | 5, 7, 11 or 21 for Brahman Bhoj |
| `status` | `requested`, `assigned`, `confirmed`, `arrived`, `payment_pending`, `in_progress`, `completed`, `cancelled`, `cancelled_unpaid` |
| `dakshina_paise` | Includes Vidhilok's margin |
| `margin_paise` | Can't be more than the dakshina (R-MARGIN-1) |
| `travel_paise`, `kit_paise` | |
| `token_paise` | Only 0, 25100 (₹251) or 100100 (₹1,001) |
| `token_waived` | 1 for Vishwasniya Parivar |
| `total_paise` | **Calculated by the database**: dakshina + travel + kit |
| `balance_paise` | **Calculated by the database**: dakshina + travel − token (unless waived) |
| `reschedules` | Always 0: the date of a booking cannot be changed since 25 Dec 2026 (R-PAY-5) |
| `kit_decision` | JSON: who buys and brings the kit (R-KIT-2) |
| `unpaid_alert_at` | When "Payment not received" was tapped (R-PAY-8) |

**Database rules:** token amount from the allowed list; Brahman Bhoj is always Large; money never negative. Indexes on family, Panditji and status with puja time.

### 3.7 `booking_events` — history of every booking

One row per status change: from, to, who (`actor_id`), note, when. Never edited.

### 3.8 Group Puja (F8)

| Table | Holds | Rules |
|---|---|---|
| `group_puja_events` | Title and temple (per language), city, Panditji, start, prices, live and backup links, status | Single ₹151–251, couple ₹251–351, family ₹501 (R-GP-1). Status `open`, `closed`, `live`, `done`, `cancelled`. |
| `group_puja_enrolments` | Family, plan, names and gotra (JSON), amount, status | One enrolment per family per event |

### 3.9 Money

| Table | Holds | Rules |
|---|---|---|
| `payments` | Every amount paid in: token, kit, balance, group puja | Method `upi`; status `pending` → `confirmed` by an admin (`confirmed_by`). Belongs to **either** a booking **or** an enrolment, never both. A UPI reference can appear only once. |
| `refunds` | Money paid back | Reason from a fixed list: cancelled in time, Panditji cancelled, no Panditji, event cancelled, kit removed, emergency. Status `pending` → `sent` with UPI reference. |
| `payouts` | Money owed to a Panditji | Reason `puja_completed` or `token_compensation`; `due_by` within 3 days (R-PAY-9); only one payout per booking per reason. |

### 3.10 Feedback, safety and compliance

| Table | Holds | Rules |
|---|---|---|
| `feedback` | Stars for Panditji (1–5) and for Vidhilok (1–5), tags, comment, one Panditji reply | Moderated: `pending`, `approved`, `hidden` (R-FB-2). One per person per booking or consultation. |
| `reports` | Reports about a person, booking or comment | `open`, `action_taken`, `dismissed` (R-SAFE-3) |
| `grievances` | Complaints to the Grievance Officer | Acknowledge within 24 h, resolve within 15 days (IT Rules 2021) |
| `data_requests` | Export, correction, deletion requests | Deletion within 30 days |

---

## 4. Content database (`vidhilok-content`)

| Table | Holds | Notes |
|---|---|---|
| `books` | Hanuman Chalisa, Durga Saptashati, Bhagavad Gita… | `source` and `checked_by` recorded for each book (R-LIB-2); `draft` / `published` |
| `chapters` | Chapters of a book | Unique number within a book |
| `verses` | Each verse: Devanagari original, Roman transliteration, meaning (R2) | Permanent id like `bhagavad-gita.02.047` (needed for Sahayak) |
| `verses_fts` | Full-text search index | Kept in step with `verses` automatically; searches Devanagari and Roman |
| `festivals` | Mithila festivals and vrats | `rule` (JSON) says how the date is found from the panchang; editable by admin |
| `services` | The puja catalogue (18 services seeded) | `size` is **calculated**: Large if Brahman Bhoj or longer than 180 minutes (R-SIZE-1) |
| `prices` | Price per service per city tier | Dakshina (includes margin), margin, kit price. 54 rows seeded (18 × 3 tiers) from PRD section 13. |
| `card_templates` | Shubhkamna card designs | Image from Cloudflare Pages |
| `faqs` | Help questions and answers | Per language |

---

## 5. Logs database (`vidhilok-logs`)

| Table | Holds | Notes |
|---|---|---|
| `audit_log` | Every admin action and money change: who, what, target, details, when | No secrets, no full phone or address |
| `notifications_log` | Every notification sent, failed or skipped (opted out) | A reminder can be sent only once per person per item (unique rule) |
| `daily_metrics` | One number per metric per day (IST) | Sign-ups, bookings, free-tier usage… |

Rows older than a year are archived to the backup and removed.

---

## 6. How the main processes use the tables

### 6.1 Sign-up (built)
1. App sends role, language, consent choices and profile to `POST /v1/register`.
2. In one all-or-nothing write: a `users` row and one `consents` row per purpose.
3. A second attempt for the same Google account is refused (`firebase_uid` is unique).

### 6.2 Booking a puja (planned)
1. `bookings` row in `requested` with the price copied from `prices` (so later price changes don't affect it) + `payments` rows for token and kit (`pending`) + `booking_events` row.
2. Admin confirms the payments → `confirmed`; admin assigns a Panditji → `assigned`; Panditji accepts → `confirmed`.
3. Puja day: `arrived` → `payment_pending` (balance `payments` row) → balance confirmed → `in_progress` → `completed`.
4. On completion: `payouts` row (`puja_completed`, due in 3 days); `users.on_time_bookings` + 1; Vishwasniya after 2.
5. Unpaid (R-PAY-8): `unpaid_alert_at` set → 30 minutes later `cancelled_unpaid`, `payouts` row (`token_compensation`), family `vishwasniya = 0`.

### 6.3 Panditji verification (planned)
`panditji.has_photo` → `aadhaar_verified_at` + `aadhaar_last4` → knowledge check result → admin sets `verified_at` (allowed by the database only when all three are done) and `users.status = verified`.

---

## 7. Privacy classification

| Data | Where | Protection | Who can see |
|---|---|---|---|
| Name | `users.profile` | — | The person; admin; the other side of a confirmed booking |
| Phone | `users.phone_enc` | Encrypted | The person; admin. **Never** the other side. |
| Address | `bookings.address_enc`, `users.profile` | Encrypted | Admin; Panditji only from confirmation to 24 h after the puja |
| Profession | `users.profession` | Optional | Aggregated analytics only; never Panditji |
| Aadhaar | `panditji.aadhaar_last4` | Last 4 digits only | Admin |
| Payout UPI | `panditji.payout_upi_enc` | Encrypted | Admin |
| Consent history | `consents` | Kept as legal record | The person; admin |
| Payment records | `payments`, `refunds`, `payouts` | Kept after account deletion as the law requires | The person (own); admin |

**Account deletion:** personal fields (name, phone, addresses, photo, profession) are erased and `deleted_at` is set; money records and consent history stay.

---

## 8. Size and limits

| Table | Rows at 20k users (estimate) | Size |
|---|---|---|
| `users` | 20,000 | ~10 MB |
| `consents` | ~120,000 | ~15 MB |
| `photos` | ~2,000 Panditji × 30 KB | ~60 MB |
| `bookings` + `booking_events` | ~10,000 + 80,000 | ~25 MB |
| `payments`, `refunds`, `payouts` | ~40,000 | ~10 MB |
| `verses` + search index | ~5,000 (3 books), more later | ~20 MB |

All well inside 500 MB per database. A daily job records sizes and row reads/writes in `daily_metrics` and alerts at 70% of any limit.

---

## 9. Changing the database

- Every change is a numbered SQL file in `server/migrations/<database>/` (e.g. `core/0002_parent_consent.sql`), applied with `wrangler d1 migrations apply`, first to the local copy, then to the live database.
- Migrations only add or widen; columns are never dropped while an app version still uses them.
- Money and booking tables: after any change, the restore test is repeated (Engineering section 12).
- Before applying to the live database, the change is tested on a local copy with sample data.

| Migration | Database | What |
|---|---|---|
| `0001_initial` | core | The 18 core tables |
| `0001_initial` | content | Books, verses, search, festivals, services, prices, templates, FAQs |
| `0002_seed_services_prices` | content | 18 services, 54 prices (PRD section 13) |
| `0001_initial` | logs | Audit, notifications, metrics |

---

## 10. Useful read-only queries (admin)

Run in Cloudflare: **Storage & Databases → D1 → vidhilok-core → Console**.

**Consent answers, newest first (Indian time):**
```sql
SELECT json_extract(u.profile,'$.name') AS name, u.role, c.purpose,
       CASE c.granted WHEN 1 THEN 'YES' ELSE 'NO' END AS answer,
       datetime(c.at/1000,'unixepoch','+5 hours','+30 minutes') AS time_ist
FROM consents c JOIN users u ON u.id = c.user_id
ORDER BY c.at DESC;
```

**Accounts by role and city:**
```sql
SELECT role, status, city, count(*) AS people
FROM users WHERE deleted_at IS NULL
GROUP BY role, status, city ORDER BY people DESC;
```

---

## Change log

| Version | Date | Change |
|---|---|---|
| 1.0 | 22 Dec 2026 | First version, describing the live schema. |
