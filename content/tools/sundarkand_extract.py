"""Gita Press Sundarkand (code 1349, सचित्र सटीक मोटा टाइप) PDF -> book text files for build_books.py.

Usage:  python -I content/tools/sundarkand_extract.py <pdf> [--dump]
Writes: content/books/sundarkand.txt and content/books/sundarkand.hi-translation.txt

Bold Chanakya lines = original text (mool), regular lines = Gita Press Hindi translation.
Uses chanakya_to_unicode.py read-only; the extra glyphs this PDF needs are in EXTRA below.
Dropped: cover/imprint/preface pages (1-4), running heads and page numbers (top < 5 pt),
title/invocation lines, and the Hanuman Chalisa (pages 120-124, a separate book in the app).
"""
import pathlib
import re
import sys

HERE = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import chanakya_to_unicode as c2u  # noqa: E402  (read-only use)

BOOKS = HERE.parent / "books"

# Glyphs used by this PDF that the shared table does not have.
EXTRA = {
    'D': 'ष्ठ', 'C': 'ष्ट', 'Û': 'न्न्', '@': 'ञ्च', 'p': 'श्च', 'E': 'श्व', '%': 'त्न',
    'A': '्न', 'T': 'ञ्ज', '‰': 'ु', 'î': 'ज्ज्', '®': c2u.I_MARK + 'ं', 'Ñ': 'ल्ल',
    'F': 'स्न', 'q': 'ह्न', '#': 'प्त', 'e': 'द्ग', 'P': 'क्क',
}
TABLE = dict(c2u.TABLE, **EXTRA)
MAXKEY = max(len(k) for k in TABLE)
NO_SPACE_BEFORE = set(' –H,;.!?)' '¸Z¢¥°ÊËÈÍÎÒÙı\uf8ff§UÔ˜—ó')
NO_SPACE_AFTER = set(' H—ó(')


def tokenize(raw, unknown):
    out, i = [], 0
    while i < len(raw):
        for n in range(MAXKEY, 0, -1):
            k = raw[i:i + n]
            if k in TABLE:
                out.append(TABLE[k])
                i += n
                break
        else:
            unknown.append(raw[i])
            out.append('\u25a1')
            i += 1
    return ''.join(out)


def convert(raw, unknown):
    s = c2u.reorder(tokenize(raw, unknown))
    s = re.sub('([ंँ])([ािीुूृेैो])', r'\2\1', s)  # bindu typed before the vowel sign
    s = s.replace('ंं', 'ं').replace('ैै', 'ै')
    s = re.sub('([ेैोौएऐओऔ][ंँ]?)े', r'\1', s)    # stray second e-matra glyph
    s = s.replace('ण्ी', 'णी')
    s = re.sub(' +', ' ', s).strip()
    s = re.sub(' ([।॥,])', r'\1', s)
    s = re.sub('^॥ ', '॥', s)
    s = re.sub('॥ ([०-९])', r'॥\1', s)
    return s


def join(ls):
    """Running text from printed lines; a line ending in a hyphen or dash runs on without a space."""
    out = ''
    for t in ls:
        out += t if not out or out.endswith(('-', '—')) else ' ' + t
    return out


def lines(pdf, unknown):
    """[(page, top, size, x0, bold, text)] for content lines."""
    res = []
    for pn, page in enumerate(pdf.pages, 1):
        for top, chs in c2u.page_lines(page):
            if top < 5:                      # running head + page number
                continue
            raw, prev, right = [], None, None
            for c in chs:                    # words set apart by position only (no space glyph)
                if (prev is not None and c['x0'] - right > 2.5 and prev['text'] not in NO_SPACE_AFTER
                        and c['text'] not in NO_SPACE_BEFORE and not c['text'].isdigit()):
                    raw.append(' ')
                raw.append(c['text'])
                prev, right = c, max(c['x1'], right or c['x1'])
            bold = sum('Bold' in c['fontname'] for c in chs) > len(chs) / 2
            text = convert(''.join(raw), unknown)
            if text:
                res.append((pn, top, chs[0]['size'], chs[0]['x0'], bold, text))
    return res


ENDNUM = re.compile(r'॥\s*[०-९]+(?: \((?:क|ख)\))?\s*॥$')
LABEL = re.compile(r'^[\[(](दोहा|सोरठा|छन्द|छंद)\s*([०-९]*)\s*(\((?:क|ख)\))?[\])]$')


class Book:
    def __init__(self):
        self.sections = []          # [title, [(kind, [lines])], [(marker, text)]]

    def section(self, title):
        self.sections.append([title, [], []])

    def verse(self, kind, ls):
        self.sections[-1][1].append((kind, list(ls)))
        return len(self.sections[-1][1])

    def meaning(self, nums, text):
        a, z = min(nums), max(nums)
        self.sections[-1][2].append(('[%d]' % a if a == z else '[%d-%d]' % (a, z), text))


def front(book, L):
    """Pages 5-11: Janakinath aarti, parayan-vidhi, Kishkindha doha 29-30 (mool only)."""
    # aarti
    book.section('श्रीजानकीनाथजीकी आरती')
    buf = []
    for pn, top, size, x0, bold, t in [l for l in L if l[0] == 5]:
        if size >= 20:
            continue
        buf.append(t)
        if t.endswith('॥'):
            book.verse('chhand', buf)
            buf = []
    assert not buf
    # parayan-vidhi
    book.section('पारायण-विधि')
    kind, buf, para, last = 'shloka', [], [], None
    for pn, top, size, x0, bold, t in [l for l in L if 6 <= l[0] <= 9]:
        if t == '॥श्रीहरिः॥' or size >= 20:
            continue
        if not bold and x0 < 25:             # instruction paragraph
            para.append(t)
            continue
        if para:
            book.verse('prose', [join(para)])
            para = []
        if t.startswith('अथ ') and x0 > 50:  # boxed heading
            if buf:                          # viniyoga ends with । not ॥
                book.verse('shloka', buf)
                buf = []
            book.verse('prose', [t])
            if 'करन्यास' in t:
                kind = 'chaupai'
            last = None
        elif t.startswith('इत'):             # इति ... / इत्यावाहनम्: closing instruction
            if bold:
                if buf:                      # aachaman mantras end with ।
                    book.verse('shloka', buf)
                    buf = []
                buf, bkind = [t], 'prose'
            else:
                assert not buf, buf
                book.verse('prose', [t])
            last = None
        elif not bold:                       # mantra line under its verse
            assert last is not None and not buf, t
            book.sections[-1][1][last - 1][1].append(t)
        else:
            if not buf:
                bkind = kind
            buf.append(t)
            if t.endswith('॥'):
                last = book.verse(bkind, buf)
                buf = []
    assert not buf, buf
    # Kishkindha
    book.section('किष्किन्धाकाण्ड दोहा २९-३०')
    ks = [l for l in L if 10 <= l[0] <= 11]
    texts = [l[5] for l in ks]
    i = texts.index('॥ ॐ श्रीपरमात्मने नमः॥') if '॥ ॐ श्रीपरमात्मने नमः॥' in texts else texts.index('॥ॐ श्रीपरमात्मने नमः॥')
    rest = texts[i + 1:]
    book.verse('sortha', rest[0:2])
    assert rest[2] == 'किष्किन्धाकाण्ड' and rest[3] == '(दोहा २९)', rest[2:4]
    book.verse('doha', rest[4:6])
    buf, kind = [], 'chaupai'
    for t in rest[6:]:
        m = LABEL.match(t)
        if m:
            assert not buf
            kind = {'दोहा': 'doha', 'सोरठा': 'sortha'}.get(m.group(1), 'chhand')
            continue
        buf.append(t)
        if (kind == 'chaupai' and ENDNUM.search(t)) or (kind != 'chaupai' and t.endswith('॥')
                                                         and (kind != 'chhand' or len(buf) == 4)):
            book.verse(kind, buf)
            buf = []
    assert not buf, buf


def sundarkand(book, L):
    """Pages 12-119: mangalacharan shlokas, doha groups 1-60, closing colophon."""
    body = [l for l in L if 12 <= l[0] <= 119]
    start = next(i for i, l in enumerate(body) if l[5] == 'श्लोक')
    body = body[start + 1:]
    book.section('मंगलाचरण')
    group_has_doha = False
    title_pending = None                     # index of a section whose title is not known yet
    kind = 'shloka'                          # kind of the next bold block
    vbuf, tbuf, pending = [], [], []

    def flush_meaning():
        nonlocal tbuf, pending
        if tbuf:
            assert pending, tbuf
            book.meaning(pending, join(tbuf))
            tbuf, pending = [], []

    def new_group():
        nonlocal group_has_doha, title_pending
        book.section(None)
        title_pending = len(book.sections) - 1
        group_has_doha = False

    for idx, (pn, top, size, x0, bold, t) in enumerate(body):
        if t.startswith('मासपारायण'):
            flush_meaning()
            assert not vbuf
            book.section('समापन')
            book.verse('prose', [t])
            break
        m = LABEL.match(t) if not bold else None
        if m:
            flush_meaning()
            assert not vbuf, vbuf
            k = {'दोहा': 'doha', 'सोरठा': 'sortha'}.get(m.group(1), 'chhand')
            if group_has_doha and k == 'chhand':
                new_group()
            kind = k
            if k in ('doha', 'sortha'):
                if not group_has_doha:
                    book.sections[title_pending][0] = '%s %s' % (m.group(1), m.group(2))
                group_has_doha = True
            continue
        if bold:
            flush_meaning()
            if kind == 'shloka' and size == 18:     # first chaupai after the opening shlokas
                kind = 'chaupai'
            if kind == 'chaupai' and not vbuf and (title_pending is None or group_has_doha):
                new_group()
            vbuf.append(t)
            nxt = body[idx + 1] if idx + 1 < len(body) else None
            done = (kind in ('chaupai', 'shloka') and ENDNUM.search(t)) or \
                   (kind not in ('chaupai', 'shloka') and (nxt is None or not nxt[4]))
            if done:
                pending.append(book.verse(kind, vbuf))
                vbuf = []
                if kind in ('doha', 'sortha', 'chhand'):
                    kind = 'chaupai'
        else:
            assert not vbuf, (pn, vbuf, t)
            tbuf.append(t)
            if t.endswith('॥'):
                flush_meaning()
    # closing colophon
    closing = [l for l in body if l[0] == 119 and l[1] > 380]
    col = [l[5] for l in closing if l[4]]
    tr = [l[5] for l in closing if not l[4]]
    assert len(col) == 1 and tr[-1] == '(सुन्दरकाण्ड समाप्त)', (col, tr)
    book.verse('shloka', col)
    book.meaning([2], join(tr[:-1]))
    book.verse('prose', [tr[-1]])


def back(book, L):
    """Pages 124-129: Hanumanashtak, Ramayan ji ki aarti, Hanuman ji ki aarti, Shri Ram stuti."""
    tail = [l for l in L if (l[0] == 124 and l[1] > 200) or 125 <= l[0] <= 129]
    buf = []
    for pn, top, size, x0, bold, t in tail:
        if size >= 20 and x0 > 40:           # piece title
            assert not buf, buf
            book.section(t)
            kind = 'chhand'
            continue
        if t == 'मत्तगयन्द छन्द':
            continue
        if t.startswith('॥') and not bold:   # ॥इति ...॥ / ॥ सियावर रामचन्द्रकी जय॥
            assert not buf, buf
            book.verse('prose', [t])
            continue
        if t.startswith('दो०—') or t.startswith('सो०—'):   # closing doha / sortha, label dropped
            assert not buf, buf
            buf, kind = [t[4:].strip()], ('doha' if t.startswith('दो०') else 'sortha')
            continue
        buf.append(t)
        title = book.sections[-1][0]
        if kind != 'chhand':
            end = len(buf) == 2
        elif title == 'संकटमोचन हनुमानाष्टक' or title == 'श्रीरामायणजीकी आरती':
            end = bool(ENDNUM.search(t))
        elif title == 'श्रीहनुमान्जीकी आरती':
            end = True                       # one printed line per stanza
        else:                                # Ram stuti: two lines per stanza
            end = t.endswith('॥')
        if end:
            book.verse(kind, buf)
            buf, kind = [], 'chhand'
    assert not buf, buf


HEAD = """# सुन्दरकाण्ड (श्रीरामचरितमानस, पञ्चम सोपान) — गोस्वामी तुलसीदास
# Source: Gita Press Gorakhpur, code 1349 (सचित्र, सटीक, मोटा टाइप), converted from the PDF's
# Walkman-Chanakya text layer by content/tools/sundarkand_extract.py.
# Order as printed: Janakinath aarti, parayan-vidhi, Kishkindha Kand doha 29-30, Sundarkand,
# Sankatmochan Hanumanashtak, aartis, Shri Ram stuti.
# Hanuman Chalisa (printed after Sundarkand) is left out: it is a separate book in the app.
"""


def write(book):
    v, t = [HEAD.rstrip('\n'), ''], ['# हिंदी अनुवाद: गीताप्रेस (सुन्दरकाण्ड सटीक, कोड 1349)', '']
    for title, verses, meanings in book.sections:
        assert title, 'section without title'
        v += ['## ' + title, '']
        t += ['## ' + title, '']
        for kind, ls in verses:
            v += ['@' + kind] + ls + ['']
        for mark, text in meanings:
            t += [mark, text, '']
    (BOOKS / 'sundarkand.txt').write_text('\n'.join(v), encoding='utf-8')
    (BOOKS / 'sundarkand.hi-translation.txt').write_text('\n'.join(t), encoding='utf-8')


def main():
    import pdfplumber
    sys.stdout.reconfigure(encoding='utf-8')
    pdf = pdfplumber.open(sys.argv[1])
    unknown = []
    L = [l for l in lines(pdf, unknown) if l[0] >= 5]
    if '--dump' in sys.argv:
        for l in L:
            print(l[0], 'B' if l[4] else ' ', '%.1f %.1f %.1f' % l[1:4], l[5])
        return
    book = Book()
    front(book, L)
    sundarkand(book, L)
    back(book, L)
    write(book)
    used = set(unknown)
    print('unmapped glyphs:', sorted(used) if used else 'none')
    for title, verses, meanings in book.sections:
        print('%-30s %3d verses %3d meanings' % (title, len(verses), len(meanings)))


if __name__ == '__main__':
    main()
