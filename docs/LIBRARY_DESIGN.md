# Vidhilok — Granth Sangrah (Scriptures) Design Concepts

**Version 0.4 — fourth round, 22 Dec 2026.** The current design is `design/granth-v4.html` and section 7.7 of [DESIGN.md](DESIGN.md). This document keeps the thinking from the first four rounds; their prototypes were deleted on 25 Dec 2026 and can be found in the git history. In the app the section is called **Books** since 0.16.1.

## 0. Version 0.4 — what is current

Decisions from review of v0.3 (Akhil, 22 Dec 2026): v0.3 direction approved ("looks really great"; the festival reminder liked). Asked for: every word to follow the app language (English showed मंगल instead of Tuesday; the meaning switch must change too); an alternative to scrolling for large books; a clear way to show each kind of verse in every book; festival reminders.

| Part | v0.4 design |
|---|---|
| Language | One app language (मैथिली · हिन्दी · English), chosen on home, remembered, applied to **every word on every screen**: days (मंगल → Tuesday; Maithili मंगल दिन), meaning switch (अर्थ: दिखाएँ · छुपाएँ / Meaning: Show · Hide / अर्थ: देखाउ · नुकाउ), verse labels (चौपाई → Chaupai), section names (Durga and Sundarkand sections get English names), buttons, messages, notifications. Holy text stays in its script; Mithila stories stay in Maithili. If a meaning exists only in Hindi, it is shown with a small "in Hindi" label |
| Reading styles by size | **One page** (up to ~80 verses: Chalisas, Bajrang Baan, Ganesh/Shiv Stuti, Aditya Hridayam, Satyanarayan) — scroll + drag bar. **Page + पाठ-माला** (long, one sitting: Sundarkand 446, Vishnu Sahasranama 209) — a mala button opens a sheet with a ring of beads (one per doha/section, every 10 shlokas for long sections), coloured by part (opening · main · closing); turn it with a finger, the centre shows the part and range, "read from here" jumps there; an orange dot marks where the reader stopped; a number box jumps to "doha 32" / "shloka 50". **Chapter by chapter** (multi-day: Durga Saptashati) — a book page with a chapter ring (13 big numbered beads coloured by प्रथम/मध्यम/उत्तम चरित्र, read chapters filled, angas and closing parts as small beads), the 7-day Navratri plan (1 · 2–3 · 4 · 5–8 · 9–10 · 11 · 12–13; tapping a day lights its beads and shows shlokas and minutes; "every day first: Kavach · Argala · Kilak"), a chapter list and chips for the parts before/after; then one chapter at a time with ‹ › , progress bar and a "next chapter" card |
| Verse styles | chaupai: white card + number circle · doha/sortha: warm haldi card, centred · chhand: dashed card · shloka: Sanskrit card with an edge in the book colour · prose: flowing text with a drop cap · speaker lines (मार्कण्डेय उवाच, देवा ऊचुः): saffron pill · headings/colophons (विनियोगः, ॥ इति … ॥): small centred line · Vishnu Sahasranama meanings: name → meaning rows. The meaning band stays sky blue everywhere |
| Festival reminders | Real notifications, built from the festival data: off until the user taps 🔔 (permission asked then); evening before (7 pm) and morning of (6 am); optional weekly paath reminder; in the app language; one tap opens the book where the reader stopped; scheduled on the phone (WorkManager), no server, no cost. Festivals without a book of their own can suggest a general one (Chhath, Tila Sakrait → Aditya Hridayam) |
| Weekday dial | Every day now has a paath: सोम → शिव चालीसा, शिव स्तुति · मंगल → हनुमान चालीसा, बजरंग बाण · बुध → गणेश स्तुति · गुरु → विष्णु सहस्रनाम, सत्यनारायण · शुक्र → दुर्गा सप्तशती · शनि → सुन्दरकाण्ड, हनुमान चालीसा · रवि → आदित्यहृदय |
| New book colours | Ganesh Stuti green (#8CCB8A→#3E9467, modak), Shiv Chalisa indigo (#A3ACDD→#5A64A8, damru), Shiv Stuti sky (#8FB6E8→#4F7FC4, moon), Aditya Hridayam sunrise (#F7A072→#D9443A, sun) |

## 0b. Version 0.3 (kept where not changed above)

Decisions from review of v0.2 (Akhil, 22 Dec 2026): no auto-flow and no Next button; reading is a scroll with a drag bar; meaning shown the v0.1 way; more colour and better polish, not loud.

| Part | v0.3 design |
|---|---|
| Home (ग्रंथ संग्रह / Scriptures) | Title + date; **continue card** (book emblem, verse, progress, ▶) → **today chips** (weekday paath, ekadashi) → **all books** as 2-column colour tiles with in-place filters (सब · चालीसा · स्तोत्र · पाठ · कथा) |
| Reader | Verse card: number circle in the book's colour, verse in deep indigo Tiro; **meaning band** in sky blue (#EEF6FC, text #24506E) labelled अर्थ; **one app-wide meaning switch** (अर्थ: दिखाएँ · छुपाएँ) on every reader page: showing or hiding applies to every book and every page and is remembered on the phone; while hidden, "अर्थ देखें" under a verse opens only that verse's meaning; section headings with aripan dots; tap a verse → Save · Share as image · Copy; **scroll bar on the right edge** in the book's colour, drag to move through the book, bubble shows "चौपाई 7", ticks mark sections; text size; night switch; "पाठ पूर्ण" at the end |
| वार-चक्र (home) | The seven days sit on an arc at the top of home, today in front (आज). Swipe or tap a day: it snaps to the front and the middle shows that day's paath with direct buttons (मंगल → हनुमान चालीसा, बजरंग बाण; गुरु → विष्णु सहस्रनाम, सत्यनारायण; शुक्र → दुर्गा सप्तशती; शनि → सुन्दरकाण्ड, हनुमान चालीसा; सोम/बुध/रवि → "जल्द आ रहा" until those books are added). Replaces the "today" chips |
| Colour | Each book has one soft colour used for its tile, verse numbers and scroll bar: Hanuman Chalisa saffron (#F4A261→#E0652A), Bajrang Baan earth (#D7A56E→#A86B35), Vishnu Sahasranama blue (#7B9BE0→#3D5DB0), Sundarkand teal (#5BC0B4→#2A8A85), Durga Saptashati rose (#EE8A98→#C24660), Satyanarayan gold (#F2C35E→#D79A2B). Meaning band is the same sky blue in every book |
| Icons | Line icons for navigation and actions; a white line emblem per book (gada, arrow, chakra, waves, trishul, lotus) |

Sections 1–7 below record the v0.2 round; where they differ from this table, this table wins (auto-flow and picture stories are dropped).

After the decisions in section 7 this becomes version 1.0 and is folded into the [Design System](DESIGN.md).

---

## 1. Decisions from review of v0.1

| Topic | Decision (Akhil, 22 Dec 2026) |
|---|---|
| Name | ग्रंथ संग्रह, translated with the app language |
| Home layout | Layout B direction, but it must need even less effort |
| Reading | Paath mode only, with automatic flow (no pressing Next), friendlier colours |
| Taps | As few as possible everywhere |

## 2. Principles

1. **The screen already shows what you came for.** The next verse is on the first screen; one tap plays it.
2. **No tabs, no detail pages.** Filters change the list in place; a book's ▶ plays it directly.
3. **Reading moves by itself.** The user only starts, pauses or stops.
4. **Zero-tap starts** from outside the screen (icon shortcut, reminder, Home card).
5. **Light and natural colours:** dawn peach and sky blue by default.

## 3. Name

| Language | Screen title | Tab label |
|---|---|---|
| Maithili | ग्रन्थ संग्रह | ग्रन्थ |
| Hindi | ग्रंथ संग्रह | ग्रंथ |
| English | Scriptures | Scriptures |

"Scriptures" is plain English that everyone understands; "Library" sounds like borrowing books.

## 4. Home — two versions of layout B

| | B1 · आज (Today) | B2 · मंच (Stage) |
|---|---|---|
| First thing seen | "Continue" card showing the actual next verse + big ▶ | Big swipeable book cards sorted for today (Tuesday → Hanuman Chalisa first), each with one ▶ |
| Today | "For today" cards: weekday paath, upcoming ekadashi | The reason is printed on the card ("आज मंगलवार", "कल आपने पढ़ा") |
| All books | List with in-place filters: सब · चालीसा · स्तोत्र · पाठ · कथा; progress ring | Swipe through the deck |
| Search | Voice search (🎙) | Voice search (🎙) |
| Best for | Users with several books in progress | Elders; fewest decisions |

## 5. Paath mode with auto-flow

- Press ▶ once. Each word of the verse lights up in turn at a calm recitation pace, a short pause, then the meaning fades in, then the next verse arrives by itself.
- Tap anywhere to pause, tap again to continue; ‹ › to step back or forward.
- Pace: धीमा · सामान्य · तेज. Meaning: on/off. Count: 1 · 3 · 7 · 11 times; the next round starts by itself.
- Mala beads on top fill verse by verse. A diya lights when the paath is complete, with today's count and streak.
- Light: **प्रभात (dawn, default)** — peach to sky blue; **संध्या (sunset)** — peach, rose and lilac; **रात्रि (night)** — deep indigo. Option: follow the time of day automatically.
- Colours (dawn): verse already read #24405F, current word saffron #C9561B on #FFE2BF, coming words #A3B3C5, meaning #2B5F86 on a white card.
- Screen stays awake while playing. When recorded voice is added later, the same word-lighting follows the audio.

## 6. Fewer taps

| Goal | v0.1 | v0.2 |
|---|---|---|
| Continue my paath | 2 taps + Next for every verse | **0** (shortcut / reminder) or **1**; then it flows |
| Today's paath | 2 | **1** |
| Any book | 2 | **1** (▶ on the book) |
| Filter by type | — | **1**, in place |
| Find by name | type | speak |

Zero-tap starts: (1) Android app-icon shortcut "हनुमान चालीसा जारी रखें"; (2) a paath reminder at the user's usual time that opens already playing; (3) the same "continue" card on the Home tab.

## 7. Decisions needed

1. Home: B1 (Today) or B2 (Stage)?
2. Auto-flow: is "सामान्य" pace right? Meaning on or off by default during paath?
3. Default light: dawn, or follow the time of day?
4. Zero-tap starts: all three?
5. Content: meanings for Sundarkand (446) and Durga Saptashati (700) — which first?

## Change log

| Version | Date | Change |
|---|---|---|
| 0.1 | 22 Dec 2026 | First concepts: naming, two home layouts, three reading modes |
| 0.2 | 22 Dec 2026 | After review: translated name (ग्रंथ संग्रह / Scriptures), layout B in two versions, auto-flow paath with dawn/sunset/night light, zero-tap starts |
| 0.3 | 22 Dec 2026 | Weekday dial (वार-चक्र) on home. Meaning show/hide is one app-wide, remembered choice (also live in the app, build 0.4.0); auto-flow removed; scroll reader with drag bar and v0.1 meaning band; per-book colours, line icons and emblems |
| 0.4 | 22 Dec 2026 | Everything follows the app language; three reading styles by book size (one page · page + पाठ-माला ring · chapter-by-chapter book page with Navratri plan for Durga Saptashati); a look for every verse kind; festival reminders as phone notifications; new books Ganesh Stuti, Shiv Chalisa, Shiv Stuti, Aditya Hridayam in the design; prototype reads real text |
| 0.5 | 25 Dec 2026 | The festival-wheel page and everything about it removed. Section renamed to Books |
