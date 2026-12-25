# Vidhilok (विधिलोक) — Design System

| | |
|---|---|
| Version | **2.0** |
| Date | 25 Dec 2026 |
| Owner | Akhil Anand |
| Status | The foundation (sections 1–6) was approved on 22 Dec 2026. The four final screen designs in section 0 were approved on 25 Dec 2026. |
| Related | [PRD](PRD.md) · [Engineering Requirements](ENGINEERING.md) · [Database Design](DATABASE.md) · [API Design](API.md) |

**How to read this document:** section 1 is the idea behind the design. Sections 2–6 are the building blocks (colour, letters, shapes, icons, motion). Sections 7–9 show how screens are put together. Sections 10–11 are the rules that keep the app honest, accessible and in the right language. The visual reference for each screen is the file named in section 0 (open it in Chrome).

---

## 0. The final designs

This table says which design is in force. The file is the visual reference; this document says how it is built and why.

| Screen | Final design | Section | Approved |
|---|---|---|---|
| Home, puja page | `design/home-premium-v7.html` with `design/puja-shared.js` | 7.1, 7.3 | 25 Dec 2026 |
| Bookings | `design/bookings-v4.html` | 7.6 | 25 Dec 2026 |
| Library: Granthalaya and reader | `design/granth-v4.html` | 7.7 | 25 Dec 2026 |
| Panchang | `design/panchang-v15.html` | 7.8 | 25 Dec 2026 |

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
| **Akash** · Space | ◉ circle with bindu (all-holding) | Twilight indigo `#232B47` | `#E6E8F0` | Library, mantras, Panchang (sound, *shabda*, is Akash's quality) |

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
| Headings, puja names, logo | **Tiro Devanagari Hindi** (with its matching Latin letters) | Made for Hindi and Sanskrit book printing — classical, like a printed pothi, and very readable |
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
- **Interface icons** (home, calendar, book, profile, search, bell) are simple outline icons, 1.8 dp stroke, rounded ends.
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

### 7.1 Home (Devotee)

Top to bottom:

1. **Sky.** Dark sky with the day's real moon; an arc of moons to look at other days. Header: logo, name and city on the left; search, bell and bag on the right. "Read today" suggests one granth for the day.
2. **Compact Panchang.** Tithi with its end, and nakshatra. A **day bar** of eight equal parts from sunrise to sunset: gold is good, clay is Rahu kaal, sand is ordinary. The sun stands at the present time, can be slid to any other, and "↺ now" brings it back. Below it a **road of festivals**: the day and the next four. Then **Learn today**: one question a day, closed until tapped; a petal of the lotus fills for each day of the week answered. "Just tell me" always works, and nothing is lost by a wrong answer or a missed day.
3. **Puja from Panditji.** A switch: At home, On call, Same day. Small cards with the deity's picture, name, best day and full price.
4. **Ask Panditji.** One illustrated card and three ready questions, which the Panchang chat answers.
5. **Coming soon.** Puja kit (seven dots name what is in the box), Audio paath, Brahman Bhoj. "Notify me" is kept on the phone.
6. **Continue reading**, last, only when a granth is open.

A floating button opens the Panchang chat. The bell lists the coming festivals and vrats, each with a reminder for the evening before. The bag shows bookings, or the three ways to have a puja.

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

- One question per screen where possible; large choice cards with a clear selected state (deep border + tint).
- The main button sits at the bottom, always in the same place.

### 7.5 Empty and "coming soon" states

- Small aripan mark, one sentence in plain words, and what the person can do now. Never a dead end.

### 7.6 Bookings

1. Title, greeting and city.
2. **Your puja journey**: a dark violet card with the pujas done and the next good day.
3. **Upcoming puja**: a card with the Panditji, a five-step tracker (booked, Panditji assigned, call, puja day, done), and actions.
4. **Puja from Panditji**: At home and On call, with the same cards as Home.
5. **Same day**: "Need a puja today?" with its three steps.

Further states in the design: cancel page (amounts and a reason), puja day (cancelling is closed), same-day form, request sent.

**Cancellation rule:** a family can cancel until 11:59 pm the day before. 10% of the total price is kept, only from what was paid, and a reason is needed. The date cannot be changed; cancel and book again. If no Panditji is found, or Vidhilok cancels, everything is returned.

### 7.7 Library: Granthalaya and reader

**Granthalaya** (the Library tab), top to bottom:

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

1. **Sky.** The sky at that hour with the sun or moon in its true place; slide it through the day. Five stars open tithi, nakshatra, yoga, karana and day.
2. **What this day is good for**: the works it suits, as a journey.
3. **When is it good?** A month calendar with filters (puja, travel, buying, new work, vivah, griha pravesh, mundan, upanayan, dviragaman).
4. **Lotus of the day**: the timings as petals.
5. **Festivals**, with the deity's picture and how many days are left.
6. **My sky**: the 27 nakshatras. A star lights when the day's question is answered. It starts empty.

Sheets: learn, a clear answer for a chosen work and day, the daily question, sharing (seven card styles, 4:5). Every date, time and verdict is worked out from the app's own Panchang data. Words that carry a verdict always say it; colour alone never does.

The chat "Ask the panchang" and the festival reminders are on **Home** (floating button, and the bell).

### 7.9 Designed, waiting for the server

These parts are final in the design but are not shown as working in the app, because the server has nothing behind them yet. **The app never shows sample bookings, invented numbers or a confirmation that did not happen.**

| Part | What the app shows until then |
|---|---|
| Booking a puja, tokens and payment | Full page with price and rules; the button says booking opens soon |
| Upcoming card, tracker, cancel page, puja-day page | An honest empty state |
| Same-day request | The three steps and "this opens soon"; no form |
| Price for a puja on call | "Price soon" |
| Community puja | Hidden (the design shows it only when a Panditji is available) |
| Message to a Panditji | "This opens soon"; the Panchang chat answers questions about dates |
| GST line in the bill | Not shown, until GST registration and an accountant's confirmation |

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
| `PujaRow` | Swipeable puja cards, 158 dp wide, with dots; the same on Home and Bookings |
| `GodPicture` | A deity's picture, cropped so the face is never cut |
| `HomePanchangCard` | Day bar, festival road and the daily question |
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
