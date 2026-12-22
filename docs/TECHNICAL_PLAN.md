# Vidhilok: technical plan, version 1 (India, Android)

**Database: Cloudflare D1** (decided 22 Dec 2026, replacing MongoDB Atlas).

**Rule: no credit card anywhere.** Every service below must work on a free plan that needs no card. Cloudflare R2 and Firebase Storage need a card, so we do not use them.

Status: draft 1, 21 Dec 2026. This is the blueprint the code follows. Items marked **DECIDE** need Akhil's answer.

---

## 1. What version 1 includes

Everything is one Android app, in three languages: Maithili (default for Mithila users), Hindi and English. Every service has an on/off switch in the admin panel, per city, so a weak service can be turned off without releasing a new app version.

| Module | In version 1 | Switch | Who pays |
|---|---|---|---|
| Onboarding: language, "Join as Devotee / Join as Panditji", Google login | Yes | — | — |
| Daily panchang, festivals, daily quote, Shubhkamna card | Yes | yes | Free |
| Library: original texts only (Hanuman Chalisa, Durga Saptashati, Bhagavad Gita, …) | Yes, text only | yes | Free |
| Free consultation with a Panditji (audio call, booked slot) | Yes | yes | Free to family; Akhil pays the pandit |
| Panditji at Home booking | Yes | yes | Family pays |
| Group Puja (enrol names) + live link | Yes | yes | Family pays |
| Samagri kit | Yes | yes | Family pays (100% in advance) |
| Brahman Bhoj | Built, off at launch | yes | Family pays |
| Aapki Raay (feedback/rating) | Yes | yes | Free |
| Panditji mode: profile, verification, availability, bookings, "Puja complete" | Yes | — | — |
| Admin panel (web + phone, installable) | Yes | — | — |
| **Next version:** meanings/translations, tradition-wise vidhi, Sahayak (AI answers from texts), Mithila Swar audio, Premium | Designed for, not built | — | — |

Profession segments, token rules and the "pay after puja" trust rules are built in, as decided in brief v4.

---

## 2. Architecture (all free tiers)

```
 Android app (Kotlin, Jetpack Compose)            Admin panel (web app, installable on phone)
   │  works offline (Room cache)                    │  Cloudflare Pages
   │                                                │
   └──────────────► Cloudflare Workers API ◄────────┘
                      (TypeScript, Hono)
        ┌───────────────┼────────────────┬──────────────────┬───────────────┐
        ▼               ▼                ▼                  ▼               ▼
  Cloudflare D1      Cloudflare KV     Google Drive      Durable Objects    Workers AI / Groq
  (all records,      (switches, cache) (private docs,    (call signalling,  (LLM, next version)
   small photos)                        backups)          live counters)
        │
  Firebase: Auth (Google login) · Cloud Messaging (push) · Crashlytics · Analytics · App Distribution (APK testers)
  Cloudflare Realtime TURN, or another free TURN if it needs a card (audio calls through mobile networks) · YouTube unlisted live (live puja)
  Telegram bot (admin alerts to your phone)
```

Why this shape:
- **The app never talks to the database directly.** Every request goes through the Worker, which checks who you are (Firebase token), what you may do (role) and the input (schema validation). This keeps data safe and lets us switch databases later without touching the app.
- **Read-heavy data is cached** (panchang, texts, switches, price lists) in KV and on the phone, so 20,000 users stay well inside the free limits.
- **Panchang is calculated on the phone**, so it costs nothing and works offline.

### Free-tier budget at 20,000 users

| Service | Free limit | Our expected use | Watch at |
|---|---|---|---|
| Workers | 100,000 requests/day | ~30–50k/day with caching | 70% |
| Cloudflare D1 | 500 MB per database, 10 databases (5 GB), 5M rows read + 100k rows written per day, Time Travel 7 days | core ~150 MB, content ~50 MB, logs ~100 MB | 350 MB per database; 70% of daily reads/writes |
| KV | 100k reads/day, 1k writes/day | reads cached in app | 70% |
| Cloudflare Pages (static files) | free; 20,000 files, 25 MB each | app images, festival art | 70% of file count |
| Google Drive (your personal account) | 15 GB shared with Gmail | encrypted backups (keep last 30) + Panditji documents < 3 GB | 10 GB |
| GitHub Actions (private repo) | 2,000 minutes/month | nightly backup ~3 min + builds | 1,400 min |
| Durable Objects (free plan, SQLite) | 100k requests/day | call signalling only | 70% |
| Firebase Auth (Google) | free | — | — |
| Cloud Messaging | free | — | — |
| Crashlytics / Analytics / App Distribution | free | — | — |
| Realtime TURN | large free monthly allowance (**verify exact number before build**) | audio ~1 MB/min | 70% |
| Workers AI | 10,000 Neurons/day (~150k output tokens on gpt-oss-120b) | next version | 70% |

A daily scheduled Worker checks these numbers and sends a Telegram alert at the "Watch at" level. Free-tier terms can change, so every external service sits behind our own interface and can be swapped.

**Fixed costs:** Play developer account $25 once (~₹2,100); domain ~₹800/year. Everything else is free at this size.

---

## 3. Android app

- **Language and UI:** Kotlin, Jetpack Compose, Material 3 with our own Vidhilok theme (sindoor red, turmeric, Mithila-art accents).
- **Minimum Android:** 8.0 (API 26), which covers almost every low-end phone in use. Target: the latest API level Play requires at launch.
- **Structure:** multi-module, so each feature builds and tests on its own:
  - `app` (entry point, navigation)
  - `core:designsystem`, `core:ui`, `core:network`, `core:database`, `core:data`, `core:model`, `core:i18n`, `core:panchang`, `core:analytics`, `core:flags`
  - `feature:onboarding`, `feature:home`, `feature:panchang`, `feature:library`, `feature:consult`, `feature:booking`, `feature:grouppuja`, `feature:kit`, `feature:feedback`, `feature:profile`, `feature:pandit` (Panditji mode)
- **Pattern:** Unidirectional data flow (screen state → ViewModel → repository → network/cache). Hilt for dependency injection, Kotlin Coroutines + Flow.
- **Offline first:** Room database caches panchang, texts, bookings and profile. WorkManager syncs when the network returns. DataStore for settings.
- **Network:** Retrofit + OkHttp + kotlinx.serialization, with retries and a small HTTP cache.
- **Images:** Coil. App and festival images are served from Cloudflare Pages in WebP at phone-sized sizes. Profile photos are compressed to ~30 KB WebP and stored in D1 (2,000 Panditji × 30 KB ≈ 60 MB).
- **Languages:** Android per-app language setting. Locales: `mai` (Maithili), `hi`, `en`. All text lives in string resources, never in code. Content (texts, festival names) carries its own per-language fields from the server.
- **Size target:** about 10 MB download. R8 shrinking, vector graphics (the splash art is a vector animation, not a video), no heavy SDKs, Baseline Profiles for fast startup on low-end phones.
- **Audio calls:** WebRTC (audio only, Opus codec, low bitrate for weak networks), signalling through a Durable Object, TURN for networks that block direct calls.
- **Quality gates:** unit tests for logic, screenshot tests for key screens, a lint/format check, and a size check that fails the build if the app grows past the limit.

### Roles
- On first open: choose language → choose **Join as Devotee** or **Join as Panditji** → Google login.
- Devotee mode starts at once.
- Panditji mode is **pending** until verified by an admin. Until then, a Panditji can complete their profile but takes no bookings.
- **One role per account.** A Devotee account cannot also be a Panditji account. To change sides, an admin deactivates the current role and the person goes through onboarding again for the other role. Past bookings and payments stay on record.

---

## 4. Backend (Cloudflare Workers)

- TypeScript, Hono router, Zod schemas shared with the admin panel.
- **Auth:** verify the Firebase ID token in the Worker (Google public keys, cached). Roles and status come from our database, not from the app.
- **Rate limits** per user and per IP; Play Integrity check on sensitive actions (booking, payment confirmation, Panditji signup).
- **Cloudflare D1** (SQLite at the edge, reached only through the Worker binding; no public address, no password). Three databases: `vidhilok-core` (users, Panditji, bookings, payments, payouts), `vidhilok-content` (books, verses, festivals, templates), `vidhilok-logs` (audit, notifications, analytics summaries). Flexible data (profiles, settings, content) stored as JSON columns with indexed generated columns; money and bookings in strict tables with constraints. Multi-step money changes use `batch()` (all or nothing). Schema changes as numbered migration files (`wrangler d1 migrations`). Primary location hint: Asia-Pacific.
- **Feature switches** live in KV (`flags:{service}:{city}`) and are sent to the app with a short cache time.
- **Scheduled jobs (cron):** booking reminders, unpaid-puja follow-ups, backup trigger (the backup itself runs in GitHub Actions, see section 10), free-tier usage alerts, account deletions due.
- **Logs:** structured logs; an audit log collection for every admin action and every money-related change.

### Main tables (D1)

| Collection | Holds |
|---|---|
| `users` | profile, language, city, roles, profession segment, trust level (Vishwasniya Parivar), consent records |
| `pandits` | profile, traditions, services, areas, availability, verification status, documents (stored in a private Google Drive folder; only the file ID is kept here) |
| `services` | catalogue: puja types, durations, published prices per city, token amount |
| `bookings` | family, Panditji, service, slot, address (encrypted), status history, token and balance status |
| `consultations` | slot, Panditji, call status, notes, follow-up reminders |
| `group_pujas` | event, temple/location, live link, enrolled names, payments |
| `kits` / `kit_orders` | kit contents, price, delivery status |
| `payments` | every amount in or out, method, reference, who confirmed it |
| `payouts` | what is owed to each Panditji and when it was paid |
| `feedback` | ratings, comments, moderation status |
| `content` | texts, chapters, verses (IDs ready for Sahayak), festivals, quotes |
| `flags`, `audit_log`, `deletion_requests`, `grievances` | operations and compliance |

Phone numbers and addresses are encrypted in the database. Phone numbers are never shown to the other side: calls go through the app.

---

## 5. Payments (families pay for home puja, group puja and kits)

Rules from brief v4: token ₹251 / ₹1,001, the balance after "Puja complete", kit 100% in advance, cancellation and reschedule rules, unpaid families can't rebook, Vidhilok guarantees Panditji's pay.

**Two stages:**
1. **APK test (family and friends):** the app records bookings, but money is paid outside the app (UPI to you or to Panditji), and an admin marks it as paid. This tests the whole flow with no financial setup.
2. **Play launch:** in-app payment. Options:
   - **UPI intent** to your merchant UPI ID: no fees, but the app can't fully confirm the payment, so an admin or a bank-statement check confirms it.
   - **A payment gateway** (Razorpay, Cashfree, PhonePe PG): automatic confirmation and refunds, about 2% per payment, needs KYC.

   **DECIDE before Play launch, with a CA:** collecting money for pandits as an individual has tax implications. It may require GST registration as an e-commerce operator, and income must be shown correctly. A short session with a CA before the first rupee flows is part of compliance.

**Play rules:** pujas, visits and kits are real-world services, so they are paid outside Play Billing (allowed). **Premium (next version) is digital and must use Google Play Billing.** Play keeps 15%, and a personal account with in-app sales shows a public address in the Play listing.

---

## 6. AI answers (Sahayak, next version)

- Answers only from our own verse cards (RAG). Every answer shows the verse it used, plus "Ask a Panditji" when nothing matches.
- **Model:** open-weight gpt-oss (120b for answers, 20b for cheap tasks such as summaries), on free tiers:
  - **Primary:** Cloudflare Workers AI (same platform as our API, 10,000 Neurons a day free).
  - **Fallback:** Groq free tier.
  - All behind one interface, so a provider can be swapped in one place.
- **Do not use free tiers that train on user data** (for example, some free plans of other providers); that would break our privacy promise.
- Save every answer for a question so the same question is never paid twice; daily limit per user.
- Play AI policy: label AI answers, give a "Report this answer" button, keep a log of reported answers.

---

## 7. Panchang

- Calculated on the phone with **Astronomy Engine (MIT licence)** for sunrise, sunset and the positions of the Sun and Moon. Tithi, nakshatra, yoga and karana are derived from those.
- **Not Swiss Ephemeris:** it is AGPL, which would force us to publish our code, since the repository is now private. Its commercial licence costs money.
- Mithila calendar rules (festival dates, vrat rules) are kept as data the admin can edit, checked by a pandit against a printed Mithila panchang for at least one full year before launch.

---

## 8. Content and copyright

- **Version 1: original texts only,** all centuries old and out of copyright: Hanuman Chalisa (Tulsidas), Durga Saptashati (Markandeya Purana), Bhagavad Gita (Sanskrit).
- **We type and check our own digital copies.** Don't copy layouts, notes, translations or meanings from a modern edition (Gita Press and others); those can be copyrighted.
- Meanings and translations come later, written by our own pandits under a written agreement that gives Vidhilok the rights.
- Voice recordings (Mithila Swar, next version) need a signed consent and rights form from each singer.
- Not legal advice: one lawyer review before the Play launch covers this and the items in section 9.

---

## 9. Compliance from day one

### Google Play
- Target the latest required API level; ask for each permission only when needed, with a reason screen:
  - microphone: calls
  - notifications: reminders
  - approximate location: city and panchang (no precise location needed)
- Data Safety form that matches what the code collects (we keep a data inventory in `docs/DATA_INVENTORY.md`).
- **Account deletion** inside the app and from a web page.
- Privacy policy and terms on our website, linked in the app and in Play.
- **User content (feedback, reviews):** report and block, moderation queue, rules shown before posting.
- **AI content (next version):** labels and a report button.
- **Payments:** real-world services outside Play Billing; digital Premium through Play Billing.
- Content rating questionnaire; no health or "guaranteed result" claims in pujas or listings.
- **Closed test before production:** personal accounts need at least 12 testers opted in for 14 days in a row.

### India
- **DPDP Act and Rules 2025:**
  - a consent notice in all three languages, with purposes listed separately: account, bookings, profession segment, marketing
  - users can withdraw consent, see their data, correct it and erase it
  - collect only what we need; delete data we no longer need
  - breach response plan
  - **18+ only** (age confirmed at signup), so no parental consent is needed
- **IT Rules 2021:** grievance officer named in the app and on the website; acknowledge complaints within 24 hours and resolve them within 15 days; a tracked `grievances` collection.
- **Consumer Protection (E-Commerce) Rules 2020:**
  - show the total price before payment
  - cancellation and refund policy shown before booking
  - Panditji details visible to the family (name, verified status, rating)
  - no fake reviews
  - grievance officer
- **Profession segments:** the purpose is disclosed in the consent notice; the concession is shown openly; the same published price for all; a lawyer review before launch.
- **Panditji verification:** don't store Aadhaar numbers; use DigiLocker or masked/offline Aadhaar and keep only "verified on (date) by (admin)".
- **Safety:** verified-Panditji badge, share-booking-details with a family member, an SOS button in an active booking, report a Panditji.
- **Tax:** CA review before collecting money (section 5).

---

## 10. Security

- Firebase App Check + Play Integrity on the API.
- Secrets only in Cloudflare secrets, never in the app or the repository.
- TLS everywhere; sensitive fields encrypted with a key held in Cloudflare secrets.
- Admin panel: Google login with an allow-list of admin emails, plus a second factor.
- **Nightly backup without any card:** a scheduled GitHub Actions job (private repo) exports each D1 database (`wrangler d1 export`), compresses and encrypts it with `age`, and uploads it to a private Google Drive folder (preferably a separate backup Google account), keeping 7 daily, 4 weekly and 12 monthly copies (~1.2 GB). Layer 1 is D1 Time Travel (restore to any minute in the last 7 days); layer 3 is a monthly copy to Akhil's laptop or external drive. One tested restore before launch. The encryption key lives only in your password manager and GitHub secrets.
- Audit log for every admin action and money change.

---

## 11. Signing, testing and release

1. Create **one upload key** now. Store it in two safe places (password manager + offline drive). Losing it means users can't update.
2. **Testers' APK:** shared through **Firebase App Distribution** (free). Testers get an email, install, and get updates automatically. No sideloading confusion.
3. **Same app ID and same signing key** from the first test APK, so moving to Play doesn't force testers to uninstall.
4. **Play Console (personal account):** closed testing with 12+ testers for 14 days, then production review.
5. Google's developer verification for apps installed outside Play starts on 30 Sep 2026 in four other countries, not India; worldwide rollout is planned from 2027. We register in the Android Developer Console anyway, so the APK keeps installing normally.

Version numbers: `MAJOR.MINOR.PATCH` with a build number from CI; release notes in all three languages.

---

## 12. Admin panel

- Web app (React + TypeScript on Cloudflare Pages) that works on a phone screen and installs like an app.
- **Screens:**
  - Panditji verification queue
  - bookings and payments board
  - mark payment received
  - refunds
  - service switches by city
  - prices
  - content editor
  - festival calendar
  - feedback moderation
  - grievances
  - deletion requests
  - free-tier usage
- **Alerts** to your phone through a Telegram bot:
  - new Panditji signup
  - new booking
  - unpaid after 24h
  - SOS
  - complaint
  - usage at 70%

---

## 13. Build order

| Step | What gets done | You can see |
|---|---|---|
| 0 | Accounts (Firebase, Cloudflare + D1, private GitHub repo), upload key, project skeleton, CI | App with splash screen and language choice installs on your phone |
| 1 | Login, roles, profile, consent screens, account deletion | Sign in as Devotee or Panditji |
| 2 | Panchang, festivals, daily quote, Shubhkamna card | Home screen works offline |
| 3 | Library (3 texts) | Read Hanuman Chalisa in-app |
| 4 | Admin panel: Panditji verification, switches, content | Approve a Panditji from your phone |
| 5 | Consultation booking + audio call | Family calls a Panditji in-app |
| 6 | Panditji at Home booking, cancellation, reschedule, "Puja complete" | Book a real puja end to end |
| 7 | Group Puja, kits, feedback | Enrol names, order a kit |
| 8 | Payments stage 1, alerts, backups, usage checks, privacy pages | **APK test with family and friends** |
| 9 | Fixes from testing, payments stage 2, Play listing, closed test (14 days) | Play Store launch |

Each step ends with a working app on your phone. You test it, and we move on.

---

## 14. Decisions still open

1. ~~Tagline~~ decided: Maithili "विधि सँ, श्रद्धा सँ", Hindi "विधि से, श्रद्धा से", English "Rooted in ritual, guided by faith". Splash: Madhubani line art, devotee offering arghya from a lota at a temple at dawn.
2. Payments at Play launch: UPI intent or a gateway (after a CA consultation).
3. Prices, token amounts, profession list and concession budget (from brief v4's open list).
4. Domain name (for the website, privacy policy and deletion page).
5. Who reviews Maithili translations of the app text.
