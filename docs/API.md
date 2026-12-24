# Vidhilok (विधिलोक) — API Design

| | |
|---|---|
| Version | **1.0** |
| Date | 22 Dec 2026 |
| Owner | Akhil Anand |
| Status | Section 3 is live. Sections 4–6 are the agreed design, built step by step. |
| Related | [PRD](PRD.md) · [Engineering Requirements](ENGINEERING.md) · [Database Design](DATABASE.md) |

**How to read this document:** section 1 gives the rules every endpoint follows. Section 2 lists error codes. Section 3 describes the endpoints that are live today, with examples. Sections 4–6 list the endpoints still to build for devotees, Panditji and the admin, each linked to the PRD feature it serves.

---

## 1. Conventions

| Topic | Rule |
|---|---|
| Base address | `https://vidhilok-api.vidhilok-server.workers.dev` (a Vidhilok domain later) |
| Versions | Path starts with `/v1` (app) or `/admin/v1` (admin panel). Breaking changes get a new version. |
| Format | JSON in and out, UTF-8. Field names in `snake_case`. |
| Login | `Authorization: Bearer <Firebase ID token>` on every protected endpoint. The token expires after 1 hour; the app refreshes it and retries once on `401`. |
| Role | `X-Vidhilok-Role: devotee` or `panditji` (optional): which door the person came in by. It only matters for the few emails allowed both roles (R-ROLE-1); everyone else always gets their one account, whatever the header says. |
| Who may call | Set by the account's role and status in our database: **Public**, **Signed in** (any Google account), **Devotee**, **Panditji** (verified unless stated), **Admin**, **Lead Panditji**. |
| Money | Whole paise as integers (`25100` = ₹251). The server always calculates prices; the app never sends a price. |
| Time | Milliseconds since 1970 UTC as integers. The app shows Indian time. |
| Languages | Text for users comes as `{"mai": "…", "hi": "…", "en": "…"}`; the app picks the right one (fallback Hindi, then English). |
| Errors | HTTP status + `{"error": "<code>"}` (section 2). No internal details. |
| Creating things | `POST` endpoints that create bookings, payments or enrolments require an `Idempotency-Key` header (a random id from the app). Sending the same key again returns the first result instead of creating a duplicate. |
| Lists | Newest first; `?limit=` (default 20, max 50) and `?cursor=` from the previous response's `next_cursor`. |
| Caching | Public read-only data sends `Cache-Control` (prices 5 min, cities 1 day). |
| Rate limits | Sign-up, booking and payment reports are limited per user and per IP; over the limit → `429 too_many_requests`. |

---

## 2. Error codes

| HTTP | Code | Meaning |
|---|---|---|
| 400 | `invalid_body` | Body missing or not JSON |
| 400 | `invalid_name`, `invalid_city`, `invalid_role`, `invalid_language`, `invalid_profession` | A field is wrong |
| 400 | `consent_required` | Consent details missing |
| 400 | `panditji_must_be_adult` | Panditji answered "under 18" |
| 400 | `unknown_tier` | City tier not one of `delhi_ncr`, `patna`, `bihar_other` |
| 401 | `login_required` | No login token |
| 401 | `invalid_login` | Token expired, forged or for another project |
| 403 | `not_allowed` | Signed in, but this role/status may not do this |
| 404 | `not_registered` | Signed in with Google, but no Vidhilok account yet |
| 404 | `not_found` | No such item (or not yours) |
| 409 | `already_registered` | Account already exists for this Google account |
| 409 | `other_role` | This email already has an account of the other role (one email, one role) |
| 409 | `invalid_state` | Action not allowed in the item's current status (e.g. cancel a completed booking) |
| 409 | `limit_reached` | E.g. second free consultation this month (R-CON-2) |
| 409 | `service_off` | Service switched off in this city |
| 429 | `too_many_requests` | Rate limit |
| 500 | `internal_error` | Server fault; logged; safe to retry later |

---

## 3. Live endpoints

### 3.1 `GET /` — Public
Basic check that the API is running.
```json
{ "name": "vidhilok-api", "status": "ok" }
```

### 3.2 `GET /health` — Public
Checks that all three databases and the cache can be reached. Returns counts only, never user data.
```json
{ "status": "ok", "core_tables": 21, "content_services": 18, "logs_tables": 6, "cache": "ok", "took_ms": 42 }
```

### 3.3 `GET /v1/services?tier=<tier>` — Public · PRD F7, R-PRICE-1
The puja list with prices for one city tier (`delhi_ncr` default, `patna`, `bihar_other`). Cached 5 minutes.
```json
{
  "tier": "patna",
  "services": [
    { "id": "satyanarayan-katha", "kind": "home_puja",
      "name": { "mai": "सत्यनारायण कथा", "hi": "सत्यनारायण कथा", "en": "Satyanarayan Katha" },
      "duration_min": 120, "size": "small", "dakshina_paise": 210000, "kit_paise": 0 }
  ]
}
```
Errors: `400 unknown_tier`.

### 3.4 `GET /v1/cities` — Public · PRD F1, D-16
Cities for the profile screen: Bihar's 38 districts, Delhi NCR (Delhi, Noida, Greater Noida, Ghaziabad, Gurugram, Faridabad) and "Other city". Cached 1 day.
```json
{ "cities": [
  { "id": "darbhanga", "group": "bihar", "name": { "en": "Darbhanga", "hi": "दरभंगा" } },
  { "id": "noida", "group": "delhi_ncr", "name": { "en": "Noida", "hi": "नोएडा" } },
  { "id": "other", "group": "other", "name": { "en": "Other city", "hi": "अन्य शहर" } }
] }
```
The server decides each city's price tier (`patna`, `bihar_other`, `delhi_ncr`, `other`); the app never sends a tier.

### 3.5 `GET /v1/me` — Signed in · PRD F1
Who am I? Tells the app whether to show the profile screen.

Not registered yet:
```json
{ "registered": false, "google_name": "Akhil Anand", "email": "…@gmail.com" }
```
Registered:
```json
{ "registered": true,
  "user": { "id": "mjh3k2x0a…", "role": "devotee", "status": "active", "language": "mai",
            "city": "darbhanga", "city_tier": "bihar_other", "profession": "job",
            "is_minor": 0, "birth_year": 1990, "name": "Akhil Anand", "gender": "male",
            "native_place": "Sarisab, Madhubani", "gotra": "Kashyap",
            "phone": "98XXXXXXXX", "email": "…@gmail.com", "complete": true } }
```
`phone` is decrypted for its owner only. `email` comes from the login token (not stored). `complete: false`
means a required field is missing (accounts made before v0.5): the app asks for it before Home.
Errors: `401 login_required`, `401 invalid_login`.

### 3.6 `POST /v1/register` — Signed in · PRD F1, R-CONSENT-1, R-AGE-1, R-ROLE-2
Creates the Vidhilok account and every consent record together (all or nothing).

Request:
```json
{
  "role": "devotee",
  "language": "mai",
  "name": "Akhil Anand",
  "city": "darbhanga",
  "phone": "98XXXXXXXX",
  "gender": "male",
  "birth_year": 1990,
  "native_place": "Sarisab, Madhubani",
  "gotra": "Kashyap",
  "profession": "job",
  "consent": {
    "reminders": true,
    "profession_analytics": true,
    "app_analytics": false,
    "notice_version": "2026-12-22",
    "accepted_at": 1766400000000
  }
}
```

Rules:

- Name: 2–60 characters, trimmed. City (where the person lives now): an id from `/v1/cities`.
- Required since v0.5: `phone` (Indian mobile, 10 digits; +91 / leading 0 accepted), `gender` (`female|male|other`),
  `birth_year` (1920 to 10 years ago), `native_place` (2–80 characters). Optional: `gotra` (2–40).
- Phone is encrypted with AES-GCM before storing (`users.phone_enc`, `v1:` + base64(iv‖ciphertext)); the key is the
  Worker secret `PHONE_KEY` (32 random bytes, base64). Without the secret the call returns `503 phone_key_missing`.
- Age comes from the birth year (`is_adult` is no longer sent): under 18 this year → `is_minor = 1`.
- Devotee → status `active`. Panditji → status `pending` (verification needed), and must be adult.
- Profession is saved only for a devotee who agreed to `profession_analytics`; otherwise ignored.
- Consent rows written: `account` and `bookings_payments` (yes), `reminders`, `app_analytics`, plus `profession_analytics` (devotee) or `aadhaar_verification` (Panditji).
- Minor → parent consent follows (section 4.1).

Response `201`: same shape as `GET /v1/me` (registered).
Errors: `400 invalid_body | invalid_name | invalid_city | invalid_role | invalid_language | consent_required | invalid_phone | invalid_gender | invalid_birth_year | invalid_native_place | invalid_gotra | panditji_must_be_adult`, `409 already_registered`, `409 other_role` (after either, the app loads `/v1/me`), `503 phone_key_missing`.

### 3.7 `PATCH /v1/me` — Registered user · PRD F14, R-LANG-1
Updates any of: `name`, `city`, `language`, `profession` (devotees only; `null` clears it), `phone`, `gender`,
`birth_year`, `native_place`, `gotra` (`""` or `null` clears it). Only the fields sent are changed.
```json
{ "city": "patna", "name": "Akhil Kumar Anand" }
```
Response: same shape as `GET /v1/me`. City change also updates the price tier.
Errors: `400 invalid_*`, `404 not_registered`.

---

## 4. Devotee endpoints (to build)

### 4.1 Account, privacy and safety

| Method and path | Who | Does | PRD |
|---|---|---|---|
| `GET /v1/config` | Public | Service switches for the user's city, minimum app version ("please update"), support contacts | E-P7, F2 |
| `POST /v1/devices` | Registered | Saves the phone's push token and app version | Section 10 |
| `POST /v1/me/consents` | Registered | Turns an optional consent on/off (new consent row) | R-CONSENT-1 |
| `POST /v1/parent-consent/request` | Minor | Creates a one-time approval link for a parent | R-AGE-1 |
| `POST /v1/parent-consent/{code}/approve` | Signed in (parent) | Parent approves from their own Google account | R-AGE-1 |
| `GET /v1/me/export` | Registered | Download my data | F14 |
| `POST /v1/data-requests` | Registered | Correction or deletion request | F14 |
| `DELETE /v1/me` | Registered | Delete my account (completed within 30 days) | F14 |
| `POST /v1/me/role-change` | Registered | Ask to switch role; admin decides | R-ROLE-1 |
| `POST /v1/reports` | Registered | Report a person, booking or comment | R-SAFE-3 |
| `POST /v1/grievances`, `GET /v1/grievances` | Registered | Complaint to the Grievance Officer and its status | IT Rules |

### 4.2 Content

| Method and path | Who | Does | PRD |
|---|---|---|---|
| `GET /v1/books` | Public | Published books | F5 |
| `GET /v1/books/{id}` | Public | Chapters and verses of a book (download for offline) | F5 |
| `GET /v1/search?q=` | Public | Verse search in Devanagari or Roman | F5 |
| `GET /v1/festivals` | Public | Festival list with date rules (dates are calculated on the phone) | F3 |
| `GET /v1/cards` | Public | Shubhkamna card templates | F4 |
| `GET /v1/faqs` | Public | Help | F14 |

### 4.3 Consultations

| Method and path | Who | Does | PRD |
|---|---|---|---|
| `GET /v1/consultations/slots?language=&from=` | Devotee (adult) | Free 30-minute slots for the next 7 days | F6 |
| `POST /v1/consultations` | Devotee (adult) | Book: topic, note, language, slot. `409 limit_reached` if already used this month. | R-CON-2 |
| `GET /v1/consultations`, `GET /v1/consultations/{id}` | Devotee | Mine, with summary when written | R-CON-4 |
| `POST /v1/consultations/{id}/cancel` | Devotee | Cancel | R-CON-6 |
| `POST /v1/consultations/{id}/followups/stop` | Devotee | Stop follow-up reminders | R-CON-5 |
| `GET /v1/calls/{id}` (WebSocket) | Devotee or Panditji of that consultation | Call signalling | R-CON-3 |

### 4.4 Bookings and payments

| Method and path | Who | Does | PRD |
|---|---|---|---|
| `POST /v1/bookings/quote` | Devotee | Full price breakdown for a puja, date, city and kit choice: dakshina, travel, kit, total, token (0 if Vishwasniya), balance | R-PRICE-1 |
| `POST /v1/bookings` | Devotee (adult, phone saved) | Send the request: service, date/time, address, kit, Brahman count. Creates the booking and pending token/kit payments. Returns the UPI payment link. Needs `Idempotency-Key`. | F7, R-PAY-1 |
| `GET /v1/bookings`, `GET /v1/bookings/{id}` | Devotee | Mine, with status, assigned Panditji's profile once confirmed, payment status | F7 |
| `POST /v1/bookings/{id}/cancel` | Devotee | Cancel; refund decided by R-PAY-4 | R-PAY-4 |
| `POST /v1/bookings/{id}/reschedule` | Devotee | One free reschedule | R-PAY-5 |
| `POST /v1/bookings/{id}/kit` | Devotee | Remove the kit (refund if ≥ 24 h before) | R-KIT-3 |
| `GET /v1/bookings/{id}/share` | Devotee | Text to share booking details with a family member | R-SAFE-2 |
| `POST /v1/payments/{id}/reported` | Devotee | "I have paid": UPI reference from the family's UPI app; status stays pending until the admin confirms | R-PAY-3 |

**UPI payment link** returned by the server (the app opens it in any UPI app):
`upi://pay?pa=<Vidhilok UPI ID>&pn=Vidhilok&am=<amount in rupees>&tn=<booking ref>&tr=<payment id>`

### 4.5 Group Puja and feedback

| Method and path | Who | Does | PRD |
|---|---|---|---|
| `GET /v1/group-pujas` | Public | Open events | F8 |
| `POST /v1/group-pujas/{id}/enrol` | Devotee (adult) | Plan and names/gotra; returns UPI link. Needs `Idempotency-Key`. | R-GP-1, R-GP-3 |
| `GET /v1/group-pujas/{id}/live` | Enrolled devotee | Live link, or backup link | R-GP-4 |
| `POST /v1/feedback` | Registered | Stars and comment for a booking or consultation | F13 |
| `GET /v1/panditji/{id}/reviews` | Public | Approved reviews (shown after 3 ratings) | R-FB-1 |

---

## 5. Panditji endpoints (to build)

All under `/v1/panditji`, for accounts with role `panditji`. Onboarding endpoints work while `pending`; booking endpoints need `verified`.

| Method and path | Does | PRD |
|---|---|---|
| `PUT /v1/panditji/profile` | Languages, traditions, pujas, experience, areas, intro | F16 |
| `PUT /v1/panditji/photo` | Profile photo (WebP ≤ 60 KB, clear face) | F16, R-SAFE-1 |
| `POST /v1/panditji/aadhaar` | Result of Aadhaar offline verification; the server keeps only last 4 digits, verified name, date of birth and date. The full number is never sent or stored. | R-PAN-ID-5 |
| `PUT /v1/panditji/payout` | UPI/bank details for payouts (encrypted) | F16 |
| `GET /v1/panditji/status` | Onboarding checklist and verification status | F16 |
| `PUT /v1/panditji/availability` | Weekly hours and blocked dates | F16 |
| `GET /v1/panditji/bookings` | Assigned and upcoming bookings (address only after confirmation) | R-SAFE-4 |
| `POST /v1/panditji/bookings/{id}/accept` · `/decline` | Within 2 hours of assignment | R-ASSIGN-2 |
| `POST /v1/panditji/bookings/{id}/arrived` | Marks Arrived; shows the balance QR/link | R-PAY-2 |
| `GET /v1/panditji/bookings/{id}/payment` | Vidhilok's QR/link for the balance and its status ("Payment received" / pending) | R-PAY-2 |
| `POST /v1/panditji/bookings/{id}/payment-not-received` | Alerts the admin; starts the 30-minute rule | R-PAY-8 |
| `POST /v1/panditji/bookings/{id}/start` · `/complete` | Puja started; Puja complete (creates the payout) | F7, R-PAY-9 |
| `POST /v1/panditji/bookings/{id}/cancel` | Panditji cancels; admin reassigns | R-PAY-6 |
| `GET /v1/panditji/consultations` | Upcoming consultations | F6 |
| `POST /v1/panditji/consultations/{id}/summary` | Summary within 2 hours | R-CON-4 |
| `GET /v1/panditji/payouts` | Statement of payouts | R-PAY-9 |
| `POST /v1/panditji/feedback/{id}/reply` | One reply to a review | R-FB-2 |

---

## 6. Admin endpoints (to build)

All under `/admin/v1`. Signed in with an allow-listed Google account and a second factor. **Lead Panditji** can use only the knowledge-check and content-review endpoints. Every call is written to the audit log.

| Area | Endpoints | PRD |
|---|---|---|
| Dashboard | `GET /admin/v1/dashboard` — today's requests, payments to confirm, payouts due, pending Panditji, new users, free-tier usage | F17 |
| Booking requests | `GET /admin/v1/bookings?status=` · `GET /admin/v1/bookings/{id}/suggestions` (verified Panditji ranked by service, area, availability, language, consultations, rating) · `POST /admin/v1/bookings/{id}/assign` · `POST /admin/v1/bookings/{id}/cancel` | R-ASSIGN-1–3 |
| Payments | `GET /admin/v1/payments?status=pending` · `POST /admin/v1/payments/{id}/confirm` · `POST /admin/v1/payments/{id}/reject` · `POST /admin/v1/bookings/{id}/balance-link` | R-PAY-2, R-PAY-3 |
| Refunds and payouts | `POST /admin/v1/refunds` · `POST /admin/v1/refunds/{id}/sent` · `GET /admin/v1/payouts?status=due` · `POST /admin/v1/payouts/{id}/paid` · `GET /admin/v1/payouts/export.csv` | R-PAY-7, R-PAY-9 |
| Panditji | `GET /admin/v1/panditji?status=pending` · `POST /admin/v1/panditji/{id}/knowledge-check` (schedule with a lead Panditji) · `POST /admin/v1/panditji/{id}/knowledge-check/result` (Lead Panditji) · `POST /admin/v1/panditji/{id}/verify` · `/reject` · `/suspend` | F16 |
| People | `GET /admin/v1/users?q=` · `GET /admin/v1/users/{id}` (with consent history) · `POST /admin/v1/users/{id}/deactivate` · `POST /admin/v1/role-changes/{id}/decide` | R-ROLE-1 |
| Services and prices | `GET/PUT /admin/v1/services/{id}` · `PUT /admin/v1/prices/{service}/{tier}` | F17, R-SIZE-1 |
| Switches | `GET /admin/v1/switches` · `PUT /admin/v1/switches/{service}/{city}` (on / off / coming soon) | E-P7 |
| Content | `PUT /admin/v1/books/…`, `/festivals/{id}`, `/cards/{id}`, `/faqs/{id}`; Maithili text review list | F17, D-19 |
| Group Puja | `POST /admin/v1/group-pujas` · `PUT /admin/v1/group-pujas/{id}` (live/backup links, status) · `GET /admin/v1/group-pujas/{id}/sankalp-list` | F8 |
| Moderation | `GET /admin/v1/feedback?moderation=pending` · `POST /admin/v1/feedback/{id}/approve` · `/hide` · `GET /admin/v1/reports` · `POST /admin/v1/reports/{id}/resolve` | R-FB-2, R-SAFE-3 |
| Compliance | `GET /admin/v1/grievances` · `POST /admin/v1/grievances/{id}/acknowledge` · `/resolve` · `GET /admin/v1/data-requests` · `POST /admin/v1/data-requests/{id}/complete` | IT Rules, DPDP |
| Audit | `GET /admin/v1/audit?target=&actor=` | E-API-7 |

---

## 7. Alerts sent by the server (not endpoints)

Telegram messages to the admin's phone: new booking request, new Panditji signup, booking not accepted in 2 h, payment to confirm, "Payment not received", payout due, report or complaint, free-tier usage ≥ 70%, backup failed (PRD F17).

---

## Change log

| Version | Date | Change |
|---|---|---|
| 1.0 | 22 Dec 2026 | First version: conventions, error codes, live endpoints (health, services, cities, me, register, update profile) and the design of all remaining devotee, Panditji and admin endpoints. |
