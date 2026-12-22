# Vidhilok — Library ("Pothi") Design Concepts

**Version 0.1 — draft for decision, 22 Dec 2026.** Interactive prototype: `design/granth-concepts.html` (open in a browser; every phone is clickable).
This document lists the options. After the decisions in section 7, version 1.0 becomes the final spec and is folded into the [Design System](DESIGN.md).

---

## 1. The problem

Reading a sacred text on a phone the traditional way — a long block of verses — tires people quickly, and the meaning is hard to follow. We want reading to be:

- **Clear:** each verse followed by its meaning, and the eye always knows which is which.
- **Engaging for a long time:** small moments of progress and reward, never a wall of text.
- **Fast to reach:** as few taps as possible to the text you want.
- **Light:** natural colours (sky, river, earth), no heavy decoration — same Aripan + Pancha Tattva style as the rest of the app.

## 2. Name of the section

| Option | Tab label | Notes |
|---|---|---|
| **पोथी (recommended)** | पोथी / Pothi | The word Bihar and Mithila homes use for the scripture bundle. Short, warm, unique to us. Screen title "पोथी — ग्रंथ संग्रह". |
| ग्रंथ संग्रह | ग्रंथ | Clear and respectful; long for a tab label. |
| स्वाध्याय | स्वाध्याय | Meaningful but sounds like study/homework. |
| पाठ | पाठ | Good for daily recitation, too narrow for katha and Mithila stories. |

Mithila shelf: **मिथिला पोथी** (recommended, pairs with Pothi), मिथिला विशेष (current), or मैथिल धरोहर. Always in Maithili for every user, with a short subtitle in the user's language.

## 3. Pothi home — two layouts

**Rule for both: no book detail page.** Tapping a book opens the text at the last-read verse; "About" is a tab inside the reader.

| | A · शेल्फ (Shelf) | B · आज का पाठ (Today first) |
|---|---|---|
| Top | Morning-sky header + "पढ़ना जारी रखें" card | "Today's paath" card picked by day/festival (Tuesday → Hanuman Chalisa, Navratri → Durga Saptashati) |
| Mithila | A Madhubani-coloured band on the first screen | A second tab: सब ग्रंथ \| मिथिला पोथी |
| Books | Cover grid (2 columns), "अर्थ सहित" badge | List rows with progress % |
| Best for | A growing collection; Mithila visibility | Daily habit |

The two can be combined: A's layout with B's "today" card on top.

## 4. Reading — three modes

Common to all: **original** in deep indigo (#232B47) with the classical Tiro font; **meaning** in sky blue (#20506F text on #EAF3FA band) with the plain Mukta font, labelled "अर्थ". Doha lines break at the half-line so verses never wrap badly. Text size A−/A+. The app remembers the last verse.

| Mode | What it is | For | Interaction |
|---|---|---|---|
| **धारा (Stream)** — suggested default | Scroll of verse cards, meaning below each | Reading and understanding | मूल + अर्थ / सिर्फ मूल / सिर्फ अर्थ switch; chapter chips; progress bar; tap a verse → Save · Share as image card · Listen (later); "पाठ पूर्ण" at the end |
| **पोथी (One leaf)** | One verse per page on a pothi leaf with red margin lines | Slow, devotional reading | Swipe or Next; hide/show meaning; tap page number to jump |
| **दीप (Paath mode)** | Evening sky, one glowing verse, mala ring | Daily recitation (e.g. Chalisa 7 or 11 times) | Meaning only on request; big "अगला"; ring fills; repeat counter; a diya lights on completion; screen stays awake |

Ideas to keep long reading pleasant (pick any): progress ring and "पाठ पूर्ण" moment; a gentle daily streak; saving favourite verses; sharing a verse as a beautiful image card on WhatsApp; audio recitation later.

## 5. Mithila Pothi — a different look

- Madhubani feel: off-white "khari" paper, four natural pigments (kusum red #B8322A, haldi yellow #E0A526, patta green #3E7D4F, neel blue #27408B), double-line borders, the paired fish motif.
- Each book shows its festival and month (e.g. सामा–चकेवा · कातिक शुक्ल द्वितीया–पूर्णिमा).
- Story reader: large first letter, comfortable paragraphs, each folk song (गीत) in its own turmeric card, credit line at the end.
- "आबि रहल अछि" cards only for books we are really preparing.

## 6. Taps to the goal

| Goal | Proposed |
|---|---|
| Continue reading | 1 tap from Pothi (and a card on Home) |
| Open any book | 2 taps (tab → book), straight into the text |
| Today's paath | 1 tap from Pothi (layout B or combined) |
| Jump to a chapter/verse | 1 tap inside the reader |
| A Mithila book | 2 taps (tab → book) |

## 7. Decisions needed

1. Name: पोथी or ग्रंथ संग्रह? Mithila shelf: मिथिला पोथी or मिथिला विशेष?
2. Home layout: A, B, or A + B's "today" card?
3. Reading modes for the first release: suggested धारा (default) + दीप; पोथी later.
4. Meaning colour: sky blue (shown) or river green?
5. Content: verse-by-verse meaning exists for Hanuman Chalisa, Bajrang Baan and Vishnu Sahasranama. Sundarkand (446 verses) and Durga Saptashati (700) need our own Hindi meanings (the Gita Press translation stays out). Which first?

## Change log

| Version | Date | Change |
|---|---|---|
| 0.1 | 22 Dec 2026 | First concepts: naming, two home layouts, three reading modes, Mithila look |
