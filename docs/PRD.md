# Vidhilok (विधिलोक) — Product Requirements Document

| | |
|---|---|
| Version | **1.0.1 (approved baseline for the build)** |
| Date | 22 Dec 2026 |
| Owner | Akhil Anand |
| Status | Approved by Akhil on 22 Dec 2026. Changes from here are new versions with a change-log entry. |
| Related | [Engineering Requirements](ENGINEERING.md) · [Database Design](DATABASE.md) · [API Design](API.md) · [Design System](DESIGN.md) |

**Tagline**

- Maithili: **विधि सँ, श्रद्धा सँ**
- Hindi: **विधि से, श्रद्धा से**
- English: **Rooted in ritual, guided by faith**

**Promise line (in-app and listing):** **Sahi Daam, Bharosemand Panditji** — fair price, trusted Panditji.

**How to read this document:** each feature has an ID (F1, F2 …), user stories, numbered rules (R-…) and acceptance criteria ("done when …"). Section 15 records every decision made so far; section 16 lists what is still open.

---

## 1. Why Vidhilok exists

Maithil and Bihari families, in Mithila and across India, want to do their pujas and sanskars **the way their own family tradition does them**. Today:

1. **Correct vidhi is hard to find.** Generic apps show North-Indian or South-Indian practice, not Mithila's. Elders who knew the details are often far away.
2. **Finding a trusted Panditji is hard,** especially for families living in Delhi, Pune or Bengaluru. Word of mouth doesn't travel across cities.
3. **Prices are unclear and payment feels risky.** Families don't know what is fair, and paying a large advance to a stranger feels unsafe.
4. **Panditji lack reach, dignity and fair pay.** Good pandits depend on a few local families; existing platforms take large cuts and treat them as vendors.
5. **Existing apps sell fear** (doshas, "remedies", astrology upsells) and expensive online chadhava.

**Vidhilok's promise:** *Families get correct tradition and content for free. Panditji get dignity, fair pay and reach. Vidhilok earns only when it connects the two with trust.*

---

## 2. Goals for version 1

| # | Goal | How we know (section 12) |
|---|---|---|
| G1 | Families use Vidhilok for devotion (panchang, texts, festivals) | Weekly active users; D7 retention ≥ 20% |
| G2 | Families get free, trusted guidance from a Panditji | Consultations completed; rating ≥ 4.5 |
| G3 | Families book a Panditji at home with confidence | Bookings completed; cancellations < 10% |
| G4 | Panditji earn fairly and on time | Payouts within 1–3 days: 100% |
| G5 | The app works well on low-end phones and weak networks | Download ≤ 15 MB; crash-free users ≥ 99.5% |
| G6 | Fully compliant with Google Play and Indian law from day one | Section 11 checklist passes before each release |

**Not goals in version 1** (see section 14): astrology, online chadhava/donations, iOS, users outside India, video calls, AI answers, Premium, daily quote.

---

## 3. Who uses Vidhilok

| Persona | Who | Needs | Typical phone |
|---|---|---|---|
| **P1 Pravasi family** (primary) | Maithil/Bihari family living in Delhi NCR or another city | Mithila panchang, a trusted Panditji nearby, clear price, festival reminders | Mid-range Android, good network |
| **P2 Bihar family** | Family in Darbhanga, Madhubani, Patna, Muzaffarpur, Bhagalpur… | Panchang and vidhi in Maithili/Hindi, quick consultation, booking in town | Low-end Android, patchy network |
| **P3 Elder** | Parent or grandparent of P1/P2 | Large text, Maithili, simple navigation, reading texts | Low-end Android, shared phone |
| **P4 Panditji** | Pandit in Bihar or Delhi NCR serving Maithil/Bihari families | More families, guaranteed pay, simple schedule, respect | Low-end/mid Android |
| **P5 Admin** | Akhil and, later, a small ops team (including the platform's **lead Panditji**) | Verify Panditji, assign bookings, watch money, switch services, answer complaints | Laptop and phone |

**Roles in the app:** Devotee (P1–P3), Panditji (P4), Admin (P5, web panel only).
**One role per account** (rule R-ROLE-1).

---

## 4. Releases

| Release | Audience | What ships |
|---|---|---|
| **R1-α (APK test)** | 15–25 family and friends + your 5–10 Panditji | All R1 features **plus Brahman Bhoj visible**; payments by UPI to Vidhilok's UPI, confirmed by admin |
| **R1 (Play Store launch)** | Public, all of India; bookings in Bihar and Delhi NCR | R1-α minus Brahman Bhoj (hidden by switch) + fixes from testing; after the 14-day closed test |
| **R2** | Public | Premium, meanings/translations, tradition-wise vidhi, Sahayak (AI from texts), Mithila Swar audio, more books, payment gateway (if volume needs it) |
| **Later** | — | Users outside India, video calls, WhatsApp login, prasad, Chhath features |

Every service has an **admin switch per city** (on / off / "coming soon").

---

## 5. Product principles

1. **Maithili first.** Every screen, notification and message exists in Maithili, Hindi and English.
2. **Tradition, not fear.** No doshas, no "guaranteed results", no astrology, no pressure selling.
3. **Free by default.** Content, panchang, consultation and the app are free. Families pay only for real-world services (Panditji at home, group puja, Brahman Bhoj, kit add-on).
4. **Trust both ways.** Small token to book, verified and photographed Panditji, Panditji's pay guaranteed and fast.
5. **Light and offline.** ≤ 15 MB download (target 10 MB), works on 2 GB RAM phones, key content works with no internet.
6. **Dignity for Panditji.** Called "Panditji" everywhere; paid within 1–3 days.
7. **Private by design.** Collect only what is needed; phone numbers never shown to the other side.

---

## 6. Global requirements (apply to every screen)

### 6.1 Languages
- R-LANG-1: Three languages: Maithili (`mai`), Hindi (`hi`), English (`en`). Changeable anytime in Settings, applies instantly.
- R-LANG-2: Content has its own text per language; if a translation is missing, show Hindi, then English.
- R-LANG-3: Indian number and date formats (₹1,001; 21 दिसम्बर 2026). Dates also show the Hindu date (tithi, month, paksha).
- R-LANG-4: Maithili and Hindi in Devanagari (Tirhuta script later). App text in Maithili is checked by the admin.

### 6.2 Accessibility
- R-A11Y-1: Text scales with the phone's font size up to 200% without breaking layouts.
- R-A11Y-2: Every button has a spoken label for screen readers; touch targets ≥ 48 dp.
- R-A11Y-3: Colour contrast meets WCAG AA.

### 6.3 Offline and weak networks
- R-OFF-1: Panchang (next 12 months), festivals, downloaded texts, profile and upcoming bookings work offline.
- R-OFF-2: Offline actions (feedback, profile edits) are queued; bookings and payments need a connection and say so clearly.

### 6.4 Look and feel
- The full look and feel is in the **[Design System](DESIGN.md)**.
- Colours: the five elements (Pancha Tattva): earth, water, fire, air, space; calm and devotional, with night mode.
- **Opening screen:** an aripan is drawn on an earth floor, the five element signs appear around it, a diya is lit, then the name and tagline appear in the chosen language. About 4 s on first open only (tap to skip); under 1 s after that.
- After a language is chosen, every word on every screen is in that language, including the app name.

---

## 7. Features — Devotee

### F1. Onboarding, login and role
**Stories:** As a new user, I choose my language first, then **Join as Devotee** or **Join as Panditji**, then sign in with Google in one tap.

**Flow:** Opening screen → Language → Role → Consent notice → Google sign-in → Profile basics → Home.

**Profile basics (Devotee):** name (from Google, editable), city (approximate location or chosen from a list), family tradition/gotra *(optional)*, profession *(optional, see F12)*, year of birth, phone number (needed before the first booking, kept private).

**Rules**

- R-ROLE-1: One email is one role: a devotee or a Panditji, never both. The person picks the door on the Welcome page; if the email already has an account of the other role, the app says so and offers to open that account or use another email. The only exceptions are emails listed in the server secret `DUAL_ROLE_EMAILS` (verified by Google), which hold two separate accounts and can switch between them. To change, the user raises a request in Settings; an admin deactivates the current role; the user completes onboarding for the other role. Past bookings and payments stay on record.
- R-ROLE-2: Panditji accounts start as **Pending** until onboarding is complete (F16).
- R-AGE-1: **No age limit to use the app.** Because Indian law (DPDP Act) treats anyone under 18 as a child:
  - a user under 18 needs a **parent or guardian's consent** (the parent confirms from their own Google account or phone, in the app) before their data is saved beyond the language choice;
  - users under 18 can read content and use panchang, but **paid bookings and consultations are made by an adult** (a minor cannot enter a binding contract). The app asks them to have a parent book.
  - no tracking-based ads or behavioural analytics for under-18 users.
- R-CONSENT-1: The consent notice lists each purpose separately (account, bookings and payments, reminders, profession for analytics, app analytics). Optional purposes are off until the user turns them on.

**Done when:** a new adult user reaches Home in ≤ 60 seconds; the consent record (what, when, version, and parent consent where needed) is stored.

### F2. Home (Devotee)
1. Today: date + tithi, sunrise/sunset, any festival or vrat today/tomorrow.
2. Quick actions: **Free consultation**, **Book Panditji**, **Group Puja**, **Brahman Bhoj** (while switched on), **Library**, **Shubhkamna card**.
3. My upcoming bookings/consultations with status.
4. Upcoming festivals (next 3), each with "Remind me".
5. Services switched off for the user's city show as "Coming soon to your city" (no dead ends).

**Done when:** Home loads from cache in < 1 s on a 2 GB RAM phone and works offline except bookings.

### F3. Panchang and festivals
- Daily panchang: tithi, paksha, nakshatra, yoga, karana, sunrise, sunset, moonrise, Rahu kaal, shubh muhurat windows, Hindu month and samvat.
- **Mithila calendar:** festivals and vrats as observed in Mithila (Jur Sital, Madhushravani, Kojagara, Chaurchan, Sama-Chakeva, Vivah Panchami…), editable by admin.
- Calculated on the phone for the user's city; works offline.
- Festival page: what it is, date and timings, related puja, "Book Panditji for this", "Remind me" (day before and/or morning of).
- R-PAN-1: Values must match the **Vishwavidyalaya Panchang** (Kameshwar Singh Darbhanga Sanskrit University) for every day of a full year in our test set before R1.
- R-PAN-2: No predictions, horoscopes or "good/bad for you" claims.

### F4. Shubhkamna card
- Pick a festival/occasion template, add names ("from the Jha family"), share to WhatsApp as an image. Small Vidhilok logo in a corner.
- Templates are managed by admin; artwork is ours or licensed.
- *(The daily quote is removed from the app and from notifications.)*

### F5. Library (texts)
**R1 books:** Hanuman Chalisa, Durga Saptashati, Bhagavad Gita — **original text only** (meanings in R2). More books added over time.

- Browse book → chapter → verse; search in Devanagari or Roman letters.
- Reader: font size, day/night/sepia, bookmark, continue reading, download for offline.
- Every verse has a permanent ID (needed for R2 Sahayak).
- R-LIB-1: Only copyright-free texts, our own typed and checked copy. Nothing copied from a modern publisher's translation, notes or layout.
- R-LIB-2: Each book records its source and who checked it.

### F6. Free consultation with a Panditji
**Stories:** As a family, I can talk to a Panditji for free to ask which puja to do, when, and how; afterwards I get a short summary and can request the suggested puja.

**Flow:** topic → short note (text or voice) → language → slot (next 7 days) → confirmation → reminders 1 h and 10 min before → in-app **audio call** → Panditji's summary → rating.

**Rules**

- R-CON-1: **No time limit** on a consultation; the Panditji ends the call when the family's questions are answered. Slots are booked in 30-minute steps for scheduling only.
- R-CON-2: **1 free consultation per family per month.**
- R-CON-3: Calls are in-app only; neither side sees the other's phone number. **Not recorded** in R1.
- R-CON-4: Within 2 hours the Panditji writes a summary: suggested puja, date window, notes, optional 60-second voice note. One tap turns it into a booking request.
- R-CON-5: Up to **2 follow-up reminders** about the suggested puja; the family can stop them with one tap.
- R-CON-6: Family misses 2 consultations → waits 30 days. Panditji misses one → family gets priority rebooking and admin is alerted.
- R-CON-7: **Consultations are unpaid for the Panditji.** In return, every consultation a Panditji gives (count, rating, conversions to bookings) is recorded and shown to the admin; the admin uses it to prefer that Panditji when assigning paid bookings. No fixed formula in R1; analytics decides later.

**Done when:** a call connects within 10 s on 4G and stays usable on a weak network; the summary arrives; a booking request can be made from it.

### F7. Panditji at Home (Sampoorna puja)
**Stories:** As a family, I choose the puja, date and place, see the full price before requesting, pay a small token to book, and see who is coming once the admin assigns a Panditji: name, photo, tradition, languages, rating, Verified.

**Flow:** choose puja → date/time → address → add samagri kit? → **price breakdown** → **send request** + pay token → admin assigns a Panditji → Panditji accepts → **confirmed** (family sees the Panditji's profile) → reminders → puja day: Panditji marks **Arrived** → family pays the balance on Vidhilok's QR/link (F11) → Panditji starts → **Puja complete** → rate.

**Rules**

- R-PRICE-1: One published price per puja per city, shown in full before the request: Dakshina (includes Vidhilok's margin) + travel (if any) + kit (if chosen) = total; token now; balance on the puja day before it starts. No hidden charges. Starting price list: section 13.
- R-SIZE-1: A puja is **Large** if it usually takes **more than 3 hours**; otherwise **Small**. Each service carries an expected duration set by admin, which decides its size. Brahman Bhoj is always Large.
- R-ASSIGN-1: **The admin assigns the Panditji.** The admin panel suggests Panditji who are verified, perform this puja, serve this area, are free then and speak the family's language, ranked using consultation activity, ratings and distance (R-CON-7). The admin picks one.
- R-ASSIGN-2: The assigned Panditji accepts within **2 hours**; otherwise the admin is alerted to assign another.
- R-ASSIGN-3: If no Panditji can be assigned within 24 hours (or before the puja, whichever is sooner), the family is told and the token is refunded in full.
- R-MARGIN-1: Vidhilok's margin inside the published price is **₹500 per Small puja** and **up to ₹1,000 per Large puja**.

**Done when:** a family can send a request in ≤ 8 taps after choosing the puja; the admin is alerted instantly; family and Panditji get reminders 1 day and 2 hours before.

### F8. Group Puja (and live)
- R-GP-1: Prices: one person **₹151–251**, couple **₹251–351**, family **₹501** (exact per event set by admin).
- R-GP-2: Each event shows temple/location, Panditji, date, time and what is included. **No prasad delivery.**
- R-GP-3: Enrolled names and gotra are read in the sankalp; confirmation and reminder sent.
- R-GP-4: Live via a YouTube unlisted link inside the app. If it fails, admin posts a backup link and everyone enrolled is notified. Recording available for 7 days.
- R-GP-5: Event cancelled → full refund automatically.

### F9. Samagri kit (add-on only)
- Vidhilok is not an online shop: a kit can only be **added to a Panditji at Home or Brahman Bhoj booking**, never bought alone.
- Each puja can have a kit with an item list and price shown before the request.
- R-KIT-1: The kit price is paid **with the token** when the request is sent.
- R-KIT-2: Who buys and brings the kit is decided internally by the Panditji and admin; the app records the decision and the kit cost for the payout.
- R-KIT-3: Kit removed or booking cancelled 24 h or more before the puja → kit amount refunded in full.

### F10. Brahman Bhoj
- **Visible and bookable in R1-α (testing); hidden by its switch at the Play launch,** and turned on per city later.
- Choose 5, 7, 11 or 21 Brahmans with one **Mukhya Brahman**; date, place, menu note.
- Always Large (₹1,001 token). Brahmans are assigned by the admin (R-ASSIGN-1).
- Price: section 13.

### F11. Payments and token
**How money moves (R1-α and R1): UPI to Vidhilok's UPI ID**, no payment gateway. A gateway is considered only when volume grows.

- R-PAY-1 **Token:** Small puja **₹251**; Large puja **₹1,001**. Part of the total, not extra. Paid in the app when the request is sent (UPI QR or "pay with UPI app" link to Vidhilok's UPI ID), together with any kit.
- R-PAY-2 **Balance:** paid on the puja day **before the puja starts**. The Panditji's app shows **Vidhilok's payment QR/link** for that booking (created by admin, with the exact amount). The family scans and pays; the Panditji starts once the app shows "Payment received". Money always goes to Vidhilok, never to the Panditji directly.
- R-PAY-3 **Payment confirmation:** in R1 the admin confirms each UPI payment against the bank statement (the app shows "Payment pending confirmation" until then); the Panditji may start once the family shows the UPI success screen and the admin confirms by phone if needed.
- R-PAY-4 **Cancellation by family:** any puja can be cancelled **until 11:59 pm the day before**; not on the puja day. **10% of the total price** is kept, only from what was paid, and a reason is required. *(Changed 25 Dec 2026 with the final Bookings design; DESIGN 7.6.)*
- R-PAY-5 **Reschedule:** the date of a booking cannot be changed; the family cancels and books again. *(Changed 25 Dec 2026 with the final Bookings design.)*
- R-PAY-6 **Cancellation by Panditji:** admin assigns another; if none, full refund. Repeated cancellations lead to suspension.
- R-PAY-7 **Refunds** in **5–7 working days** to the UPI it came from. Admin can approve emergency refunds (death in family, medical) at any time.
- R-PAY-8 **Family doesn't pay before the puja:** the Panditji taps **"Payment not received"**, which alerts the admin at once. If the balance is still unpaid **30 minutes** after that alert, the Panditji may leave; he **keeps the token** as compensation, the booking is marked "Cancelled — unpaid", the family loses Vishwasniya status and must pay the token again for the next booking.
- R-PAY-9 **Panditji payouts:** within **1–3 days of "Puja complete"**, by UPI/bank transfer, with a statement in the Panditji app. **Vidhilok guarantees the Panditji's pay** for every completed puja.

### F12. Profession (data only)
- The family may give its profession (optional, list + "Other"). The purpose shown: "to understand our users and improve services".
- R-PROF-1: Profession **never changes price, token, concession or any payment rule.** There are no segments and **no concessions** in R1.
- R-PROF-2: Profession is used only for aggregated analytics; it is not shown to Panditji.
- R-TRUST-1 **Vishwasniya Parivar:** after **2 bookings paid on time**, any family books with **no token**. Lost after one unpaid booking (R-PAY-8). This is based only on payment history, never on profession.

### F13. Aapki Raay (feedback and ratings)
- After each consultation/booking: 1–5 stars for the Panditji and for Vidhilok, optional tags and comment. App feedback form in Settings.
- R-FB-1: Ratings show on a Panditji profile after 3 ratings.
- R-FB-2: Comments moderated before showing; users can report; Panditji can reply once.
- R-FB-3: No paid, incentivised or fake reviews.

### F14. Profile, settings and privacy
- Profile: name, photo, city, address book, family members (names, gotra for sankalp), profession.
- Settings: language, notifications per type, text size, theme, downloaded books.
- **Privacy centre:** see, download and correct my data, withdraw optional consents, **delete my account** (payment records kept as the law requires).
- Help: FAQs, support, **Grievance Officer** contact, terms, privacy and refund policies.

### F15. Safety
- R-SAFE-1: Only **Verified** Panditji, **with a profile photo**, can be assigned; badge and photo on their profile.
- R-SAFE-2: During an active home booking the family can **share booking details** (Panditji's name, photo, time) with a family member.
- R-SAFE-3: Either side can **report** the other; serious reports suspend the account pending review.
- R-SAFE-4: Panditji see the exact address only after confirmation, until 24 h after the puja.
- *(No SOS button in R1.)*

---

## 8. Features — Panditji

### F16. Panditji mode
**Onboarding**

1. Language → **Join as Panditji** → consent → Google sign-in.
2. Profile: name, **profile photo (mandatory, clear face)**, date of birth, languages, traditions, pujas performed, experience, home city and areas served, short intro (text or 60-second voice).
3. **Aadhaar (mandatory):** verified through Aadhaar offline verification (scan of the QR on the Aadhaar card / paperless offline e-KYC, or DigiLocker), with the Panditji's consent. Rules in R-PAN-ID-5.
4. **Knowledge check:** the admin decides which senior Panditji acts as **lead Panditji** for each check and schedules the call with them; who checks basic knowledge of vidhi and the pujas the Panditji listed, and records pass/fail with notes.
5. Bank/UPI details for payouts.
6. Status: **Pending → Verified** (or **Rejected** with reason). Target: within **24–48 hours** of completing steps 1–5.

A Panditji **without a profile photo, Aadhaar verification or a passed knowledge check cannot be verified.**

**Daily use:** today's bookings and consultations, earnings, availability (weekly schedule + blocked dates), accept/decline assigned bookings within 2 hours, navigation, **Arrived**, show **payment QR/link** to the family, **Puja complete**, consultation summaries, payout statements, ratings with one reply, reliability score, consultation count.

**Rules**

- R-PAN-ID-1: Panditji never see a family's phone number or profession, nor payment details beyond "paid / pending" for their own booking.
- R-PAN-ID-2: Pay is guaranteed for completed pujas and paid within 1–3 days.
- R-PAN-ID-3: Reliability score = on-time, cancellations, completion, rating; low score → admin review.
- R-PAN-ID-4: No extra money beyond the published price; voluntary gifts outside the app are not handled by Vidhilok.
- R-PAN-ID-5 **Aadhaar handling (Aadhaar Act and DPDP):** used only to verify identity; the Panditji is told why and consents; Vidhilok stores only the **last 4 digits**, name and date of birth as verified, and the verification date — never the full Aadhaar number or a copy of the card; any uploaded image is deleted right after verification.

---

## 9. Admin panel

### F17. Admin (web, works on phone, installable)
Login: Google (allow-listed emails) + second factor. Roles: **Admin** and **Lead Panditji** (knowledge checks and content review only).

| Area | What admin can do |
|---|---|
| Dashboard | Today's requests, bookings, consultations, payments to confirm, payouts due, new users, Panditji pending, free-tier usage |
| Booking requests | New requests, suggested Panditji (R-ASSIGN-1), assign, reassign, alerts when not accepted in 2 h |
| Panditji | Onboarding queue (photo, Aadhaar result, knowledge-check call scheduling and result), verify/reject, suspend, edit areas/services, reliability, consultation stats |
| Families | Search, bookings, deactivate role (R-ROLE-1), block |
| Payments & payouts | Create per-booking payment QR/link, confirm UPI payments, refunds, payout list (1–3 days), mark paid, export CSV |
| Services & prices | Pujas, expected duration (sets size), price per city, tokens, margin, kits |
| Switches | Each service on / off / coming soon per city (Brahman Bhoj on for testing, off for launch) |
| Content | Books, verses, festivals, card templates, FAQs, Maithili app text review |
| Group Puja | Events, temple, price, live and backup links, printable sankalp name list |
| Moderation | Comments, reports |
| Compliance | Grievances (24 h acknowledge / 15 days resolve), data and deletion requests, consent versions, parent consents |
| Audit | Every admin action logged |

**Alerts to the admin's phone (Telegram bot):** new booking request, new Panditji signup, booking not accepted in 2 h, payment to confirm, payout due, report/complaint, free-tier usage ≥ 70%, backup failed.

---

## 10. Notifications

| Event | To | Can turn off? |
|---|---|---|
| Request received / Panditji assigned / confirmed / changed / cancelled | Family, Panditji | No |
| Reminder 1 day and 2 h before puja | Family, Panditji | No |
| Consultation reminder 1 h and 10 min before | Family, Panditji | No |
| New assigned booking | Panditji | No |
| Payment received / pending confirmation | Family | No |
| Consultation follow-up (max 2) | Family | Yes |
| Festival reminders | Family | Yes |
| Group puja live / backup link | Enrolled families | No |
| Verification steps and result, knowledge-check call time | Panditji | No |
| Payout sent | Panditji | No |

R-NOTIF-1: No marketing push without opt-in; at most **1 non-transactional push per day**. No daily-quote notification.

---

## 11. Non-functional requirements

| Area | Requirement |
|---|---|
| App size | Download ≤ 15 MB (target 10 MB) |
| Devices | Android 8.0+, 2 GB RAM, screens from 5 inches |
| Speed | Cold start ≤ 2.5 s on a 2 GB phone; cached screens < 1 s |
| Reliability | Crash-free users ≥ 99.5%; API uptime ≥ 99.5% |
| Calls | Connect ≤ 10 s; usable at 32 kbps |
| Battery/data | No background location; images ≤ 100 KB |
| Security | Play Integrity, encrypted phone/address, admin 2FA, audit log |
| Privacy | DPDP Act & Rules 2025 (including parent consent for under-18s); Aadhaar Act rules for Panditji ID; deletion within 30 days of request |
| Cost | Free tiers only, **no credit card**, for 20,000 users |
| Backups | Nightly encrypted backup; tested restore before R1 |
| Compliance | Google Play policies; IT Rules 2021 (grievance officer); Consumer Protection (E-Commerce) Rules 2020; CA review before money flows through Vidhilok's UPI at scale |

---

## 12. Success metrics (first 90 days after R1)

| Metric | Target |
|---|---|
| Install → sign-up | ≥ 60% |
| Sign-up → profile complete | ≥ 80% |
| Uninstall within 24 h | < 20% |
| D7 / D30 retention | ≥ 20% / ≥ 10% |
| Consultation rating | ≥ 4.5 |
| Consultation → booking request | ≥ 15% |
| Bookings completed / month | 20 → 100 → 300 |
| Request → Panditji assigned within 2 h | ≥ 90% |
| Payouts within 3 days | 100% |
| Verified Panditji | 10 → 50 → 150 |
| Crash-free users | ≥ 99.5% |

**Analytics** (no personal data in events; aggregated only): onboarding steps, language and role chosen, sign-up, panchang and book views, cards shared, consultations booked/completed (per Panditji), requests sent/assigned/confirmed/completed/cancelled, payments, group puja enrolment, feedback, **profession mix** (R-PROF-2).

---

## 13. Starting price list (placeholders)

**These are placeholder prices** based on public listings of booking platforms (Delhi Satyanarayan from about ₹4,100 with samagri, Griha Pravesh from about ₹5,100–6,500, Patna Vivah from about ₹5,100) and adjusted down for Bihar. Admin edits them anytime. Prices **include Vidhilok's margin** (₹500 Small, ₹1,000 Large) and **exclude the kit**.

| # | Puja | Usual time | Size | Delhi NCR | Patna | Other Bihar cities |
|---|---|---|---|---|---|---|
| 1 | Satyanarayan Katha | 2 h | Small | ₹3,100 | ₹2,100 | ₹1,800 |
| 2 | Griha Pravesh | 3–4 h | Large | ₹6,100 | ₹4,500 | ₹3,500 |
| 3 | Rudrabhishek | 2 h | Small | ₹3,500 | ₹2,500 | ₹2,100 |
| 4 | Mundan Sanskar | 3–4 h | Large | ₹5,100 | ₹3,800 | ₹3,100 |
| 5 | Upanayan (Janeu) | Full day | Large | ₹15,000 | ₹11,000 | ₹8,500 |
| 6 | Vivah | Full day | Large | ₹21,000 | ₹15,000 | ₹11,000 |
| 7 | Namkaran | 1.5 h | Small | ₹2,500 | ₹1,800 | ₹1,500 |
| 8 | Annaprashan | 1.5 h | Small | ₹2,500 | ₹1,800 | ₹1,500 |
| 9 | Bhoomi Pujan / Vastu Shanti | 2.5 h | Small | ₹4,100 | ₹3,100 | ₹2,500 |
| 10 | Durga Saptashati Path (one day) | 4 h | Large | ₹5,100 | ₹3,800 | ₹3,100 |
| 11 | Sundarkand Path | 2.5 h | Small | ₹2,800 | ₹2,100 | ₹1,800 |
| 12 | Navgraha Shanti | 2.5 h | Small | ₹3,500 | ₹2,500 | ₹2,100 |
| 13 | Maha Mrityunjaya Jaap (with multiple Panditji) | Multi-day | Large | ₹21,000 | ₹15,000 | ₹11,000 |
| 14 | Lakshmi–Ganesh Puja (Diwali, shop/home) | 1.5 h | Small | ₹2,100 | ₹1,500 | ₹1,200 |
| 15 | Barsi / annual Shraddh | 3 h | Small | ₹3,100 | ₹2,100 | ₹1,800 |
| 16 | Ekadasha–Dvadasha (shraddh after death) | Full day | Large | ₹11,000 | ₹7,500 | ₹5,500 |
| 17 | Kojagara / Madhushravani puja (Mithila) | 2–3 h | Small | ₹3,100 | ₹2,100 | ₹1,800 |
| 18 | Brahman Bhoj — per Brahman (5 / 7 / 11 / 21) | Half day | Large | ₹1,100 each | ₹751 each | ₹501 each |

Brahman Bhoj: Vidhilok's margin is ₹1,000 per booking, inside the per-Brahman price; food is arranged by the family unless agreed otherwise.

---

## 14. Release 2 backlog and out of scope

**Release 2:**

- Meanings and translations of verses (by our own pandits).
- Tradition-wise vidhi (step-by-step puja guides).
- **Sahayak:** answers only from our verse cards with citations; "Ask a Panditji" fallback; free gpt-oss models (Workers AI, Groq fallback).
- **Mithila Swar:** chanting and songs by real pandits and Mithila women (Premium).
- **Premium** (~₹99–199/month) via Google Play Billing; **Premium Pitru Seva** (yearly, 5 Brahmans once a year).
- Payment gateway, if UPI volume becomes hard to confirm by hand.
- Analytics on profession and consultation data.

**Out of scope:** astrology, horoscopes, gemstones, doshas and remedies · online chadhava and donations · online shop (kits only as add-on) · prasad delivery · daily quote · SOS button · concessions · iOS · users outside India (R1) · video calls · Chhath-specific services · referral rewards.

---

## 15. Decisions made

| ID | Question | Decision (22 Dec 2026) |
|---|---|---|
| D-01 | Reference Mithila panchang | Vishwavidyalaya Panchang |
| D-02 | Consultation length | No limit |
| D-03 | Free consultations per family | 1 per month |
| D-04 | Fee to Panditji per consultation | None; consultations raise the Panditji's preference for bookings (analytics) |
| D-05 | Large puja | Usually takes more than 3 hours |
| D-06 | Who picks the Panditji | Family sends a request; admin assigns |
| D-07 | Group puja prasad delivery | No |
| D-08 | Kit without a booking | No; kit is an add-on to a booking only |
| D-09 | Who buys/delivers the kit | Panditji and admin decide internally |
| D-10 | When the balance is paid | On the puja day, before the puja starts, on Vidhilok's QR/link shown by the Panditji |
| D-11 | Payment method | UPI to Vidhilok first; payment gateway only if the business grows |
| D-12 | Panditji payout | Within 1–3 days of puja completion |
| D-13 | Profession | Collected as data only; no effect on payments |
| D-14 | Concession | None |
| D-15 | Panditji ID | Aadhaar at signup + knowledge check call with the lead Panditji |
| D-16 | Booking cities in V1 | All cities of Bihar and Delhi NCR (Delhi, Noida, Gurugram, Ghaziabad, Faridabad) |
| D-17 | Prices | Placeholder list in section 13, edited later |
| D-18 | Vidhilok margin | ₹500 per Small puja; up to ₹1,000 per Large puja |
| D-19 | Maithili text review | Admin |
| — | Age | No age limit; parent consent for under-18s (law) |
| — | Brahman Bhoj | Visible in testing, hidden at launch |
| — | Panditji photo | Mandatory |
| — | SOS button | Removed |
| — | Daily quote | Removed from app and notifications |

---

## 16. Questions answered for v1.0

| # | Question | Answer (22 Dec 2026) |
|---|---|---|
| Q1 | Motto in place of "Pehle Puja, Phir Dakshina" | **Sahi Daam, Bharosemand Panditji** |
| Q2 | Keep Vishwasniya Parivar? | Yes (R-TRUST-1) |
| Q3 | Under-18 flow (parent consent, adults book) | Yes (R-AGE-1) |
| Q4 | Family doesn't pay when the Panditji arrives | Panditji alerts admin; if unpaid 30 min later, he may leave and keeps the token (R-PAY-8) |
| Q5 | Delhi or Delhi NCR? | Delhi NCR |
| Q6 | Lead Panditji for knowledge checks | Admin decides for each check and connects them |

No open questions remain. New questions found during the build are added here as Q7 onwards.

---
## Change log

| Version | Date | Change |
|---|---|---|
| 0.1 | 21 Dec 2026 | First draft from brainstorm, brief v4 and build decisions |
| 0.2 | 22 Dec 2026 | Akhil's answers: no age limit (parent consent), price list added, Aadhaar + photo + lead-Panditji check for Panditji, Brahman Bhoj visible in testing, payouts 1–3 days, profession as data only (no segments or concessions), SOS removed, daily quote removed, admin assigns Panditji, balance paid before the puja via Vidhilok QR, UPI only, margins ₹500/₹1,000, all Bihar + Delhi, no consultation fee or time limit |
| 1.0.1 | 22 Dec 2026 | Look and feel (6.4) now follows the Design System: Pancha Tattva colours and the Aripan opening replace the sindoor colours and the lota scene. No change to features or rules. |
| 1.0 | 22 Dec 2026 | Open questions answered: motto 'Sahi Daam, Bharosemand Panditji', Vishwasniya Parivar kept, under-18 flow, unpaid-balance rule (30 min, token kept), Delhi NCR, lead Panditji chosen by admin. Approved as the build baseline. |
