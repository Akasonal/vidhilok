# Vidhilok (विधिलोक) — Product Requirements Document

| | |
|---|---|
| Version | **0.1 (draft for review)** |
| Date | 21 Dec 2026 |
| Owner | Akhil Anand |
| Status | Draft. Becomes **v1.0** when every `DECIDE` item in section 15 is answered. |
| Related | [Technical plan](TECHNICAL_PLAN.md) · Concept brief v4 (Claude artifact) |

**Tagline**
- Maithili: **विधि सँ, श्रद्धा सँ**
- Hindi: **विधि से, श्रद्धा से**
- English: **Rooted in ritual, guided by faith**

**How to read this document:** each feature has an ID (F1, F2 …), user stories, the rules it must follow, and acceptance criteria ("done when …"). Items marked **`DECIDE D-xx`** need your answer; the text shows the default we will build if you agree.

---

## 1. Why Vidhilok exists

Maithil and Bihari families, in Mithila and across India, want to do their pujas and sanskars **the way their own family tradition does them**. Today:

1. **Correct vidhi is hard to find.** Generic apps show North-Indian or South-Indian practice, not Mithila's. Elders who knew the details are often far away.
2. **Finding a trusted Panditji is hard,** especially for families living in Delhi, Pune or Bengaluru. Word of mouth doesn't travel across cities.
3. **Prices are unclear and payment feels risky.** Families don't know what is fair, and paying a large advance to a stranger feels unsafe.
4. **Panditji lack reach, dignity and fair pay.** Good pandits depend on a few local families; platforms that exist take large cuts and treat them as vendors.
5. **Existing apps sell fear** (doshas, "remedies", astrology upsells) and expensive online chadhava.

**Vidhilok's promise:** *Families get correct tradition and content for free. Panditji get dignity, fair pay and reach. Vidhilok earns only when it connects the two with trust.*

---

## 2. Goals for version 1

| # | Goal | How we know (section 12) |
|---|---|---|
| G1 | Families use Vidhilok for daily devotion (panchang, texts, festivals) | Weekly active users; D7 retention ≥ 20% |
| G2 | Families get free, trusted guidance from a Panditji | Consultations completed; rating ≥ 4.5 |
| G3 | Families book a Panditji at home with confidence | Bookings completed; unpaid rate < 3% |
| G4 | Panditji earn fairly and on time | Payouts on time 100%; Panditji active per month |
| G5 | The app works well on low-end phones and weak networks | Download ≤ 15 MB; crash-free users ≥ 99.5% |
| G6 | Fully compliant with Google Play and Indian law from day one | Section 11 checklist passes before each release |

**Not goals in version 1** (see section 14): astrology, online chadhava/donations, iOS, users outside India, video calls, AI answers, Premium.

---

## 3. Who uses Vidhilok

| Persona | Who | Needs | Typical phone |
|---|---|---|---|
| **P1 Pravasi family** (primary) | Maithil/Bihari family living in Delhi NCR or another city | Mithila panchang, a trusted Panditji nearby, clear price, festival reminders | Mid-range Android, good network |
| **P2 Mithila family** | Family in Darbhanga, Madhubani, Sitamarhi, Samastipur… | Panchang and vidhi in Maithili, quick consultation, booking in town | Low-end Android, patchy network |
| **P3 Elder** | Parent or grandparent of P1/P2 | Large text, Maithili, simple navigation, reading texts | Low-end Android, shared phone |
| **P4 Panditji** | Pandit in Mithila or a city with Maithil families | More families, guaranteed pay, simple schedule, respect | Low-end/mid Android |
| **P5 Admin** | Akhil and, later, a small ops team | Verify Panditji, watch bookings and money, switch services, answer complaints | Laptop and phone |

**Roles in the app:** Devotee (P1–P3), Panditji (P4), Admin (P5, web panel only).
**One role per account** (rule R-ROLE-1). A Devotee cannot also be a Panditji on the same account.

---

## 4. Releases

| Release | Audience | What ships |
|---|---|---|
| **R1-α (APK test)** | 15–25 family and friends + your 5–10 Panditji | All R1 features; payments are recorded but money is paid outside the app (admin marks "paid") |
| **R1 (Play Store launch)** | Public, all of India | R1-α + in-app payment + fixes from testing; after the 14-day closed test |
| **R2** | Public | Premium, meanings/translations, tradition-wise vidhi, Sahayak (AI from texts), Mithila Swar audio, more books |
| **Later** | — | Users outside India, video calls, WhatsApp login, prasad, Chhath features, more cities' Brahman Bhoj |

Every service has an **admin switch per city** (on / off / "coming soon").

---

## 5. Product principles

1. **Maithili first.** Every screen, notification and message exists in Maithili, Hindi and English. Maithili is the default when the phone or the user's region suggests Mithila.
2. **Tradition, not fear.** No doshas, no "guaranteed results", no astrology, no pressure selling.
3. **Free by default.** Content, panchang, consultation and the app are free. Families pay only for real-world services (Panditji at home, group puja, kits).
4. **Trust both ways.** Small token, pay after the puja, verified Panditji, Panditji's pay guaranteed.
5. **Light and offline.** ≤ 15 MB download (target 10 MB), works on 2 GB RAM phones, key content works with no internet.
6. **Dignity for Panditji.** Called "Panditji" everywhere; never see a family's segment; paid on time.
7. **Private by design.** Collect only what is needed; phone numbers never shown to the other side.

---

## 6. Global requirements (apply to every screen)

### 6.1 Languages
- R-LANG-1: Three languages: Maithili (`mai`), Hindi (`hi`), English (`en`). Changeable anytime in Settings, applies instantly without restarting.
- R-LANG-2: Content (festival names, texts, services) has its own text per language; if a translation is missing, show Hindi, then English.
- R-LANG-3: Numbers and dates: Indian format (₹1,001; 21 दिसम्बर 2026). Dates also show the Hindu date (tithi, month, paksha).
- R-LANG-4: Maithili and Hindi in Devanagari. (Tirhuta script: later.)

### 6.2 Accessibility
- R-A11Y-1: Text scales with the phone's font size up to 200% without breaking layouts.
- R-A11Y-2: Every button has a spoken label for screen readers; touch targets ≥ 48 dp.
- R-A11Y-3: Colour contrast meets WCAG AA.

### 6.3 Offline and weak networks
- R-OFF-1: Panchang (next 12 months), festivals, downloaded texts, profile and upcoming bookings work offline.
- R-OFF-2: Actions taken offline (feedback, profile edits) are queued and sent when online; bookings and payments need a connection and say so clearly.

### 6.4 Look and feel
- Colours: sindoor red, turmeric yellow, cream; Mithila (Madhubani) line-art accents.
- **Opening screen:** at dawn, a Mithila temple in outline, a devotee offering arghya from a copper lota towards the rising sun, the water stream gently moving; "विधिलोक / Vidhilok" and the tagline in the chosen language. ≤ 1.5 s; vector animation; skipped on later opens if the app is already warm.

---

## 7. Features — Devotee

### F1. Onboarding, login and role
**Stories**
- As a new user, I choose my language first, so everything after is in my language.
- I choose **Join as Devotee** or **Join as Panditji**.
- I sign in with Google in one tap.

**Flow:** Opening screen → Language → Role → Consent notice → Google sign-in → Profile basics → Home.

**Profile basics (Devotee):** name (from Google, editable), city (from approximate location or chosen from a list), family tradition/gotra *(optional)*, profession *(see F12)*, phone number (needed before the first booking; verified with the Google account's phone or entered and kept private), confirmation "I am 18 or older".

**Rules**
- R-ROLE-1: One role per account. To change, the user raises a request in Settings; an admin deactivates the current role; the user completes onboarding for the other role. Past bookings and payments stay on record.
- R-ROLE-2: Panditji accounts start as **Pending** until an admin verifies them (F16).
- R-AGE-1: Under-18s cannot create an account.
- R-CONSENT-1: The consent notice lists each purpose separately (account, bookings and payments, profession segment, reminders, analytics). Required purposes and optional ones are clearly marked; optional ones are off until the user turns them on.

**Done when:** a new user reaches Home in ≤ 60 seconds; language and role choices survive reinstall after sign-in; the consent record (what, when, version) is stored.

### F2. Home (Devotee)
**Shows, top to bottom:**
1. Today: date + tithi, sunrise/sunset, any festival or vrat today/tomorrow.
2. Daily quote (F4) with "Share as card".
3. Quick actions: **Free consultation**, **Book Panditji**, **Group Puja**, **Library**.
4. My upcoming bookings/consultations (if any), with status.
5. Upcoming festivals (next 3), each with "Remind me".
6. Services that are switched off for the user's city show as "Coming soon to your city" (no dead ends).

**Done when:** Home loads from cache in < 1 s on a 2 GB RAM phone; works offline except bookings.

### F3. Panchang and festivals
- Daily panchang: tithi, paksha, nakshatra, yoga, karana, sunrise, sunset, moonrise, Rahu kaal, shubh muhurat windows (where defined), Hindu month and samvat.
- **Mithila calendar:** festivals and vrats as observed in Mithila (e.g. Jur Sital, Madhushravani, Kojagara, Chaurchan, Sama-Chakeva, Vivah Panchami…), editable by admin as data.
- Calculated on the phone for the user's city; works offline.
- Festival page: what it is (short), date and timings, related puja, "Book Panditji for this", "Remind me".
- Reminders: user picks "day before" and/or "morning of".

**Rules**
- R-PAN-1: Panchang values must match the reference Mithila panchang chosen in `DECIDE D-01` for every day of a full year in our test set before R1.
- R-PAN-2: No predictions, horoscopes or "good/bad for you" claims.

### F4. Daily quote and Shubhkamna card
- One quote a day (shloka/doha/chaupai with short meaning) from our own library; same for all users per language.
- **Shubhkamna card:** user picks a festival/occasion template, adds names ("from the Jha family"), shares to WhatsApp/others as an image. Vidhilok logo small in a corner.
- Templates are managed by admin; artwork is ours or licensed.

### F5. Library (texts)
**R1 books:** Hanuman Chalisa, Durga Saptashati, Bhagavad Gita — **original text only** (meanings in R2). More books added over time by admin.
- Browse: book → chapter → verse; search by words in Devanagari or Roman letters ("hanuman chalisa", "jai hanuman").
- Reader: adjustable font size, day/night/sepia themes, bookmark, "continue where I left off", download book for offline.
- Every verse has a permanent ID (needed for R2 Sahayak).

**Rules**
- R-LIB-1: Only texts free of copyright; our own typed and checked copy. No modern translations, notes or layouts copied from any publisher.
- R-LIB-2: Each book records its source and who checked it.

### F6. Free consultation with a Panditji
**Stories**
- As a family, I can talk to a Panditji for free to ask which puja to do, when, and how.
- After the call I get a short summary and the suggested puja, and can book it.

**Flow:** Choose topic (puja guidance / sanskar / festival / other) → short note (text, optional voice note) → choose language → pick a slot (next 7 days) → confirmation → reminder 1 hour and 10 min before → in-app **audio call** at slot time → after call: Panditji's summary → rate.

**Rules**
- R-CON-1: Length: **15 minutes** per consultation `DECIDE D-02`.
- R-CON-2: Limit: **1 free consultation per family per month** `DECIDE D-03`. More are possible later in Premium.
- R-CON-3: Calls are **in-app only**; neither side sees the other's phone number. Calls are **not recorded** in R1.
- R-CON-4: After the call, the Panditji fills a short summary within 2 hours: suggested puja (from the service list), suggested date window, notes, optional 60-sec voice note. The family can turn this into a booking in one tap.
- R-CON-5: Follow-up: up to **2 reminders** about the suggested puja (e.g. 7 days and 2 days before the suggested date). The family can stop them with one tap.
- R-CON-6: No-show: if the family misses 2 consultations, they wait 30 days for the next. If the Panditji misses one, the family gets priority rebooking and admin is alerted.
- R-CON-7: Vidhilok pays the Panditji a fixed fee per completed consultation `DECIDE D-04`.

**Done when:** a call connects within 10 s on 4G and stays usable on a weak 3G/4G link; the family receives the summary; a booking can be made from it.

### F7. Panditji at Home (Sampoorna puja)
**Stories**
- As a family, I pick the puja, date and place, see the full price before booking, pay a small token, and pay the rest after the puja.
- I see who is coming: name, photo, tradition, languages, rating, "Verified".

**Flow:** Choose puja → choose date/time → address → number of Panditji (if the puja allows more than one) → add samagri kit? → see **price breakdown** → choose Panditji (shortlist of up to 3 available) or "Vidhilok picks the best match" → pay token → confirmed → reminders → puja day: Panditji marks arrived → Panditji taps **Puja complete** → family pays balance → rate.

**Price display (R-PRICE-1):** one published price per puja per city, shown in full before payment: Dakshina + travel (if any) + kit (if chosen) = total; token due now; balance due after the puja. No hidden charges.

**Puja size (R-SIZE-1):** each service is tagged **Small** or **Large**.
- Large: sanskars (mundan, upanayan, vivah…), multi-Panditji pujas, Brahman Bhoj, pujas longer than 4 hours. Everything else: Small. List confirmed in `DECIDE D-05`.

**Matching (R-MATCH-1):** a Panditji is offered if they (a) are Verified and active, (b) perform this puja, (c) serve this area, (d) are free at that time, (e) speak the family's language. Ranked by tradition match, rating, distance and fair rotation (new Panditji get turns too) `DECIDE D-06`.

**Cancellation and changes:** see F11.

**Done when:** a family can complete a booking in ≤ 8 taps after choosing the puja; the Panditji is notified instantly; both get reminders 1 day and 2 hours before.

### F8. Group Puja (and live)
**Stories**
- As a family, I enrol my name(s) for a group puja at a temple on a festival, pay a small fee, and watch it live.

**Rules**
- R-GP-1: Prices: one person **₹151–251**, couple **₹251–351**, family **₹501** (exact per event set by admin).
- R-GP-2: Each event shows temple/location, Panditji, date, time, what is included (sankalp with names, prasad? `DECIDE D-07`).
- R-GP-3: Enrolled names and gotra are read in the sankalp; the family gets a confirmation and a reminder.
- R-GP-4: Live stream through a YouTube unlisted link opened inside the app. If the stream fails, admin posts a backup link; everyone enrolled gets a notification. A recording is available for 7 days.
- R-GP-5: If the event is cancelled, full refund automatically.

### F9. Samagri kit
- Each puja can have a kit (list of items shown with quantities). Families may add it to a booking or buy it alone `DECIDE D-08`.
- R-KIT-1: Kits are paid **100% in advance**.
- R-KIT-2: Delivery: **Panditji brings the kit** to the puja (R1). Panditji is reimbursed the kit cost in the payout `DECIDE D-09`.
- R-KIT-3: If the kit is cancelled before the Panditji buys it (24 h before puja), full refund.

### F10. Brahman Bhoj (built, switched **off** at launch)
- Choose 5, 7, 11 or 21 Brahmans, with one **Mukhya Brahman**; date, place, menu note.
- Always a **Large** booking (₹1,001 token).
- Admin turns it on per city when enough Panditji are available.

### F11. Payments, token and "Pehle Puja, Phir Dakshina"
**Token (R-PAY-1):** Small puja **₹251**; Large puja **₹1,001**. The token is part of the total, not extra.

**Balance (R-PAY-2):** after the Panditji taps **Puja complete**, the family gets a payment request (in-app and notification). Due within **24 hours** `DECIDE D-10`.

**Cancellation by family (R-PAY-3):**
- Small puja: free cancellation **until the day before the puja** (until 23:59 the previous day). After that, the token goes to the Panditji.
- Large puja: free cancellation **until 3 days before**. After that, the token goes to the Panditji.

**Reschedule (R-PAY-4):** one free reschedule per booking, subject to the Panditji's availability (or a new match).

**Cancellation by Panditji (R-PAY-5):** family gets a new Panditji match first; if none, full refund. Panditji's reliability score drops; repeated cancellations lead to suspension.

**Refunds (R-PAY-6):** processed in **5–7 working days** to the original method. Admin can approve emergency refunds (death in family, medical) at any time.

**Unpaid balance (R-PAY-7):** reminders at 24 h and 72 h; after 7 days, the family cannot make new bookings until paid. **Vidhilok pays the Panditji in full regardless** (Panditji's pay is guaranteed).

**Watch rule (R-PAY-8):** the admin dashboard shows the unpaid rate (unpaid after 7 days ÷ completed bookings, last 30 days).
- < 3%: keep the model.
- 3–8%: restrict pay-after for new families (token for all, Vishwasniya status slower).
- > 8%: switch to full advance payment for new bookings (admin switch).

**Payment methods:**
- R1-α: paid outside the app (UPI); admin marks **Received** with a reference.
- R1: in-app UPI (method chosen in `DECIDE D-11` after a CA consultation).

**Panditji payouts (R-PAY-9):** weekly, every Monday, for all pujas completed by Sunday `DECIDE D-12`; payout statement in the Panditji app.

### F12. Profession segments and trust levels
Purpose: make Vidhilok affordable and fair, and reduce token friction for families who are reliable.

| Segment | Who (examples — final list `DECIDE D-13`) | Token rule | Price |
|---|---|---|---|
| **A** | Verified salaried professionals (government, defence, teachers, etc.) | **No token** after profession is verified; token comes back after **one** unpaid default | Published price |
| **B** | Everyone else (default) | Token as R-PAY-1 | Published price |
| **C** | Students, farmers, daily-wage workers, senior citizens living alone, etc. | Token as R-PAY-1 | Published price **minus a visible Seva concession paid by Vidhilok** `DECIDE D-14` |

**Trust level — Vishwasniya Parivar:** after **2 bookings paid on time**, any family (A, B or C) can book with **no token** (pay after). Lost after one unpaid default.

**Rules**
- R-SEG-1: One published price for everyone. Segment C sees the concession as a separate line ("Vidhilok Seva concession −₹X").
- R-SEG-2: The Panditji is paid the **same amount** whatever the family's segment, and **never sees** the segment.
- R-SEG-3: Profession is asked with its purpose explained; giving it is optional (no answer = segment B). Proof for A or C is checked by admin; documents are deleted after checking, only "verified on date by admin" is kept.
- R-SEG-4: Legal review before R1 (consumer and e-commerce rules on differential treatment).

### F13. Aapki Raay (feedback and ratings)
- After each consultation/booking: 1–5 stars for the Panditji and for Vidhilok, optional tags (on time, explained well, followed tradition…) and comment.
- App-wide feedback form in Settings (text, optional screenshot).
- R-FB-1: Ratings show on the Panditji profile only after 3 ratings (average, count).
- R-FB-2: Comments are moderated before showing publicly; users can report a comment; Panditji can respond once.
- R-FB-3: No paid, incentivised or fake reviews.

### F14. Profile, settings and privacy
- Profile: name, photo, city, address book (home, parents' home…), family members (names, gotra — for sankalp), profession.
- Settings: language, notifications (per type), text size, theme, downloaded books, privacy.
- **Privacy centre:** see my data, download my data, correct it, withdraw optional consents, **delete my account** (with clear explanation of what is kept for law: payment records).
- Help: FAQs, contact support, **Grievance Officer** name and contact, terms, privacy policy, refund policy.

### F15. Safety
- R-SAFE-1: Only **Verified** Panditji can be booked; a badge shows on their profile.
- R-SAFE-2: During an active home booking, the family sees **Share booking details** (with a family member via WhatsApp/SMS) and an **SOS** button (calls 112 and alerts admin).
- R-SAFE-3: Either side can **report** the other; reports go to admin within minutes; serious reports suspend the account pending review.
- R-SAFE-4: Panditji see the exact address only after the booking is confirmed, and only until 24 h after the puja.

---

## 8. Features — Panditji

### F16. Panditji mode
**Onboarding**
1. Language → **Join as Panditji** → consent → Google sign-in.
2. Profile: full name, photo, date of birth (18+), languages, traditions (Maithil Brahmin, etc.), pujas performed (from service list), years of experience, home city and **areas served** (radius or localities), short introduction (text or 60-sec voice).
3. Verification: ID via DigiLocker or masked Aadhaar `DECIDE D-15`, one reference (known family or temple), and a short **video/audio call with admin**.
4. Bank/UPI details for payouts.
5. Status: **Pending → Verified** (or **Rejected** with reason). Target: decision within **24–48 hours**.

**Daily use**
- Home: today's and upcoming bookings/consultations, earnings this week, alerts.
- **Availability:** weekly schedule + block dates (festivals, travel).
- Requests: accept or decline new bookings within **2 hours** (otherwise offered to the next Panditji). Consultations are assigned from availability.
- Booking day: navigation to address, **Arrived**, **Puja complete**, add notes.
- Consultation: join call, write summary (R-CON-4).
- Earnings: per booking, kit reimbursements, weekly payout statements.
- Profile: ratings and comments (with one reply), reliability score.

**Rules**
- R-PAN-ID-1: A Panditji never sees a family's segment, phone number or payment status beyond "paid / pending" for their own booking.
- R-PAN-ID-2: Panditji pay is guaranteed for completed pujas, independent of the family paying.
- R-PAN-ID-3: Reliability score = on-time rate, cancellations, completion, rating. Low score → admin review.
- R-PAN-ID-4: Panditji may not ask families for extra money beyond the published price; reported cases lead to suspension. Families may give voluntary gifts outside the app; this is not handled by Vidhilok.

---

## 9. Admin panel

### F17. Admin (web, works on phone, installable)
Login: Google (allow-listed admin emails) + second factor.

| Area | What admin can do |
|---|---|
| Dashboard | Today's bookings, consultations, payments due, unpaid rate (R-PAY-8), new users, Panditji pending, free-tier usage |
| Panditji | Verification queue (view docs, call, approve/reject), suspend, edit areas/services, reliability |
| Families | Search, view bookings, verify profession segment, set/clear Vishwasniya, deactivate role (R-ROLE-1), block |
| Bookings | All statuses, reassign Panditji, approve emergency refunds, mark payments received (R1-α) |
| Payments & payouts | Ledger, weekly payout list, mark paid, export CSV |
| Services & prices | Pujas, size tag, price per city, token amounts, kits |
| Switches | Each service on / off / coming soon, per city; full-advance switch (R-PAY-8) |
| Content | Books, verses, festivals (Mithila calendar), daily quotes, Shubhkamna templates, FAQs — in 3 languages |
| Group Puja | Create events, temple, price, live link and backup link, enrolled names list (printable for sankalp) |
| Moderation | Comments, reports, SOS events |
| Compliance | Grievances (24 h acknowledge / 15 days resolve), data requests, deletion requests, consent versions |
| Audit | Every admin action logged (who, what, when) |

**Alerts to the admin's phone (Telegram bot):** new Panditji signup, new booking, booking not accepted in 2 h, unpaid after 24 h, SOS, new complaint, free-tier usage ≥ 70%, backup failed.

---

## 10. Notifications catalogue

| Event | To | Channel | Can turn off? |
|---|---|---|---|
| Booking confirmed / changed / cancelled | Family, Panditji | Push + in-app | No (transactional) |
| Reminder: 1 day and 2 h before puja | Family, Panditji | Push | No |
| Consultation reminder: 1 h and 10 min before | Family, Panditji | Push | No |
| New booking request | Panditji | Push (high priority) | No |
| Puja complete → pay balance | Family | Push + in-app | No |
| Unpaid reminder 24 h / 72 h | Family | Push | No |
| Consultation follow-up (max 2) | Family | Push | **Yes** |
| Festival reminders | Family | Push | **Yes** |
| Daily quote | Family | Push (morning) | **Yes**, off by default |
| Group puja live now / backup link | Enrolled families | Push | No |
| Verification result | Panditji | Push | No |
| Weekly payout sent | Panditji | Push | No |

R-NOTIF-1: No marketing push without opt-in; no more than **1 non-transactional push per day**.

---

## 11. Non-functional requirements

| Area | Requirement |
|---|---|
| App size | Download ≤ 15 MB (target 10 MB) |
| Devices | Android 8.0+, 2 GB RAM, screens from 5" |
| Speed | Cold start ≤ 2.5 s on a 2 GB phone; screens from cache < 1 s |
| Reliability | Crash-free users ≥ 99.5%; API uptime ≥ 99.5% |
| Calls | Connect ≤ 10 s; usable at 32 kbps |
| Battery/data | No background location; images ≤ 100 KB; text downloads compressed |
| Security | See technical plan §10: Play Integrity, encryption of phone/address, admin 2FA, audit log |
| Privacy | DPDP Act & Rules 2025; data minimisation; deletion within 30 days of request (legal records kept as required) |
| Cost | Runs entirely on free tiers with **no credit card** for 20,000 users |
| Backups | Nightly encrypted backup; tested restore before R1 |
| Compliance | Google Play policies; IT Rules 2021 (grievance officer); Consumer Protection (E-Commerce) Rules 2020; tax review by CA before money flows in-app |

---

## 12. Success metrics (first 90 days after R1)

| Metric | Target |
|---|---|
| Install → sign-up | ≥ 60% |
| Sign-up → profile complete | ≥ 80% |
| Uninstall within 24 h | < 20% |
| D7 / D30 retention | ≥ 20% / ≥ 10% |
| Consultations completed / month | tracked; rating ≥ 4.5 |
| Consultation → booking conversion | ≥ 15% |
| Bookings completed / month | 20 → 100 → 300 (months 1, 2, 3) |
| Unpaid rate (R-PAY-8) | < 3% |
| Panditji payouts on time | 100% |
| Verified Panditji | 10 → 50 → 150 |
| Crash-free users | ≥ 99.5% |

**Analytics events** (no personal data in events): `onboarding_step`, `language_selected`, `role_selected`, `signup_complete`, `panchang_view`, `book_open`, `verse_read`, `card_shared`, `consult_booked`, `consult_completed`, `booking_started`, `booking_confirmed`, `booking_completed`, `balance_paid`, `booking_cancelled`, `group_puja_enrolled`, `feedback_given`, `uninstall_survey` (if possible).

---

## 13. Release 2 backlog (designed for now, built later)

- Meanings and translations of verses (by our own pandits).
- Tradition-wise vidhi (step-by-step puja guides).
- **Sahayak:** ask questions about texts and vidhi; answers only from our verse cards, with citations; "Ask a Panditji" fallback; free gpt-oss models (Workers AI primary, Groq fallback).
- **Mithila Swar:** chanting and songs by real pandits and Mithila women (Premium).
- **Premium** (~₹99–199/month) via Google Play Billing; **Premium Pitru Seva** (yearly, 5 Brahmans once a year).
- Recite-along, more books, consultation voice summaries (with consent).

## 14. Out of scope

Astrology, horoscopes, gemstones, doshas and remedies · online chadhava and donations · iOS · users outside India (R1) · video calls · prasad delivery · Chhath-specific services · referral rewards.

---

## 15. Decisions needed from you

Each has a **default** we will build if you reply "ok".

| ID | Question | Default |
|---|---|---|
| D-01 | Which printed Mithila panchang is our reference? | Vishwavidyalaya Panchang (Kameshwar Singh Darbhanga Sanskrit University) |
| D-02 | Consultation length | 15 minutes |
| D-03 | Free consultations per family | 1 per month |
| D-04 | Fee you pay a Panditji per consultation | ₹100 |
| D-05 | Which pujas are "Large" | Sanskars, multi-Panditji, Brahman Bhoj, > 4 hours |
| D-06 | Who picks the Panditji | Family picks from up to 3, or "Vidhilok picks" |
| D-07 | Does group puja include prasad delivery? | No (R1) |
| D-08 | Can a kit be bought without a booking? | No (R1) — kit only with a booking |
| D-09 | Who buys/delivers the kit | Panditji brings it; reimbursed in payout |
| D-10 | Balance due within | 24 hours after "Puja complete" |
| D-11 | In-app payment method at Play launch | Decide after CA meeting (UPI intent vs gateway) |
| D-12 | Panditji payout schedule | Weekly, Monday |
| D-13 | Profession list for segments A and C | As in F12 examples |
| D-14 | Seva concession for segment C | 15% of Dakshina, max ₹500 per booking; monthly budget cap set by admin |
| D-15 | Panditji ID check | DigiLocker (free, no Aadhaar number stored) |
| D-16 | Launch cities for bookings (R1) | Delhi NCR, Darbhanga, Madhubani, Patna; content everywhere |
| D-17 | Price list per puja per city | You provide for the first 15 pujas |
| D-18 | Commission model | Vidhilok margin ₹400–650 per home booking, included in the published price |
| D-19 | Who checks Maithili text in the app | You + one native reviewer |

---

## Change log

| Version | Date | Change |
|---|---|---|
| 0.1 | 21 Dec 2026 | First draft from brainstorm, brief v4 and build decisions |
