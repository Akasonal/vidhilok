"""Turns book text files in content/books/ into a D1 migration for the content database.

Usage:  python content/build_books.py hanuman-chalisa 0003
Writes: server/migrations/content/<NNNN>_book_<id>.sql
Also reads books/<id>.about.<lang>.md (mai, hi, en) if present.

Verse file books/<id>.txt (see books/hanuman-chalisa.txt):
  '# ...'        comment lines (title, source)
  '## <title>'   starts a chapter (section)
  blank line     separates verses; a verse is one or more lines
  '@<kind>'      optional first line of a verse: doha, chaupai, shloka, sortha, prose, verse
                 (chhand -> verse). Without it the chapter's kind from BOOKS is used.

Translation file books/<id>.<lang>-translation.txt, lang = hi, mai or en (optional):
  the same '## ' sections, same order, as the verse file. Each block starts with a marker line:
  '[N]'          meaning of verse N of that section (N counts the section's verses from 1)
  '[N-M]'        one meaning for verses N to M together; stored on verse M (the last one)
  '[-]'          note with no verse (e.g. a vidhi instruction); skipped
  Stored as JSON in verses.meaning, e.g. {"hi": "..."}.
"""
import json
import pathlib
import re
import sys
import time

ROOT = pathlib.Path(__file__).resolve().parent
SERVER = ROOT.parent / "server" / "migrations" / "content"

# Book details. Title per language; source and checker are recorded for every book (R-LIB-2).
BOOKS = {
    "hanuman-chalisa": {
        "title": {"mai": "श्री हनुमान चालीसा", "hi": "श्री हनुमान चालीसा", "en": "Shri Hanuman Chalisa"},
        "source": "Goswami Tulsidas (public domain). Typed copy supplied by Akhil Anand on 22 Dec 2026; "
                  "two corrections: 'तुह्मरे' to 'तुम्हरे', '||' to '।।'.",
        "checked_by": None,  # to be filled once a Panditji has checked the text
        "sort_order": 1,
        "chapters": [
            {"mai": "आरम्भ दोहा", "hi": "आरंभ दोहा", "en": "Opening doha"},
            {"mai": "चौपाई", "hi": "चौपाई", "en": "Chaupai"},
            {"mai": "समापन दोहा", "hi": "समापन दोहा", "en": "Closing doha"},
        ],
        "kinds": ["doha", "chaupai", "doha"],
    },
    "bajrang-baan": {
        "title": {"mai": "श्री बजरंग बाण", "hi": "श्री बजरंग बाण", "en": "Shri Bajrang Baan"},
        "source": "Traditionally attributed to Goswami Tulsidas (public domain). Typed copy supplied by Akhil Anand "
                  "on 22 Dec 2026; corrections: mistyped letters in 'कृपा' and 'ह्नीं', missing half-line "
                  "'अगिन बेताल काल मारी मर॥' added (standard text).",
        "checked_by": None,
        "sort_order": 2,
        "chapters": [
            {"mai": "आरम्भ दोहा", "hi": "आरंभ दोहा", "en": "Opening doha"},
            {"mai": "चौपाई", "hi": "चौपाई", "en": "Chaupai"},
            {"mai": "समापन दोहा", "hi": "समापन दोहा", "en": "Closing doha"},
        ],
        "kinds": ["doha", "chaupai", "doha"],
    },
    "satyanarayan-katha": {
        "title": {"mai": "श्री सत्यनारायण व्रत कथा", "hi": "श्री सत्यनारायण व्रत कथा", "en": "Shri Satyanarayan Vrat Katha"},
        "source": "Skanda Purana, Reva Khanda (story is traditional). Hindi wording and aarti typed from the page images "
                  "of a PDF from ishwarpooja.com supplied by Akhil Anand on 22 Dec 2026; spelling slips fixed, "
                  "website header/footer removed. Wording rights to be confirmed before publishing.",
        "checked_by": None,
        # Published 23 Dec 2026 on Akhil Anand's decision, before checking (migration 0019).
        "sort_order": 3,
        "chapters": [
            {"mai": "प्रथम अध्याय", "hi": "प्रथम अध्याय", "en": "Chapter 1"},
            {"mai": "द्वितीय अध्याय", "hi": "द्वितीय अध्याय", "en": "Chapter 2"},
            {"mai": "तृतीय अध्याय", "hi": "तृतीय अध्याय", "en": "Chapter 3"},
            {"mai": "चतुर्थ अध्याय", "hi": "चतुर्थ अध्याय", "en": "Chapter 4"},
            {"mai": "पंचम अध्याय", "hi": "पंचम अध्याय", "en": "Chapter 5"},
            {"mai": "आरती", "hi": "श्री सत्यनारायण जी की आरती", "en": "Aarti"},
        ],
        "kinds": ["prose", "prose", "prose", "prose", "prose", "verse"],
    },
    "vishnu-sahasranama": {
        "title": {"mai": "श्री विष्णु सहस्रनाम", "hi": "श्री विष्णु सहस्रनाम स्तोत्र", "en": "Shri Vishnu Sahasranama"},
        "source": "Mahabharata, Anushasana Parva 149 (Maharshi Vyasa; public domain). Devanagari text from "
                  "sanskritdocuments.org 'vsahasranew' (PDF supplied by Akhil Anand, 22 Dec 2026); variant-reading notes, "
                  "site notes and a repeated shloka removed. Hindi meaning written by Vidhilok, to be checked. "
                  "sanskritdocuments.org asks not to repost its files: confirm before publishing.",
        "checked_by": None,
        # Published 23 Dec 2026 on Akhil Anand's decision, before checking (migration 0019).
        "sort_order": 4,
        "chapters": [
            {"mai": "पूर्वपीठिका", "hi": "पूर्वपीठिका", "en": "Introduction"},
            {"mai": "पूर्वन्यास", "hi": "पूर्वन्यास", "en": "Nyasa"},
            {"mai": "ध्यानम्", "hi": "ध्यानम्", "en": "Dhyanam"},
            {"mai": "स्तोत्रम्", "hi": "स्तोत्रम्", "en": "The thousand names"},
            {"mai": "फलश्रुति", "hi": "फलश्रुति", "en": "Phalashruti"},
            {"mai": "समापन श्लोक", "hi": "समापन श्लोक", "en": "Closing shlokas"},
        ],
        "kinds": ["shloka", "prose", "shloka", "shloka", "shloka", "shloka"],
    },
    "sundarkand": {
        "title": {"mai": "श्री सुन्दरकाण्ड", "hi": "श्री सुन्दरकाण्ड", "en": "Shri Sundarkand"},
        "source": "Goswami Tulsidas, Ramcharitmanas (public domain). Text and Hindi translation converted from the Gita Press "
                  "Sundarkand PDF (code 1349) supplied by Akhil Anand, 22 Dec 2026; cover, price, publisher details, preface "
                  "and the Hanuman Chalisa (a separate book) removed. Original verses only: the Gita Press Hindi translation is "
                  "under copyright and is kept out of the app (local copy in reference/sundarkand/, not in the repo).",
        "checked_by": None,
        # Published 23 Dec 2026 on Akhil Anand's decision, before checking (migration 0019).
        "sort_order": 5,
        "chapters": "from_file",  # 69 sections: aarti, vidhi, Kishkindha doha 29-30, mangalacharan, doha 1-60, ...
        "kinds": "verse",          # every verse carries its own @kind tag
    },
    "durga-saptashati": {
        "title": {"mai": "श्री दुर्गा सप्तशती", "hi": "श्री दुर्गा सप्तशती", "en": "Shri Durga Saptashati"},
        "source": "Markandeya Purana (public domain) with the traditional angas, stotras and aartis. Original text "
                  "converted from the Gita Press Durga Saptashati PDF supplied by Akhil Anand, 22 Dec 2026; footnotes "
                  "and Gita Press chapter summaries left out. The Gita Press Hindi translation is under copyright and is "
                  "kept out of the app (local copy in reference/durga-saptashati/, not in the repo).",
        "checked_by": None,
        # Published 23 Dec 2026 on Akhil Anand's decision, before checking (migration 0019).
        "sort_order": 6,
        "chapters": "from_file",  # 39 sections; chapter titles cut at ' — ' (the Gita Press summary)
        "kinds": "shloka",
    },
    "ganesh-stuti": {
        "title": {"mai": "श्री गणेश स्तुति", "hi": "श्री गणेश स्तुति", "en": "Shri Ganesh Stuti"},
        "source": "Brahma Purana, the gods' hymn to Ganesh (public domain). Typed copy supplied by Akhil Anand, "
                  "22 Dec 2026; web introduction removed, line-break sandhi joined. The Hindi translation in that copy "
                  "(Gita Press-style wording) is kept out of the app (local copy in reference/ganesh-stuti/); "
                  "Hindi meaning written by Vidhilok, to be checked.",
        "checked_by": None,
        "sort_order": 7,
        "chapters": [
            {"mai": "देवकृत स्तुति", "hi": "देवकृत स्तुति", "en": "The gods' hymn"},
            {"mai": "फलश्रुति", "hi": "फलश्रुति", "en": "Phalashruti"},
        ],
        "kinds": ["shloka", "shloka"],
    },
    "aditya-hridayam": {
        "title": {"mai": "आदित्यहृदय स्तोत्र", "hi": "आदित्यहृदय स्तोत्र", "en": "Aditya Hridayam"},
        "source": "Valmiki Ramayana, Yuddha Kanda 105 (107 in some editions; public domain). Typed copy supplied by "
                  "Akhil Anand, 22 Dec 2026; typing slips fixed to the standard reading (listed in the text file). "
                  "Hindi meaning written by Vidhilok, to be checked.",
        "checked_by": None,
        "sort_order": 8,
        "chapters": [
            {"mai": "प्रसंग", "hi": "प्रसंग", "en": "The setting"},
            {"mai": "स्तुति", "hi": "स्तुति", "en": "The hymn"},
            {"mai": "फलश्रुति आ विजय", "hi": "फलश्रुति और विजय", "en": "Blessings and victory"},
        ],
        "kinds": ["shloka", "shloka", "shloka"],
    },
    "shiv-chalisa": {
        "title": {"mai": "श्री शिव चालीसा", "hi": "श्री शिव चालीसा", "en": "Shri Shiv Chalisa"},
        "source": "Ayodhyadas (traditional; public domain). Typed from the page images of a PDF supplied by Akhil Anand, "
                  "22 Dec 2026; missing words and two half-lines restored to the standard reading, spelling slips fixed "
                  "(all listed in the text file). Hindi meaning written by Vidhilok, to be checked.",
        "checked_by": None,
        "sort_order": 10,
        "chapters": [
            {"mai": "आरम्भ दोहा", "hi": "आरंभ दोहा", "en": "Opening doha"},
            {"mai": "चौपाई", "hi": "चौपाई", "en": "Chaupai"},
            {"mai": "समापन दोहा", "hi": "समापन दोहा", "en": "Closing doha"},
        ],
        "kinds": ["doha", "chaupai", "doha"],
    },
    "shiv-stuti": {
        "title": {"mai": "श्री शिव स्तुति", "hi": "श्री शिव स्तुति", "en": "Shri Shiv Stuti"},
        "source": "Popular Hindi bhajan 'Ashutosh Shashank Shekhar' (author not known). Typed from a PDF page (India TV) "
                  "supplied by Akhil Anand, 22 Dec 2026; branding removed, one typo fixed. Added on Akhil Anand's "
                  "decision that copyright is not a concern. Hindi meaning written by Vidhilok, to be checked.",
        "checked_by": None,
        "sort_order": 9,
        "chapters": [{"mai": "स्तुति", "hi": "स्तुति", "en": "Stuti"}],
        "kinds": ["verse"],
    },
    # ── Mithila collection: shown in its own section to every user, whatever their language ──
    "jitiya-vrat-katha": {
        "title": {"mai": "जितिया व्रत कथा", "hi": "जितिया (जीवित्पुत्रिका) व्रत कथा", "en": "Jitiya Vrat Katha"},
        "source": "Traditional katha. Maithili text from ilovemithila.com/jitiya-brat-katha (fetched 22 Dec 2026); "
                  "Hindi translation by Pt. Ramtej Pandey, Maithili translation by Narayan Madhushala, as credited there. "
                  "Site blocks removed, four spelling slips fixed. Published with credit on Akhil Anand's decision "
                  "(22 Dec 2026); permission request to the site/translators recommended.",
        "checked_by": None,
        "credit": {
            "mai": "मैथिली अनुवाद: नारायण मधुशाला · हिन्दी अनुवाद: पं. श्री रामतेज पाण्डेय · साभार: ilovemithila.com",
            "hi": "मैथिली अनुवाद: नारायण मधुशाला · हिन्दी अनुवाद: पं. श्री रामतेज पाण्डेय · साभार: ilovemithila.com",
            "en": "Maithili translation: Narayan Madhushala · Hindi translation: Pt. Shri Ramtej Pandey · Courtesy: ilovemithila.com",
        },
        "collection": "mithila",
        "sort_order": 101,
        "chapters": [
            {"mai": "कथाक आरम्भ", "hi": "कथा का आरंभ", "en": "Beginning"},
            {"mai": "जीमूतवाहनक कथा", "hi": "जीमूतवाहन की कथा", "en": "The story of Jimutavahana"},
            {"mai": "चील्ह आ सियारिनक कथा", "hi": "चील और सियारिन की कथा", "en": "The kite and the vixen"},
            {"mai": "कथाक फल", "hi": "कथा का फल", "en": "Blessing of the katha"},
        ],
        "kinds": ["prose", "prose", "prose", "prose"],
    },
    "sama-chakeva": {
        "title": {"mai": "सामा–चकेवा", "hi": "सामा–चकेवा", "en": "Sama Chakeva"},
        "source": "Article 'सामा–चकेवा' from ilovemithila.com/sama-chakewa-background (edited by Narayan Madhushala, "
                  "26 Nov 2023; sources Kunal, Khushilal Yadav, Anita Devi Yadav), fetched 22 Dec 2026. Site blocks and "
                  "discussion questions removed, seven spelling slips fixed. Published with credit on Akhil Anand's "
                  "decision (22 Dec 2026); permission request to the site recommended.",
        "checked_by": None,
        "collection": "mithila",
        "sort_order": 102,
        "credit": {
            "mai": "सम्पादन: नारायण मधुशाला · स्रोत: कुनाल, खुशीलाल यादव, अनिता देवी यादव · साभार: ilovemithila.com",
            "hi": "सम्पादन: नारायण मधुशाला · स्रोत: कुनाल, खुशीलाल यादव, अनिता देवी यादव · साभार: ilovemithila.com",
            "en": "Edited by Narayan Madhushala · Sources: Kunal, Khushilal Yadav, Anita Devi Yadav · Courtesy: ilovemithila.com",
        },
        "chapters": [
            {"mai": "परिचय", "hi": "परिचय", "en": "Introduction"},
            {"mai": "पहिल कथा", "hi": "पहली कथा", "en": "The first story"},
            {"mai": "दोसर कथा", "hi": "दूसरी कथा", "en": "The second story"},
            {"mai": "सामा–खेल: परम्परा आ विधान", "hi": "सामा–खेल: परंपरा और विधि", "en": "The Sama game: custom and ritual"},
            {"mai": "निष्कर्ष", "hi": "निष्कर्ष", "en": "Conclusion"},
        ],
        "kinds": ["prose"] * 5,
    },
    "madhushravani": {
        "title": {"mai": "मधुश्रावणी व्रत कथा", "hi": "मधुश्रावणी व्रत कथा", "en": "Madhushravani Vrat Katha"},
        "source": "Written by Vidhilok (23 Dec 2026) in its own words from the common Mithila folk tradition of the "
                  "festival (Vishahara, Bihula–Bala Lakhandar, Gauri–Shankar). Nothing taken from Shailendra Mohan Jha's "
                  "novel 'मधुश्रावणी' (copyrighted; local reference only). Published on Akhil Anand's request; "
                  "to be checked by a Maithili reader.",
        "checked_by": None,
        "collection": "mithila",
        "sort_order": 103,
        "credit": {
            "mai": "लेखन: विधिलोक, मिथिलाक लोक-परम्पराक आधार पर · जाँच बाँकी",
            "hi": "लेखन: विधिलोक, मिथिला की लोक-परंपरा के आधार पर · जाँच बाकी",
            "en": "Written by Vidhilok from Mithila folk tradition · not yet checked",
        },
        "chapters": [
            {"mai": "परिचय", "hi": "परिचय", "en": "Introduction"},
            {"mai": "पूजाक विधि", "hi": "पूजा की विधि", "en": "How the puja is done"},
            {"mai": "विषहराक कथा", "hi": "विषहरा की कथा", "en": "The story of Vishahara"},
            {"mai": "बिहुला आ बाला लखन्दरक कथा", "hi": "बिहुला और बाला लखन्दर की कथा", "en": "Bihula and Bala Lakhandar"},
            {"mai": "गौरी आ शंकरक कथा", "hi": "गौरी और शंकर की कथा", "en": "Gauri and Shankar"},
            {"mai": "समापन", "hi": "समापन", "en": "Closing"},
        ],
        "kinds": ["prose"] * 6,
    },
}

# ── Simple Devanagari → plain Roman letters, for search ("jay hanuman gyan gun sagar") ──
CONS = {
    "क": "k", "ख": "kh", "ग": "g", "घ": "gh", "ङ": "n", "च": "ch", "छ": "chh", "ज": "j", "झ": "jh", "ञ": "n",
    "ट": "t", "ठ": "th", "ड": "d", "ढ": "dh", "ण": "n", "त": "t", "थ": "th", "द": "d", "ध": "dh", "न": "n",
    "प": "p", "फ": "ph", "ब": "b", "भ": "bh", "म": "m", "य": "y", "र": "r", "ल": "l", "व": "v",
    "श": "sh", "ष": "sh", "स": "s", "ह": "h", "ड़": "r", "ढ़": "rh", "क़": "q", "ख़": "kh", "ग़": "g", "ज़": "z", "फ़": "f",
}
VOWELS = {"अ": "a", "आ": "a", "इ": "i", "ई": "i", "उ": "u", "ऊ": "u", "ऋ": "ri", "ए": "e", "ऐ": "ai", "ओ": "o", "औ": "au"}
MATRAS = {"ा": "a", "ि": "i", "ी": "i", "ु": "u", "ू": "u", "ृ": "ri", "े": "e", "ै": "ai", "ो": "o", "ौ": "au"}
HALANT, NUKTA = "्", "़"
NASAL = {"ं": "n", "ँ": "n"}


def roman_word(word: str) -> str:
    word = word.replace("क्ष", "\x01").replace("ज्ञ", "\x02").replace("त्र", "\x03")
    out = []
    chars = list(word)
    i = 0
    while i < len(chars):
        ch = chars[i]
        if i + 1 < len(chars) and chars[i + 1] == NUKTA:
            ch += NUKTA
            i += 1
        special = {"\x01": "ksh", "\x02": "gy", "\x03": "tr"}.get(ch)
        if ch in CONS or special:
            out.append(special or CONS[ch])
            nxt = chars[i + 1] if i + 1 < len(chars) else ""
            if nxt in MATRAS:
                out.append(MATRAS[nxt])
                i += 1
            elif nxt == HALANT:
                i += 1
            else:
                out.append("a")  # inherent vowel; dropped at the word end below
        elif ch in VOWELS:
            out.append(VOWELS[ch])
        elif ch in NASAL:
            out.append(NASAL[ch])
        elif ch.isascii() and ch.isalnum():
            out.append(ch)
        i += 1
    s = "".join(out)
    # Hindi drops the final inherent 'a' (राम → ram), except in one-letter words.
    if len(s) > 2 and s.endswith("a") and not s.endswith("aa") and word[-1] in CONS:
        s = s[:-1]
    return s


def roman(text: str) -> str:
    words = re.split(r"[\s,।॥|\-]+", text)
    return " ".join(w for w in (roman_word(x) for x in words) if w)


def sql(v) -> str:
    if v is None:
        return "NULL"
    if isinstance(v, int):
        return str(v)
    return "'" + str(v).replace("'", "''") + "'"


KINDS = {"doha", "chaupai", "shloka", "sortha", "prose", "verse"}
ALIAS = {"chhand": "verse", "chhanda": "verse", "mantra": "shloka", "stuti": "verse", "aarti": "verse"}


def blocks(path: pathlib.Path):
    """Sections of a text file: [(title, [block lines, ...]), ...]."""
    sections, block = [], []
    for line in path.read_text(encoding="utf-8").splitlines() + [""]:
        line = line.strip()
        if line.startswith("## "):
            if block:
                sections[-1][1].append(block)
                block = []
            sections.append((line[3:].strip(), []))
        elif line.startswith("#"):
            continue
        elif not line:
            if block:
                sections[-1][1].append(block)
                block = []
        else:
            block.append(line)
    return sections


def parse(path: pathlib.Path):
    """Chapters as lists of (kind or None, text)."""
    chapters = []
    for title, bl in blocks(path):
        verses = []
        for b in bl:
            kind = None
            if b[0].startswith("@"):
                tag = b[0][1:].strip().lower()
                kind = ALIAS.get(tag, tag)
                assert kind in KINDS, f"{path.name} [{title}]: unknown kind tag @{tag}"
                b = b[1:]
            assert b, f"{path.name} [{title}]: empty verse after a kind tag"
            verses.append((kind, "\n".join(b)))
        chapters.append(verses)
    return chapters


MARK = re.compile(r"^\[(-|\d+(?:-\d+)?)\]$")


def translations(book_id: str, chapters):
    """{(chapter index, verse index): {lang: text}} from books/<id>.<lang>-translation.txt."""
    out = {}
    for lang in ("hi", "mai", "en"):
        path = ROOT / "books" / f"{book_id}.{lang}-translation.txt"
        if not path.exists():
            continue
        sections = blocks(path)
        assert len(sections) == len(chapters), (
            f"{path.name}: {len(sections)} sections, verse file has {len(chapters)}")
        for ci, (title, bl) in enumerate(sections):
            seen = set()
            for b in bl:
                m = MARK.match(b[0])
                assert m, f"{path.name} [{title}]: block must start with [N], [N-M] or [-], got {b[0]!r}"
                if m.group(1) == "-":
                    continue
                a, _, z = m.group(1).partition("-")
                a, z = int(a), int(z or a)
                n = len(chapters[ci])
                assert 1 <= a <= z <= n, f"{path.name} [{title}]: [{m.group(1)}] outside 1..{n}"
                assert not seen & set(range(a, z + 1)), f"{path.name} [{title}]: verse {a}-{z} translated twice"
                seen |= set(range(a, z + 1))
                text = "\n".join(b[1:]).strip()
                assert text, f"{path.name} [{title}]: [{m.group(1)}] has no text"
                out.setdefault((ci, z - 1), {})[lang] = text
            print(f"  {lang} [{title}]: {len(seen)}/{len(chapters[ci])} verses have a meaning")
    return out


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    book_id, number = sys.argv[1], sys.argv[2]
    meta = BOOKS[book_id]
    chapters = parse(ROOT / "books" / f"{book_id}.txt")
    if meta["chapters"] == "from_file":  # section titles as written in the text file, same in every language
        nums = str.maketrans("०१२३४५६७८९", "0123456789")
        meta["chapters"] = [
            {"mai": t, "hi": t, "en": t.replace("दोहा", "Doha").replace("सोरठा", "Sortha").translate(nums)
             if t.split()[0] in ("दोहा", "सोरठा") else t}
            for t in (t.split(" — ")[0] for t, _ in blocks(ROOT / "books" / f"{book_id}.txt"))
        ]
    if isinstance(meta["kinds"], str):
        meta["kinds"] = [meta["kinds"]] * len(chapters)
    assert len(chapters) == len(meta["chapters"]), "chapter count does not match BOOKS entry"
    meanings = translations(book_id, chapters)
    about = {}
    for lang in ("mai", "hi", "en"):
        f = ROOT / "books" / f"{book_id}.about.{lang}.md"
        if f.exists():
            about[lang] = f.read_text(encoding="utf-8").strip()
    now = int(time.time() * 1000)
    lines = [
        f"-- Book: {book_id}. Generated by content/build_books.py from content/books/{book_id}.txt; do not edit by hand.",
        f"DELETE FROM verses WHERE book_id = {sql(book_id)};",
        f"DELETE FROM chapters WHERE book_id = {sql(book_id)};",
        f"DELETE FROM books WHERE id = {sql(book_id)};",
        "INSERT INTO books (id, title, source, checked_by, status, sort_order, updated_at, about, collection, credit) VALUES "
        f"({sql(book_id)}, {sql(json.dumps(meta['title'], ensure_ascii=False))}, {sql(meta['source'])}, "
        f"{sql(meta['checked_by'])}, {sql(meta.get('status', 'published'))}, {meta['sort_order']}, {now}, "
        f"{sql(json.dumps(about, ensure_ascii=False) if about else None)}, {sql(meta.get('collection', 'general'))}, "
        f"{sql(json.dumps(meta['credit'], ensure_ascii=False) if meta.get('credit') else None)});",
    ]
    total = 0
    for ci, verses in enumerate(chapters, start=1):
        cid = f"{book_id}.{ci:02d}"
        lines.append(
            "INSERT INTO chapters (id, book_id, n, title) VALUES "
            f"({sql(cid)}, {sql(book_id)}, {ci}, {sql(json.dumps(meta['chapters'][ci - 1], ensure_ascii=False))});"
        )
        for vi, (kind, text) in enumerate(verses, start=1):
            vid = f"{cid}.{vi:03d}"
            meaning = meanings.get((ci - 1, vi - 1))
            lines.append(
                "INSERT INTO verses (id, book_id, chapter_id, n, kind, original, roman, meaning) VALUES "
                f"({sql(vid)}, {sql(book_id)}, {sql(cid)}, {vi}, {sql(kind or meta['kinds'][ci - 1])}, {sql(text)}, "
                f"{sql(roman(text))}, {sql(json.dumps(meaning, ensure_ascii=False) if meaning else None)});"
            )
            total += 1
    out = SERVER / f"{number}_book_{book_id.replace('-', '_')}.sql"
    out.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"{out.name}: {len(chapters)} chapters, {total} verses")


if __name__ == "__main__":
    main()
