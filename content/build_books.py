"""Turns book text files in content/books/ into a D1 migration for the content database.

Usage:  python content/build_books.py hanuman-chalisa 0003
Writes: server/migrations/content/<NNNN>_book_<id>.sql
Also reads books/<id>.about.<lang>.md (mai, hi, en) if present.

File format (see books/hanuman-chalisa.txt):
  '# ...'        comment lines (title, source)
  '## <title>'   starts a chapter (section)
  blank line     separates verses; a verse is one or more lines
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
        "status": "draft",  # not shown in the app until the wording is cleared and checked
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


def parse(path: pathlib.Path):
    chapters, verse = [], []
    for line in path.read_text(encoding="utf-8").splitlines() + [""]:
        line = line.strip()
        if line.startswith("## "):
            chapters.append([])
        elif line.startswith("#"):
            continue
        elif not line:
            if verse:
                chapters[-1].append("\n".join(verse))
                verse = []
        else:
            verse.append(line)
    return chapters


def main():
    book_id, number = sys.argv[1], sys.argv[2]
    meta = BOOKS[book_id]
    chapters = parse(ROOT / "books" / f"{book_id}.txt")
    assert len(chapters) == len(meta["chapters"]), "chapter count does not match BOOKS entry"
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
        "INSERT INTO books (id, title, source, checked_by, status, sort_order, updated_at, about) VALUES "
        f"({sql(book_id)}, {sql(json.dumps(meta['title'], ensure_ascii=False))}, {sql(meta['source'])}, "
        f"{sql(meta['checked_by'])}, {sql(meta.get('status', 'published'))}, {meta['sort_order']}, {now}, "
        f"{sql(json.dumps(about, ensure_ascii=False) if about else None)});",
    ]
    total = 0
    for ci, verses in enumerate(chapters, start=1):
        cid = f"{book_id}.{ci:02d}"
        lines.append(
            "INSERT INTO chapters (id, book_id, n, title) VALUES "
            f"({sql(cid)}, {sql(book_id)}, {ci}, {sql(json.dumps(meta['chapters'][ci - 1], ensure_ascii=False))});"
        )
        for vi, text in enumerate(verses, start=1):
            vid = f"{cid}.{vi:03d}"
            lines.append(
                "INSERT INTO verses (id, book_id, chapter_id, n, kind, original, roman) VALUES "
                f"({sql(vid)}, {sql(book_id)}, {sql(cid)}, {vi}, {sql(meta['kinds'][ci - 1])}, {sql(text)}, {sql(roman(text))});"
            )
            total += 1
    out = SERVER / f"{number}_book_{book_id.replace('-', '_')}.sql"
    out.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"{out.name}: {len(chapters)} chapters, {total} verses")


if __name__ == "__main__":
    main()
