# Vidhilok (विधिलोक) — Design System

| | |
|---|---|
| Version | **1.0** |
| Date | 22 Dec 2026 |
| Owner | Akhil Anand |
| Status | Approved by Akhil on 22 Dec 2026 (concept v2: "Aripan + Pancha Tattva"). |
| Related | [PRD](PRD.md) · [Engineering Requirements](ENGINEERING.md) · [Database Design](DATABASE.md) · [API Design](API.md) |

**How to read this document:** section 1 is the idea behind the design. Sections 2–6 are the building blocks (colour, letters, shapes, icons, motion). Sections 7–9 show how screens are put together. Sections 10–11 are the rules that keep the app honest, accessible and in the right language. The visual reference is `design/ui-concepts-v2.html` (open it in Chrome).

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
| **Light** | All art drawn in code; the app stays near 10 MB. |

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

### 7.1 Home (Devotee) — help first

Top to bottom:

1. **Sky band** (Akash indigo, aripan dots below): aripan mark, "Pranam, name", bell; today's date and city; **tithi, sunrise and sunset** once the panchang is built.
2. **Help card** (most important card, with shadow): "Unsure which puja, or how to do it? Talk to a verified Panditji — free." Button: **Ask a Panditji**.
3. **Coming up — and how to observe:** festival cards that scroll sideways (Jal), each with "How to observe" and "Remind me", including Mithila-specific names (e.g. Tila Sankranti).
4. **When you need a Panditji:** service tiles that scroll sideways, each with its tattva sign and tint.
5. **Continue reading** (Akash card with progress).
6. **Bottom bar:** Home · Panchang · Bookings · Library · Profile.

Sections without content yet (festivals before the panchang is built, reading before the library) are not shown — no empty boxes.

### 7.2 Service page (e.g. Panditji at Home)

- Header band in the element's deep colour, aripan watermark, back link, title, one-line promise, search field.
- Category chips scroll sideways.
- Rounded list cards: tattva icon tile, name (Tiro), hours · size, **full price** and token below it.

### 7.3 Detail page (e.g. a puja)

- Cover in the element colour with the aripan and lit diya.
- Floating title card: name, hours, size, verified badge (gold).
- "What happens" in 3 short points.
- **"Full price — nothing hidden"** bill: dakshina, kit (if chosen), total, **pay now** (token + kit), **on the puja day before it starts** (balance).
- One main button at the bottom (Agni).

### 7.4 Forms and onboarding

- One question per screen where possible; large choice cards with a clear selected state (deep border + tint).
- The main button sits at the bottom, always in the same place.

### 7.5 Empty and "coming soon" states

- Small aripan mark, one sentence in plain words, and what the person can do now. Never a dead end.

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
