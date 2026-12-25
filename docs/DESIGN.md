# Vidhilok (विधिलोक) — Design System

| | |
|---|---|
| Version | **3.1** |
| Date | 25 Dec 2026 |
| Owner | Akhil Anand |
| Status | The foundation (sections 1–6) was approved on 22 Dec 2026. The final screen designs in section 0 were approved on 25 Dec 2026. |
| Related | [PRD](PRD.md) · [Engineering Requirements](ENGINEERING.md) · [Database Design](DATABASE.md) · [API Design](API.md) |

**How to read this document:** section 1 is the idea behind the design. Sections 2–6 are the building blocks (colour, letters, shapes, icons, motion). Sections 7–9 show how screens are put together. Sections 10–11 are the rules that keep the app honest, accessible and in the right language. The visual reference for each screen is the file named in section 0 (open it in Chrome).

---

## 0. The final designs

This table says which design is in force. The file is the visual reference; this document says how it is built and why.

| Screen | Final design | Section | Approved |
|---|---|---|---|
| Home, puja page | `design/home-premium-v8.html` | 7.1, 7.3 | 25 Dec 2026 |
| Bookings, all pujas, same-day puja | `design/bookings-v5.html` with `design/same-day.js` | 7.6 | 25 Dec 2026 |
| Panchang | `design/panchang-v23.html` | 7.8 | 25 Dec 2026 |
| Books: the books page and reader | `design/granth-v4.html` | 7.7 | 25 Dec 2026 |
| First screen, the Panditji's app | `design/panditji-v5.html` | 7.4 | In the app since 0.13 |
| Pop-up for name, mobile and city | `design/onboarding-v1.html` | 7.4 | In the app since 0.14 |
| Audio tab | This document | 7.10 | 25 Dec 2026 |
| Playing audio in the reader (demo, not in the app yet) | `design/reader-audio-demo.html` | 7.9 | Not yet |

Shared by several designs: `design/puja-shared.js` (the nine pujas) and the pictures in `design/coming-soon`, `design/granth-assets` and `design/panchang-assets`.

**Only the current designs are kept in `design/`.** When a new version of a screen becomes final, the old one is deleted in the same commit. Older versions can still be found in the git history.

**Rule: a design change is finished only when this document is changed with it.** In the same commit as the app change: update the table above, the screen's section and the change log. Where this document and an older design file differ, this document is right.

---

## 1. The idea: Aripan + Pancha Tattva

**Every puja in Mithila begins with aripan** — the rice-paste drawing made on the floor before the deity is invited. Vidhilok begins the same way: the app opens with an aripan drawing itself.

**The five elements (Pancha Tattva)** — Prithvi, Jal, Agni, Vayu, Akash — give Vidhilok its colours and its icons. Each has its traditional *tattva yantra* sign. Each service in the app belongs to one element, so people learn the colours without being told.

**Premium means restraint.** Few colours on a screen, warm ivory paper, gold only for sacred moments, classical letters, generous space. No flashing, no pressure.

| Principle | In practice |
|---|---|
| **Rooted, not decorated** | Every motif has a meaning from the tradition (aripan, yantra signs, diya). No generic "Indian" clip-art. |
| **Help before selling** | Home opens with free guidance and "how to observe", not with offers. |
| **Calm and honest** | Full price before any payment. No countdowns, no "only 2 left", no pop-up offers. |
| **Elders first** | Large text, big touch areas, words with every icon. |
| **One language at a time** | Every word follows the chosen language (section 11). |
| **Light** | Signs and scenes are drawn in code. Pictures of deities and book covers are compressed WebP, about 1.8 MB in all. |

---

## 2. Colour

### 2.1 The five elements

| Element | Sign | Deep colour | Soft tint | Used for |
|---|---|---|---|---|
| **Prithvi** · Earth | ■ square (stability) | Sandalwood clay `#7E5734` | `#EFE3D2` | Brahman Bhoj, samagri kit |
| **Jal** · Water | ☽ crescent (flow) | Ganga teal `#23616A` | `#DDEBEA` | Group Puja, festivals |
| **Agni** · Fire | ▲ triangle (rising flame) | Kumkum ember `#9E3B24` | `#F5E2D8` | Panditji at Home; **main buttons** |
| **Vayu** · Air | ✡ six-pointed star (movement) | Incense smoke `#5E7C78` | `#E5EDEA` | Free consultation (breath, voice) |
| **Akash** · Space | ◉ circle with bindu (all-holding) | Twilight indigo `#232B47` | `#E6E8F0` | Books, mantras, Panchang (sound, *shabda*, is Akash's quality) |

Rules:

- **Deep colour** for icons, headings of that service, and the header band of its pages.
- **Soft tint** for card backgrounds of that service.
- **One element per screen.** A service page uses only its own element (plus neutrals).
- **Agni** is also the colour of the one main action on any screen.

### 2.2 Neutrals and gold

| Name | Light mode | Night mode ("Sandhya") | Use |
|---|---|---|---|
| Ivory (background) | `#F8F3EA` | `#141829` | Screen background |
| Paper (cards) | `#FFFCF6` | `#1D2238` | Cards, sheets |
| Ink (text) | `#231C18` | `#F1E8D8` | Main text |
| Muted (text) | `#6B5E55` | `#A9A3B8` | Secondary text |
| Line | `#E6DAC6` | `#2C3250` | Borders, dividers |
| Geru (earth floor) | `#4A2219` | same | Opening screen, app icon |
| Rice (aripan lines) | `#F3EAD8` | same | Aripan drawing |
| **Gold** | `#B48A36` / light `#D9BF7E` | `#D9BF7E` | **Only sacred moments**: diya, verified badge, puja complete, aripan dots on headers |

Night mode follows the phone's dark setting. Element colours keep their identity but are lifted for contrast on indigo.

### 2.3 Contrast
All text meets WCAG AA (4.5:1 for body text). White text is used only on deep element colours, never on tints.

---

## 3. Letters (typography)

| Role | Font | Why |
|---|---|---|
| Headings, puja names, logo | **Tiro Devanagari Hindi** (with its matching Latin letters) | Made for Hindi and Sanskrit book printing — classical, like a printed book, and very readable |
| Body, buttons, labels | **Mukta** (Regular, Medium, SemiBold) | Designed for Devanagari and Latin together; clear on cheap screens |

Both fonts are under the SIL Open Font License and are **bundled in the app** (about 1 MB), so they work offline and look the same on every phone. Licence files: `docs/licenses/`.

| Style | Font | Size / line | Use |
|---|---|---|---|
| Display | Tiro | 34 / 42 | Logo lockup, opening |
| Headline | Tiro | 26 / 34 | Screen titles |
| Title large | Tiro | 21 / 29 | Card titles, puja names on detail |
| Title | Tiro | 18 / 26 | Section headings, list items |
| Body large | Mukta | 18 / 28 | Main reading text |
| Body | Mukta | 16 / 24 | Normal text |
| Label | Mukta Medium | 15 / 20 | Buttons, chips |
| Small | Mukta | 13 / 18 | Meta (hours, size, token) |

Body text is larger than usual because many users are elders. Every size scales with the phone's font setting up to 200%.

**Logo:** "VIDHILOK" in Tiro capitals with wide letter-spacing (English), or "विधिलोक" in Tiro (Hindi and Maithili), in gold on earth-red or indigo, with a line of aripan dots below.

---

## 4. Shape and space

| Item | Rule |
|---|---|
| Cards | 24 dp corners |
| Sheets and header bands | 28–30 dp corners (bottom corners of header bands) |
| Buttons and chips | Fully rounded (pill) |
| Icon tiles | 18 dp corners |
| Spacing scale | 4, 8, 12, 16, 24, 32 dp; screen side margin 16 dp |
| Touch targets | At least 48 dp |
| Shadows | Only on the one most important card on a screen, soft (10 dp blur, 10% warm brown) |
| Borders | 1 dp, Line colour |

**Mithila details, used lightly:**

- A line of **aripan dots** under header bands.
- The **aripan lotus as a faint watermark** (15–20% opacity) on service headers and the puja cover.
- Never full Madhubani paintings behind text.

---

## 5. Icons

- **Service icons are the tattva yantra signs**, drawn as outlines in the element's deep colour on its tint.
- **Interface icons** (home, calendar, book, headphones, profile, search, bell) are simple outline icons, 1.8 dp stroke, rounded ends.
- Every icon in navigation has a word under it.

---

## 6. Motion

### 6.1 Opening: "Aripan"

| Time | What happens |
|---|---|
| 0.0 s | Warm earth-red floor (freshly plastered courtyard). |
| 0.3 s | The aripan draws itself in rice-white from the centre outwards: inner circles, an eight-petal lotus, petal veins, dots, outer rings. |
| 1.6 s | The five elements awaken, heaviest to subtlest, each sign in its colour with a soft halo: Prithvi → Jal → Agni → Vayu → Akash. |
| 3.0 s | The diya at the centre lights; its warm glow spreads; one gentle vibration. **No sound** (people open apps in public). |
| 3.6 s | The name appears in gold, with the tagline in the person's language. |

- **First open after install:** full version, about 4 s. **Tap anywhere to skip.**
- **Every later open:** under 1 s — the finished aripan, the diya lights, the app opens.
- **"Remove animations" turned on in phone settings:** the finished picture, no movement.
- Drawn in code (no video, no large image).

### 6.2 Everywhere else

- Screen changes: gentle fade and slide, 250 ms.
- Pressing a card: slight scale (98%) and tint, 120 ms.
- Nothing moves on its own except the diya flame and loading indicators.

---

## 7. Screen patterns

### 7.0 Bottom bar and account

The bar floats at the foot of every tab. Five tabs, in this order:

| Tab | हिन्दी | मैथिली |
|---|---|---|
| Home | होम | होम |
| Panchang | पंचांग | पंचांग |
| Bookings | बुकिंग | बुकिंग |
| **Books** (was "Library") | किताबें | किताब |
| **Audio** | ऑडियो | ऑडियो |

**Your account** is not in the bar. It opens from the person button in the header of Home, on its own page with Back: name, details, edit profile, language, sign out. Back goes to Home.

The Panditji's app has its own bar: Today, Requests, Panchang, Books, Me.

### 7.1 Home (Devotee)

Top to bottom:

1. **Sky.** Dark sky with the day's real moon; an arc of moons to look at other days. Header: logo, name, tagline ("Rooted in ritual, guided by faith", the same line in every language and on the first screen; up to three lines on a small phone) and city on the left; search, bell, **account** and the gold **language button** on the right. The language button changes the whole app between English and Hindi at one tap (Maithili is chosen on the account page). Under the day's name: its festival, and "Kharmas · day 10" while Kharmas lasts. **Read today** suggests one granth, with the chapter reached, and 🪔 with the days read in a row.
2. **Today's journey.** One small card in place of the old compact Panchang: the day's times as steps up to a temple, in the order they come: sunrise, Rahu kaal (red edge), Abhijit (green edge), sunset, moonrise. A diya stands on the step of the present time. Above: the tithi with its end, and one line about now ("Now Rahu kaal, till 12:00 pm"). A tap opens the Panchang; the WhatsApp button shares the day.
3. **Puja from Panditji.** A switch: At home, On call, Same day. Small cards with the deity's picture, name, best day and full price. **The row moves by itself**: one card every 3 seconds, slowly, and back to the start after the last. It stops as soon as the person swipes it, and never moves when animations are off or a screen reader is on. The same row on Bookings does this too.
4. **Ask Panditji.** Not a chat. The design has a message (typed or recorded, required) and "Request a call". See 7.9 for what the app shows today.
5. **Coming soon.** One row to swipe: Audio paath, Brahman Bhoj, puja kit. "Notify me" is kept on the phone.
6. **Continue reading**, last, only when a granth is open: cover, place, progress, "Continue".

There are **no pop-ups** on Home. The bell opens a page of the coming festivals and vrats, each with a reminder for the evening before.

**Ask the Panchang** is the one floating button: a round gold 💬 at the bottom right. It opens a chat over the whole screen (the bar steps aside):

- A greeting with six ready questions, a field to type in, and a microphone. After an answer: one or two follow-up questions.
- Every answer comes from the Panchang on the phone, so it works offline. Each shows what was understood, the date with the days left, Remind me and See in calendar. If the Panchang has no answer, it says so and does not guess.
- **The chat is kept for 2 hours, then deleted.** Each question goes 2 hours after it was asked, also when the app is closed. A follow-up that makes no sense alone ("when is its parana?") goes together with the question before it. Signing out deletes it at once. It is kept only on the phone, and the page says that it will be deleted.

**Deity colours** (card tint · button · text). They are used on that puja's cards and page only:

| Deity | Tint | Button | Text | Pujas |
|---|---|---|---|---|
| Vishnu | `#FBF4CB` | `#8A6A08` | `#51400A` | Satyanarayan Katha |
| Shiva | `#E6EDF6` | `#456794` | `#263D5E` | Rudrabhishek |
| Ganesh | `#E7F1DC` | `#4A7530` | `#2B481A` | Griha Pravesh, Mundan |
| Hanuman | `#FCE3CE` | `#B4501A` | `#6B2D0B` | Sundarkand Path |
| Lakshmi | `#FBE1EB` | `#B03A6C` | `#691D3E` | Lakshmi–Ganesh Puja |
| Durga | `#F8DAD5` | `#AE2A25` | `#641512` | Durga Saptashati Path |
| Surya | `#FDE6B4` | `#9C5A08` | `#5E3706` | Navgraha Shanti |
| Saraswati | `#F3F0EA` | `#6E6552` | `#403A2E` | Upanayan |

### 7.2 Service page (e.g. Panditji at Home)

- Header band in the element's deep colour, aripan watermark, back link, title, one-line promise, search field.
- Category chips scroll sideways.
- Rounded list cards: tattva icon tile, name (Tiro), hours · size, **full price** and token below it.

### 7.3 Puja page

- Header in the deity's tint: the picture in an arch with a gold line, deity and best day, name, hours and size.
- Switch: At home, On call, Same day (only the ways that puja offers).
- Cards: **Why do it**, next muhurats (when the puja needs one), **What happens**, **Full price — nothing hidden**, **How it works, step by step**, **Cancellation**.
- One main button at the bottom.
- Prices come from the server's price list only. A price that is not on the server is shown as "Price soon", never guessed.

### 7.4 Forms and onboarding

- The first screen (`panditji-v5`) asks who is coming in: a devotee or a Panditji. A new devotee goes straight to Home, where one pop-up (`onboarding-v1`) asks for name, mobile and city, and can be put off with "Later".
- One question per screen where possible; large choice cards with a clear selected state (deep border + tint).
- The main button sits at the bottom, always in the same place.

### 7.5 Empty and "coming soon" states

- Small aripan mark, one sentence in plain words, and what the person can do now. Never a dead end.

### 7.6 Bookings

1. Title, greeting and city.
2. **Your puja journey**: a dark violet card. For a family with no booking it says so, and shows the **recommended puja**: Satyanarayan Katha on the next Purnima, with a reminder bell, **Book puja** (opens that puja's page) and **Explore all pujas**. After the first booking it shows the pujas done as a road.
3. **Upcoming puja**, only when there is one: a card with the Panditji, a five-step tracker (request, token, Panditji, puja day, done), and Call, Cancel, Details.
4. **Puja from Panditji**: At home and On call, with the same cards as Home.
5. **Same day**: "Need a puja today?" with its three steps, and a button to its page.

**All pujas** is its own page: a switch (at home, on call) and all nine pujas as cards, two in a row.

**A puja for today** is its own page: the three steps, which puja (with "Change"), when, why (required), and Send.

Further states in the design: cancel page (amounts and a reason), puja day (cancelling is closed), request sent.

**Cancellation rule:** a family can cancel until 11:59 pm the day before. 10% of the total price is kept, only from what was paid, and a reason is needed. The date cannot be changed; cancel and book again. If no Panditji is found, or Vidhilok cancels, everything is returned.

### 7.7 Books and reader

**Books** (the tab), top to bottom:

1. **Stage.** Book covers stand in a ring; the day's book is in front. Swipe to turn the ring. Below it: name, one line, and "Open the granth".
2. **Deities.** A row of pictures. Each opens a page with the deity, a mantra and the books.
3. **Continue**, when something is open. Then the **wooden shelves** with every book, and search.
4. **My reading**: a lamp for each of the last seven days, its flame as tall as the time read. It counts only reading done on this phone and starts empty. No streaks to lose.

**Opening moment:** the book comes forward and opens, and the deity appears. 3.3 s the first time a book is opened, 1.35 s after that. A tap skips it, and it is left out when animations are off.

**Reader:**

- One leaf at a time. A swipe turns the leaf; a tap moves to the next verse; holding a verse opens its meaning, highlight and sharing.
- Progress is a **marigold garland**: each verse becomes a flower. At the end the garland is offered to the deity.
- Eight page colours; sandal is the default. The choice is the same for every book.
- Dock: meaning, page colour, text size, chapters, read along.
- Long books open on a **chapters page** with an index and search.
- A text that a Panditji has not checked says so.

### 7.8 Panchang

Top to bottom:

1. **The day.** Night sky, the day's deity in a gold arch, the main event ("Purnima vrat", or "Maa Durga's day"), the tithi, and the advice in one or two plain sentences. Arrows or a swipe move a day; one button shares.
2. **Next festival**: how many days away, Remind me, Book puja, share.
3. **What to do** (green) and **What to avoid** (red). Each opens a list of at most a few tips with the reason, then the works: what else can be done today, or the next good day for each.
4. **The Panchang, made simple.** Panchang means five parts, so there are **five steps down a ghat**: tithi, weekday, nakshatra, yoga, karana. Each says what it is, its own timings, and "For you today". At the river: the day's advice.
5. **Coming festivals**: three, with picture, days left and Book puja.
6. **The year's calendar**: the month as a board standing on a road, with the real moon on each date and a deity on festival days. A tap opens the date's card: do, avoid, book.
7. **The year's road**: the whole year as one road to walk, with filters (festivals, weddings, new home, good days, Ekadashi, Purnima, Amavasya). Kharmas is a stretch of fog.

A work's answer (buying, new work, wedding …) is a **gate**: open, half open or closed, with the reason in words and the next good day. Sharing makes four pictures (4:5): the day's advice, festivals, good dates, the month. A festival's phone message the evening before has Book puja, See the day and Share.

Every date, time and verdict is worked out from the app's own Panchang data and the printed rules of the Mithila Panchang 1434. Words that carry a verdict always say it; colour alone never does.

### 7.9 Designed, waiting for the server

These parts are final in the design but are not shown as working in the app, because the server has nothing behind them yet. **The app never shows sample bookings, invented numbers or a confirmation that did not happen.**

| Part | What the app shows until then |
|---|---|
| Booking a puja, tokens and payment | Full page with price and rules; the button says booking opens soon |
| Journey road, upcoming card, tracker, cancel page, puja-day page | The screen for a family with no booking |
| Same-day request | Its page with the three steps and the pujas it covers; "Tell me when it opens" in place of the form |
| Ask Panditji: message, recording, call | The card with examples and "Tell me when it opens"; no field and no recording, because nobody would receive them |
| "Notify me" and "Tell me when it opens" | The wish is kept on the phone and shown as kept |
| Price for a puja on call | "Price soon" |
| Community puja | Hidden (the design shows it only when a Panditji is available) |
| Audio paath | "Coming soon" card on Home, and the Audio tab (7.10). No play button |
| GST line in the bill | Not shown, until GST registration and an accountant's confirmation |

### 7.10 Audio

Nothing is recorded yet, and the tab says so. Top to bottom:

1. Title and a violet card: picture, "Coming soon", one line (the books in a Panditji's voice) and "Tell me when it opens", kept on the phone.
2. **Until then, read**: every book as a row with its cover. A tap opens the book.

When recordings exist, the rows get a play button; the player follows `design/reader-audio-demo.html`.

---

## 8. Components

| Component | Description |
|---|---|
| `PrimaryButton` | Pill, Agni background, Mukta Medium 16, 56 dp tall, spinner when busy |
| `SecondaryButton` | Pill, outline in Agni, 52 dp |
| `ChoiceCard` | 24 dp card, radio, title (Tiro) + subtitle; selected = Agni border + Agni tint |
| `TattvaIcon(element)` | The yantra sign drawn in code, outline in the element colour |
| `ServiceTile` | 132 dp wide card in the element tint with its TattvaIcon, title, one line |
| `ListCard` | Icon tile + title + meta + price column |
| `SkyHeader` | Indigo band with aripan dots and rounded bottom |
| `ElementHeader` | Element-coloured band with aripan watermark |
| `ModeSwitch` | Rounded switch between ways of doing a puja; 48 dp tall |
| `PujaRow` | Swipeable puja cards, 158 dp wide, with dots; the same on Home and Bookings. Moves by itself (`DriftingRow`) until it is swiped |
| `ChatButton`, `ChatPage` | The gold 💬 on Home and the chat it opens |
| `AudioTab` | The Audio page |
| `GodPicture` | A deity's picture, cropped so the face is never cut |
| `PujaPicCard` | One puja: picture, name, best day, full price; used by the rows and by All pujas |
| `JourneyCard` | The day's times as steps up to a temple |
| `NotifyButton` | "Tell me when it opens"; the wish stays on the phone |
| `PageHead` | Round back button and title, for pages without a coloured header |
| `PanSlab` | A button with a thick lower edge: Book puja, What to do, What to avoid |
| `PanArch` | A deity in the gold arch, on the screen and on shared pictures |
| `SameDayCard` | "Need a puja today?" and its three steps |
| `BillCard` | Itemised price with total, now and later |
| `AripanScene(progress)` | The opening drawing, any progress from 0 to 1 |
| `AripanMark` | Small static aripan for headers, empty states and the icon |

---

## 9. App icon

- **Earth-red (geru) background, rice-white aripan lotus, gold diya at the centre.**
- Adaptive icon (Android 8+), with a one-colour version for themed icons (Android 13+).
- The same mark, small, is used in the app's headers.

---

## 10. Honesty and accessibility rules

| Rule | Why |
|---|---|
| Full price shown before any request or payment | PRD R-PRICE-1, "Sahi Daam" |
| No countdowns, scarcity messages, pop-up offers or auto-ticked extras | Trust; Consumer Protection Rules |
| Free things are clearly marked "Free" and never lead to a hidden charge | Trust |
| Text scales to 200%, touch targets ≥ 48 dp, every control has a spoken label | PRD 6.2 |
| Colour is never the only signal (icons and words too) | Colour-blind users |
| Animations stop when the phone asks for reduced motion | Comfort, accessibility |

---

## 11. Language rules

1. The **language choice screen** is the only screen that shows all three languages together.
2. After a choice, **every word** follows it — including the app name: "Vidhilok" in English, "विधिलोक" in Hindi and Maithili.
3. Before a choice (the very first opening), the app uses the phone's language.
4. Dates, months and weekdays use our own translated names; numbers use Indian grouping (₹1,001).
5. Content from the server carries its own text per language; if Maithili is missing, Hindi, then English.
6. Maithili text is reviewed by the admin before release (PRD D-19).

---

## Change log

| Version | Date | Change |
|---|---|---|
| 1.0 | 22 Dec 2026 | First version, from design concept v2 ("Aripan + Pancha Tattva"), approved by Akhil. |
| 2.0 | 25 Dec 2026 | Four final designs: Home v7, Bookings v4, Granthalaya v4, Panchang v15. New section 0 with the rule that every design change updates this document. Deity pictures and colours, puja page, cancellation rule, and the list of parts waiting for the server. |
| 3.0 | 25 Dec 2026 | Home v8, Bookings v5 and Panchang v23 are final. Home: "Today's journey" card, language button, no pop-ups, no chat. Bookings: recommended puja, All pujas page, same-day page. Panchang: advice first, five ghat steps, calendar, the year's road. The Panchang chat, the daily question, the lotus and "My sky" are gone. All older design files were deleted. |
| 3.1 | 25 Dec 2026 | One tagline everywhere, in every language: "Rooted in ritual, guided by faith". Bottom bar: Library is now **Books**, new **Audio** tab, the account moved to the header of Home (in place of the bag). **Ask the Panchang** chat is back on Home and is deleted after 2 hours. The puja row moves by itself. The festival-wheel page and its card were removed from Books. |
