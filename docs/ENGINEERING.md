# Vidhilok (विधिलोक) — Engineering Requirements Document

| | |
|---|---|
| Version | **1.2** |
| Date | 23 Dec 2026 |
| Owner | Akhil Anand |
| Status | Baseline for the build. Follows PRD v1.0. Replaces the earlier "Technical plan" draft. |
| Related | [Product Requirements (PRD)](PRD.md) · [Database Design](DATABASE.md) · [API Design](API.md) · [Design System](DESIGN.md) |

**How to read this document:** the PRD says *what* Vidhilok does. This document says *how it is built*: the parts of the system, the technology, the rules every piece of code follows, and what is built today. Requirement IDs from the PRD (F1, R-PAY-2 …) are referenced so every piece of engineering can be traced back to a product need. Engineering requirements have their own IDs (E-…).

---

## 1. Scope

Version 1 (R1-α APK test, then R1 Play Store launch) covers:

- **Android app**, one app for two roles: Devotee and Panditji (PRD F1–F16).
- **API server** on Cloudflare Workers, with three Cloudflare D1 databases and a KV cache.
- **Admin panel**, a web app for the admin and the lead Panditji (PRD F17).
- **Operations**: notifications, scheduled jobs, alerts to the admin's phone, backups, monitoring.

Not in version 1 (PRD section 14): iOS, AI answers (Sahayak), Premium, payment gateway, video calls, users outside India.

---

## 2. Engineering principles

| ID | Principle | What it means in practice |
|---|---|---|
| E-P1 | **No credit card anywhere** | Every service runs on a free plan that needs no card. Cloudflare R2 and Firebase Storage are not used for this reason. |
| E-P2 | **The app never touches the database** | All reads and writes go through the API, which checks who you are, what you may do, and what you sent. |
| E-P3 | **Money is exact** | Money is stored as whole paise (₹251 = 25100), never as decimals. Every money change is recorded and cannot be silently edited. |
| E-P4 | **Private by design** | Collect only what a feature needs. Phone numbers and addresses are encrypted. Aadhaar: last 4 digits only. |
| E-P5 | **Light and offline** | Download ≤ 15 MB (target 10 MB), works on 2 GB RAM phones, key screens work with no internet. |
| E-P6 | **Swappable providers** | Every outside service (login, push, payments, AI) sits behind our own interface so it can be replaced in one place. |
| E-P7 | **Every service has a switch** | Each service can be turned on / off / "coming soon" per city by the admin, without a new app release. |
| E-P8 | **Three languages everywhere** | No user-visible text in code. All text in Maithili, Hindi and English resources or content fields. |

---

## 3. System overview

```
   Android app (Kotlin, Jetpack Compose)          Admin panel (web, installable on phone)
     Devotee mode · Panditji mode                    Cloudflare Pages
            │  HTTPS + Firebase login token                │  HTTPS + Firebase login token (admin allow-list)
            └───────────────────────┬──────────────────────┘
                                    ▼
                    Cloudflare Workers API  (TypeScript, Hono)
                    vidhilok-api.vidhilok-server.workers.dev
       ┌──────────────┬──────────────┬──────────────┬───────────────┬────────────────┐
       ▼              ▼              ▼              ▼               ▼                ▼
  D1 vidhilok-core  D1 -content   D1 -logs     KV CACHE        Durable Objects   Cron triggers
  people, bookings, texts,        audit,       switches,       call signalling   reminders,
  money             festivals,    notifications, price cache   (consultations)   payouts due,
                    services,     metrics                                         usage alerts
                    prices
                                    │
  Outside services (all free, no card):
   Firebase Auth (Google sign-in) · Firebase Cloud Messaging (push) · Crashlytics · Analytics
   Firebase App Distribution (tester APKs) · Telegram bot (admin alerts) · YouTube unlisted (group puja live)
   GitHub (private repo, Actions for nightly backups) · Google Drive (encrypted backups, Panditji documents)
```

**Request path:** app → HTTPS → Worker → checks Firebase token → checks role and status in D1 → validates input → reads/writes D1 → returns JSON. Typical server time: under 100 ms.

---

## 4. Technology choices

| Area | Choice | Why |
|---|---|---|
| Android language/UI | Kotlin 2.5, Jetpack Compose, Material 3 | Modern standard; smaller and faster to build than XML views |
| Android build | Android Gradle Plugin 9.5 (built-in Kotlin), Gradle 9.9, version catalog | Current toolchain; one place for library versions |
| SDK levels | minSdk 26 (Android 8.0) · targetSdk 36 · compileSdk 37.2 | Covers almost all phones in use; compileSdk 37.2 is required by current libraries |
| Login | Firebase Authentication with Google, via Android Credential Manager | Free, one tap, no passwords to store |
| Network (app) | OkHttp 5 + kotlinx.serialization | Small and fast; no extra layer needed |
| Local storage (app) | DataStore (settings, onboarding) now; Room (offline cache) from the panchang/library step | Light; Room only when offline data needs it |
| Dependency wiring | Manual container (`AppContainer`) now; Hilt if the app outgrows it | Fewer moving parts while the app is small |
| API | Cloudflare Workers, TypeScript, Hono 5 | Free 100k requests/day, fast in India, no servers to manage |
| Login check on server | `jose` library verifies Firebase tokens against Google's public keys | No paid Firebase Admin calls |
| Database | Cloudflare D1 (SQLite), three databases | 5 GB free across 10 databases, 5M reads/day, 7-day Time Travel restore |
| Cache and switches | Cloudflare KV | Fast reads at the edge |
| Push | Firebase Cloud Messaging | Free, standard on Android |
| Audio calls | WebRTC (audio only, Opus), signalling in a Durable Object, free TURN | In-app calls without sharing phone numbers (PRD R-CON-3) |
| Panchang | Astronomy Engine (MIT licence), on the phone | Free, offline. Swiss Ephemeris is AGPL and not used. |
| Admin panel | Web app on Cloudflare Pages (framework decided at that step) | Free hosting, installable on phone |
| Admin alerts | Telegram bot | Free, instant on the admin's phone |
| Backups | GitHub Actions → encrypted (`age`) → Google Drive | Free; no card |

---

## 5. Android app

### 5.1 Modules

| Module | Holds | Status |
|---|---|---|
| `app` | Entry point, navigation, wiring, Firebase sign-in, DataStore, server gateway | Built |
| `core:designsystem` | Pancha Tattva colours (light and night), Tiro + Mukta fonts, shapes, buttons, cards, tattva icons, line icons, Aripan opening scene (see Design System) | Built |
| `core:network` | API client and data shapes | Built |
| `feature:onboarding` | Opening, language, role, consent, sign-in, profile | Built |
| `feature:home` | Home (help first), bottom bar, Panditji at Home list and puja detail with full price, Ask the Panchang chat, Books and Audio tabs, account page | Built (booking button not yet live) |
| `core:database` | Room offline cache | Planned (panchang/library step) |
| `core:panchang` | Panchang calculation | Planned |
| `feature:panchang`, `feature:library`, `feature:consult`, `feature:booking`, `feature:grouppuja`, `feature:feedback`, `feature:profile`, `feature:pandit` | One module per feature | Planned |

Each feature module depends only on `core` modules and on small interfaces (contracts) it declares; the `app` module supplies the real implementations. This keeps features testable on their own.

### 5.2 Code pattern

- **Screen → ViewModel → gateway/store.** Screens only draw state and send user actions. ViewModels hold screen state as `StateFlow`. Gateways talk to the server; stores talk to the phone's storage.
- Coroutines for all background work; no blocking calls on the main thread.
- All text in string resources: `values` (English), `values-hi` (Hindi), `values-b+mai` (Maithili). The app's language list is generated from these folders (`generateLocaleConfig`).
- Per-app language uses AppCompat, so it works from Android 8.0 upwards and is remembered by the system.

### 5.3 Onboarding as built (PRD F1)

```
Opening scene (1.4 s) → Language (मैथिली / हिन्दी / English) → Role (Devotee / Panditji)
 → Consent (required items, optional items, 18+ question) → Continue with Google
 → Profile (name, city, optional profession) → Home (name, role, city, Edit profile, Sign out)
```

- Progress (role, consent) is saved on the phone, so a closed app resumes where it stopped.
- The account and every consent record are created on the server **only when the profile is saved**, in one all-or-nothing write.
- A Panditji must answer "18 or older: Yes"; the app and the server both enforce this.
- If the app language changes, the server's saved language is updated on the next Home visit.

### 5.4 Size, speed and device rules

| ID | Requirement |
|---|---|
| E-APP-1 | Release build is shrunk (R8, resource shrinking). Download ≤ 15 MB. A build check will fail if the release APK grows past 15 MB. |
| E-APP-2 | Vector graphics for art (the opening scene is drawn in code, not a video or large image). Remote images ≤ 100 KB WebP. |
| E-APP-3 | Cold start ≤ 2.5 s on a 2 GB phone; Baseline Profiles added before R1. |
| E-APP-4 | No background location. Approximate location only, and only when the user chooses it. |
| E-APP-5 | Permissions asked only when needed, with a reason screen: microphone (calls), notifications (reminders). |
| E-APP-6 | Text scales to 200% without breaking; touch targets ≥ 48 dp; screen-reader labels on every control (PRD 6.2). |
| E-APP-7 | `allowBackup` is off, so private data is not copied into phone backups. |

### 5.5 Offline (PRD 6.3)

- Panchang is calculated on the phone, so it always works offline.
- Texts can be downloaded per book; profile and upcoming bookings are cached (Room).
- Feedback and profile edits made offline are queued and sent later (WorkManager). Bookings and payments need a connection and say so clearly.

---

## 6. API server

### 6.1 Rules for every endpoint

| ID | Requirement |
|---|---|
| E-API-1 | Every protected endpoint requires `Authorization: Bearer <Firebase ID token>`. The token is checked for signature, project (`vidhilok-88f92`), issuer and expiry. |
| E-API-2 | Role and account status come from our database, never from the app. |
| E-API-3 | Every input is validated (type, length, allowed values) before use; unknown values are rejected with a clear error code. |
| E-API-4 | All SQL uses bound parameters; no text is ever pasted into SQL. |
| E-API-5 | Multi-step writes (account + consents, booking + payment, payout + status) use D1 `batch()`, which is all-or-nothing. |
| E-API-6 | Requests that create things (bookings, payments) accept an `Idempotency-Key`, so a double tap or retry never creates two. |
| E-API-7 | Every admin action and every money change writes an `audit_log` row. |
| E-API-8 | Errors return `{"error": "<code>"}` with a correct HTTP status; internal details are never sent to the app. |
| E-API-9 | Public read-only data (services, prices, cities, content) is cached (HTTP cache and KV) to stay within free limits. |
| E-API-10 | Rate limits per user and per IP on sensitive actions (sign-up, booking, payment report). |
| E-API-11 | API versioned in the path (`/v1`). Breaking changes go to `/v2`; old app versions keep working until they are forced to update. |

Full endpoint list: [API Design](API.md).

### 6.2 Scheduled jobs (cron triggers)

| Job | Every | Does |
|---|---|---|
| Reminders | 5 min | Booking reminders (1 day, 2 h), consultation reminders (1 h, 10 min), festival reminders (opt-in) |
| Assignment watch | 5 min | Alerts the admin if an assigned booking isn't accepted in 2 h (R-ASSIGN-2); refunds if no Panditji in 24 h (R-ASSIGN-3) |
| Unpaid balance | 5 min | R-PAY-8: 30 minutes after "Payment not received", lets the Panditji leave, cancels as unpaid, creates the token-compensation payout |
| Payouts due | Hourly | Alerts the admin about payouts due within 3 days (R-PAY-9) |
| Grievances | Hourly | Alerts if a grievance is near 24 h without acknowledgement or 15 days without resolution |
| Deletions | Daily | Completes account deletions due (within 30 days) |
| Usage watch | Daily | Free-tier usage; Telegram alert at 70% |

Notifications are written to `notifications_log` with a unique key, so the same reminder is never sent twice even if a job runs again.

---

## 7. How each feature is built

| PRD | Feature | Engineering notes | Status |
|---|---|---|---|
| F1 | Onboarding, login, role | Credential Manager + Firebase; consent versions stored; Panditji 18+; under-18 parent consent flow (parent approves from their own Google account via a one-time link) | Built, except parent-consent approval and phone/birth year (asked before first booking) |
| F2 | Home | Cached, loads < 1 s; switches decide "coming soon" tiles | Temporary home built |
| F3 | Panchang and festivals | Mithila edition comes from the printed Mithila Panchang 1434 (`content/panchangs/mithila-1434`: 354 days, 64 festivals, muhurat dates, in Maithili, Hindi and English), bundled in the app and refreshed through the content API. Ghati times are converted to clock times with that day's sunrise. Astronomy Engine stays the plan for the Hindi-belt edition; test set checked against Vishwavidyalaya Panchang (R-PAN-1) | Done for Mithila; design in [DESIGN.md](DESIGN.md) 7.8 |
| F4 | Shubhkamna card | Templates from content DB; image drawn on phone and shared | Planned |
| F5 | Books (library) | Books → chapters → verses with permanent IDs; full-text search (FTS5) in Devanagari and Roman | Schema ready; screens planned |
| F6 | Free consultation | Slots, 1 per family per month (checked on server), WebRTC call, summary within 2 h, 2 follow-ups max | Schema ready |
| F7 | Panditji at Home | Quote → request + token → admin assigns → accept within 2 h → status flow (section 8) | Schema ready |
| F8 | Group Puja | Events, enrolment with names/gotra, live link and backup link, auto-refund if cancelled | Schema ready |
| F9 | Kit | Only as an add-on to a booking; paid with the token; internal decision recorded | Schema ready |
| F10 | Brahman Bhoj | Same booking flow, kind `brahman_bhoj`, always Large; switch on for testing, off at launch | Schema ready |
| F11 | Payments | UPI to Vidhilok's UPI ID; admin confirms; section 8 | Schema ready |
| F12 | Profession | Optional, analytics only; never read by price or payment code | Built (profile) |
| F13 | Feedback | Ratings, moderation, one Panditji reply | Schema ready |
| F14 | Profile and privacy | Edit profile built; export, correction, deletion via `data_requests` | Edit built; privacy centre planned |
| F15 | Safety | Only verified Panditji with photo assignable (enforced in DB); share booking; report | Schema ready |
| F16 | Panditji mode | Photo ≤ 60 KB WebP in D1; Aadhaar offline verification, last 4 only; knowledge check by lead Panditji; verification blocked by DB rule until all three are done | Schema ready |
| F17 | Admin panel | Web app, Google login with allow-list + second factor; roles Admin and Lead Panditji | Planned |

---

## 8. Bookings and money

### 8.1 Booking status flow

```
requested ──admin assigns──► assigned ──Panditji accepts──► confirmed
    │                           │ (not accepted in 2 h → admin alerted, reassign)
    │ no Panditji in 24 h       ▼
    └──► cancelled (token refunded)
confirmed ──Panditji taps Arrived──► arrived ──balance shown──► payment_pending
payment_pending ──balance confirmed──► in_progress ──Puja complete──► completed ──► payout created
payment_pending ──"Payment not received" + 30 min──► cancelled_unpaid (Panditji keeps token)
any state before arrival ──family/Panditji cancels──► cancelled (refund rules R-PAY-4, R-PAY-6)
```

Every change writes a `booking_events` row (who, from, to, when). A change that is not allowed from the current status is refused by the server.

### 8.2 Money rules in code

| ID | Requirement | PRD |
|---|---|---|
| E-PAY-1 | Price shown before the request is computed on the server from `prices` for the city tier: dakshina (includes margin) + travel + kit = total. The app never sends prices, only choices. | R-PRICE-1 |
| E-PAY-2 | Token is ₹251 (Small) or ₹1,001 (Large), or ₹0 if the family is Vishwasniya. The database refuses any other value. | R-PAY-1, R-TRUST-1 |
| E-PAY-3 | Token and kit are paid by UPI to Vidhilok's UPI ID when the request is sent. The app opens a UPI link with the exact amount and a reference; the family's UPI reference is recorded; the admin confirms against the bank statement. | R-PAY-1, R-PAY-3 |
| E-PAY-4 | Balance on the puja day: the Panditji's app shows Vidhilok's QR/link for that booking with the exact amount. Money never goes to the Panditji directly. | R-PAY-2 |
| E-PAY-5 | A UPI reference can be used only once (unique in the database). | — |
| E-PAY-6 | Refunds are records with a reason from a fixed list; the admin marks them sent with the UPI reference. | R-PAY-7 |
| E-PAY-7 | Payout per completed puja = dakshina − margin + travel (+ kit reimbursement if the Panditji bought the kit). Due within 3 days. Only one payout per booking per reason (database rule). | R-PAY-9, R-MARGIN-1 |
| E-PAY-8 | Profession is never read by any price, token or payment code. | R-PROF-1 |
| E-PAY-9 | Before money flows through Vidhilok's UPI at scale, a CA review (GST as e-commerce operator, income reporting). | PRD 11 |

---

## 9. Notifications

- Firebase Cloud Messaging. The app registers its device token with the API after sign-in.
- Text is chosen on the server in the user's saved language.
- Transactional messages (bookings, payments, verification) can't be turned off; festival reminders and follow-ups can (PRD section 10).
- At most 1 non-transactional push per day; no marketing without opt-in (R-NOTIF-1).

### 9.1 Panchang and festival notifications (plan, to build after the Panchang screens)

**Data.** `content/panchangs/<edition>/panchang_daily.json`, `festivals.json` and `muhurat.json`. The Mithila 1434 edition covers 30 Jul 2026 to 18 Jul 2027. A compact copy (about 300 KB) ships inside the app, so every Panchang notification is built on the phone, offline and at no cost.

| ID | Notification | When | Who gets it | What it says |
|---|---|---|---|---|
| N1 | Morning message | 6:00 am, on days with a festival or vrat (default); a setting allows every day | Everyone who allowed notifications | Today's festival or vrat, the tithi and when it changes, and any caution window (भद्रा, पंचक) in clock time. Example: "आज: पूर्णिमा व्रत · चतुर्दशी सुबह 10:25 तक, फिर पूर्णिमा. भद्रा: सुबह 10:21 से रात 9:13 तक." |
| N2 | Evening before | 7:00 pm the day before | Festivals the person has belled (🔔); all big festivals if they turn on "all festivals" | Festival name, the three short steps, buttons "खोलें" and "पंडित जी बुलाएँ". Example: "कल: मकर संक्रांति 🪔 · सुबह स्नान · तिल का दान · चूड़ा-दही" |
| N3 | Date corrected | When the content team corrects a festival date | People who belled that festival | The new date. Sent by the server through FCM. |

**Rules**
- **One message a day at most** (R-NOTIF-1). If tomorrow has a belled festival, the 7 pm reminder is sent. If today also has its own festival, the 6 am message carries a "कल: …" line instead and no 7 pm message is sent.
- **Language:** the text is built on the phone at the moment it is shown, in the app's current language (मैथिली, हिन्दी, English), from the data's own `mai`/`hi`/`en` fields.
- **Scheduling:** a daily WorkManager job (just after midnight) schedules that day's messages with AlarmManager in a ±10 minute window. It runs again after a reboot, a time-zone or language change, a new bell, and a data update.
- **Server push (FCM)** is used only for N3 and announcements. Those are written to `notifications_log` with a unique key, as in section 6.2.
- **Permission:** Android 13+ notification permission is asked the first time the person taps 🔔 or turns on the morning message, with a reason screen (E-APP-5).
- **Settings:** morning message (festival days / every day / off), include vrats (एकादशी, पूर्णिमा, चतुर्थी, प्रदोष), evening reminders (on/off).
- **Tap opens:** N1 opens Panchang → Today for that date; N2 and N3 open the festival page. Deep links: `vidhilok://panchang/day/2027-01-15` and `vidhilok://panchang/festival/2027-01-15`.
- **What counts:** events of kind festival and vrat, and caution windows. Astrology lines (planet entries, rashiphal) are never sent.
- **Times:** ghati converts to clock time as sunrise + ghati × 24 minutes. Sunrise is the printed page average for the panchang's place (probably Darbhanga), so times are approximate. The Panchang screen and the notification use the same conversion.
- **Edition change:** the next edition must be in the app before 18 Jul 2027. If the data runs out, Panchang notifications stop and the daily usage job alerts the admin.
- **Tests:** a unit test builds N1 and N2 for all 354 days in all three languages, and checks that no day produces more than one message.

### 9.2 "Ask the Panchang" (पंचांग से पूछें)

In the app as a chat on Home (`HomeChat.kt`, answers in `PanchangAsk.kt`).

- **Kept for 2 hours.** Only the questions are stored (`noBackupFilesDir/home_chat.json`, never backed up or sent); answers are worked out again. A question is deleted 2 hours after it was asked: by a check every 20 s while the chat is open, when the app opens, and by an alarm (`HomeChatEraser`) when it is closed. The phone may run that alarm a little late to save battery; an expired question is never shown. A follow-up is deleted with the question it depends on. Signing out clears the chat.
- Typed or spoken questions are answered on the phone from the panchang data, so no server, no AI cost, and it works offline.
- It understands questions in Maithili, Hindi, English and Roman Hindi ("holi kab hai") about: today and tomorrow; the next एकादशी, पूर्णिमा, अमावस्या, चतुर्थी or प्रदोष; a festival's date (by name or common alias); muhurat dates for विवाह, मुंडन, उपनयन, द्विरागमन, गृह प्रवेश; and today's भद्रा or पंचक.
- Every answer names its source ("मिथिला पंचांग १४३४") and shows a small card that opens that day.
- If the panchang has no answer, it says so and does not guess. Later it can offer "पंडित जी से पूछें", once the server can receive a question.

---

## 10. Consultation calls

- Audio only (WebRTC, Opus at low bitrate), usable at 32 kbps; connect within 10 s on 4G.
- Signalling through a Durable Object per call; TURN relay for networks that block direct calls (provider verified free with no card before this step is built).
- Not recorded (R-CON-3). Phone numbers are never exchanged.

---

## 11. Security and privacy

| ID | Requirement |
|---|---|
| E-SEC-1 | TLS everywhere. The API has no other public entry point; D1 has no public address or password. |
| E-SEC-2 | Phone numbers, addresses and payout UPI IDs are encrypted (AES-GCM) by the API before saving; the key is a Cloudflare secret, never in the repository. |
| E-SEC-3 | Aadhaar: only the last 4 digits, verified name, date of birth and verification date are kept. Any uploaded image is deleted right after verification. The full number is never stored or logged. (R-PAN-ID-5) |
| E-SEC-4 | Firebase App Check with Play Integrity on the API before R1. |
| E-SEC-5 | Admin panel: Google login, allow-listed emails, second factor; every admin action audited. |
| E-SEC-6 | Secrets live only in Cloudflare secrets, GitHub secrets and the password manager. `google-services.json`, keystores and `.env` files are kept out of git. |
| E-SEC-7 | Logs never contain full phone numbers, addresses, Aadhaar or tokens. |
| E-PRIV-1 | Consent is recorded per purpose with the notice version and time; optional purposes are off until turned on (R-CONSENT-1). |
| E-PRIV-2 | Users under 18: data beyond language choice is saved only after parent consent; no behavioural analytics; no paid bookings (R-AGE-1). |
| E-PRIV-3 | Export, correction and deletion requests are tracked; deletion completed within 30 days; payment records kept as the law requires (PRD F14). |
| E-PRIV-4 | Panditji never see a family's phone number or profession; the exact address is visible only from confirmation until 24 h after the puja (R-SAFE-4, R-PAN-ID-1). |

---

## 12. Backups and recovery

| Layer | What | Restore |
|---|---|---|
| 1 | D1 Time Travel | Any minute in the last 7 days |
| 2 | Nightly GitHub Actions job: `wrangler d1 export` for each database → compressed → encrypted with `age` → private Google Drive folder (preferably a separate backup Google account). Keeps 7 daily, 4 weekly, 12 monthly copies (~1.2 GB). | Any night in the last year |
| 3 | Monthly copy to Akhil's laptop or external drive | Offline copy |

- The encryption key lives only in the password manager and GitHub secrets.
- A full restore is tested once before R1, and after any schema change that touches money tables.
- A failed backup sends a Telegram alert.

---

## 13. Free-tier budget (20,000 users)

| Service | Free limit | Expected use | Alert at |
|---|---|---|---|
| Workers | 100,000 requests/day | 30–50k/day with caching | 70% |
| D1 | 500 MB per database, 10 databases; 5M rows read and 100k rows written per day | core ~150 MB, content ~50 MB, logs ~100 MB | 350 MB per database; 70% daily |
| KV | 100k reads/day, 1k writes/day | Switches and caches | 70% |
| Pages | 20,000 files, 25 MB each | Images, admin panel | 70% |
| Google Drive | 15 GB | Backups + Panditji documents < 3 GB | 10 GB |
| GitHub Actions (private) | 2,000 min/month | Backups ~3 min/night + builds | 1,400 min |
| Durable Objects | 100k requests/day | Call signalling | 70% |
| Firebase Auth, FCM, Crashlytics, Analytics, App Distribution | Free | — | — |

Fixed costs: Google Play developer account (one time); a domain for the privacy policy and deletion page (yearly).

---

## 14. Environments, release and signing

| Item | Now | Before R1-α (family test) | Before R1 (Play) |
|---|---|---|---|
| API | One live Worker | Add a separate test Worker and test databases | Same |
| Signing | Debug key | **Upload key** created; stored in password manager + offline drive; fingerprints added to Firebase | Play App Signing |
| Distribution | APK copied by hand | Firebase App Distribution (testers get updates with one tap) | Play closed test: 12+ testers for 14 days, then production |
| App ID | `com.vidhilok.app` | Same (never changes) | Same |

- Version numbers `MAJOR.MINOR.PATCH`; `versionCode` goes up with every build given to testers. Current: 0.3.0 (code 3).
- The API will send a minimum supported app version; older apps show "Please update".
- Release notes in all three languages.

---

## 15. Testing and quality gates

| Gate | When |
|---|---|
| Server type check (`tsc --noEmit`) | Every change |
| Android build with no warnings | Every change |
| Unit tests: price/token/refund/payout calculations, booking status changes, consent rules | From the booking step; required before R1-α |
| Database tests: every CHECK rule rejects bad data (local D1) | Every migration |
| Panchang test set vs Vishwavidyalaya Panchang, one full year | Before R1 |
| Screenshot tests of key screens in all three languages and at 200% text | Before R1 |
| Release APK size ≤ 15 MB | Every release build |
| Manual test on a 2 GB RAM phone on a slow network | Every tester release |
| Restore test from backup | Before R1 |

---

## 16. Build status (22 Dec 2026)

| Step | What | Status |
|---|---|---|
| 0 | Accounts (Firebase, Cloudflare, private GitHub), project skeleton, D1 databases and schema, live API | **Done** |
| 1 | Login, roles, consent, profile, edit profile | **Done** (parent consent approval, account deletion: next) |
| 1b | New design (Design System v1.0): Aripan opening, tattva colours, night mode, new Home, puja list and prices, new icon, language fix | **Done** (0.3.0) |
| 1a | Firebase App Distribution for testers; sign-in history | Next |
| 2 | Booking for families: services, quote, request, token by UPI, my bookings | Planned |
| 3 | Admin panel: requests and assignment, payment confirmation, Panditji verification, consent view, Telegram alerts | Planned |
| 4 | Panditji mode: onboarding (photo, Aadhaar), accept, arrived, payment QR, complete, payouts | Planned |
| 5 | Panchang, festivals, library, cards, consultation calls, group puja, feedback, backups | Planned |
| 6 | Fixes from testing, closed test, Play launch | Planned |

---

## 17. Risks

| Risk | Effect | Plan |
|---|---|---|
| Free-tier terms change | Service stops or asks for a card | Providers behind interfaces (E-P6); usage alerts; backups outside Cloudflare |
| Manual UPI confirmation doesn't scale | Admin overload | Track confirmation time; move to a gateway when volume needs it (PRD R2) |
| Panchang errors | Loss of trust | One-year test set against Vishwavidyalaya Panchang; admin-editable festival rules |
| Lost signing key | Users can't update | Upload key in two safe places; Play App Signing |
| Weak networks in Bihar | Calls and bookings fail | Small payloads, retries, offline cache, low-bitrate audio |
| One person running everything | Single point of failure | Alerts to phone, scripts for routine tasks, documented restore |

---

## Change log

| Version | Date | Change |
|---|---|---|
| 1.2 | 23 Dec 2026 | Panchang: Mithila 1434 data as the source for F3; plan for Panchang and festival notifications (9.1) and "Ask the Panchang" (9.2). |
| 1.1 | 22 Dec 2026 | Modules and build status updated for app 0.3.0 (new design, `feature:home`). |
| 1.0 | 22 Dec 2026 | Replaces the "Technical plan" draft (21 Dec). Aligned with PRD v1.0: no SOS, no daily quote, no profession concessions, no age limit with parent consent, admin assigns Panditji, balance before the puja via Vidhilok QR, UPI only, Aadhaar last 4 + knowledge check. Records the stack as built (AGP 9.5, compileSdk 37.2, OkHttp + serialization, manual wiring) and the build status. |
