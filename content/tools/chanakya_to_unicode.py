"""Walkman-Chanakya (as extracted by pdfplumber, MacRoman-style codepoints) -> Unicode Devanagari.

Usage as module:  from chanakya_to_unicode import convert
Usage as script:  python -I chanakya_to_unicode.py <pdf> <first_page> [last_page]   (prints decoded lines)

Model of the font:
  * most glyphs map to a Unicode string (full consonant, half consonant = C+virama, vowel sign ...)
  * U, Ô, § are right-hand stem/filler pieces with no phonetic value -> dropped
  * Ê is the vertical stem: after a half consonant it completes it (C+् + ा -> C), otherwise it is ा
  * Ù / ı are stem + e / ai strokes (ो / ौ); after a half consonant they give े / ै
  * Á (ि) is written BEFORE the consonant cluster -> moved after the cluster
  * ¸ (reph) is written AFTER the syllable -> moved before the cluster
  * U+F8FF is a zero-width e-matra that follows its consonant (े)
"""
import re
import sys
import unicodedata

I_MARK = '\x01'
REPH = '\x02'

# multi-character keys first (longest match wins)
TABLE = {
    # --- multi-glyph sequences ---
    'ß¸': 'ई', 'ß¢¸': 'ईं', 'ß¥¸': 'ईं', 'ßZ': 'ईं',
    'ˆÎÊ': 'ृह्ण', 'ÏÍÃ': 'ूर्ति',
    '∞Ò': 'ऐ',
    # --- vowels ---
    '•': 'अ', 'ß': 'इ', '©': 'उ', '™': 'ऊ', '´': 'ऋ', '∞': 'ए',
    # --- consonants (full) ---
    '∑': 'क', 'π': 'ख', 'ª': 'ग', 'É': 'घ्', 'ø': 'च', '¿': 'छ', '¡': 'ज',
    '≈': 'ट', '∆': 'ठ', '«': 'ड', 'Ã': 'त', 'Õ': 'थ', 'Œ': 'द', 'º': 'द', 'œ': 'ध',
    'Ÿ': 'न', '¬': 'प', '’': 'ब', '÷': 'भ', '◊': 'म', 'ÿ': 'य', '⁄': 'र',
    '‹': 'ल', 'ﬂ': 'व', '·': 'ष', '‚': 'स', '„': 'ह', 'o': 'श',
    # --- half consonants / conjunct pieces ---
    'à': 'त्', 'ã': 'न्', 'å': 'प्', 'ê': 'म्', 'ë': 'च्', 'á': 'ण्', '‡': 'श्',
    'S': 'स्', 'c': 'ष्', '√': 'व्', 'À': 'ल्', 'ü': 'श्र्', 'ò': 'त्र्', 'ô': 'ज्ञ्',
    'ˇ': 'क्ष्', 'û': 'त्त्',
    'ä': 'ध्', 'Ä': 'क्', 'Ç': 'ग्', 'è': 'भ्', 'Ü': 'ञ्', '¤': 'झ्', 'â': 'थ्', 'é': 'ब्',
    'Å': 'ख्', 'ì': 'च्च्', '±': 'ह्', 'ƒ': 'य्', 'r': 'ह्म्', 'ˆ': 'ह्ण्',
    'Ö': 'ज्', '»': 'फ', '…': 'ढ', 'æ': 'ङ',
    'l': 'द्य', 'X': 'ङ्ग', 'N': 'हृ', 'O': 'ह्र', 'j': 'द्भ', 'd': 'स्र', 's': 'ह्य', 'g': 'द्द',
    'W': 'ङ्ख', 'V': 'ङ्क', 'k': 'द्म', '^': 'ट्ट', 'u': 'ह्व', 'Y': 'ङ्घ', 't': 'ह्ल',
    '_': 'ट्ठ', 'a': 'ड्ड', '˛': '्र', '∏': '़', 'Ì': '\x03', 'Ï': '\x03',
    'Q': 'क्त', 'h': 'द्ध', 'm': 'द्व', 'K': '्य', '˝': '्र',
    'L': 'रु', 'M': 'रू',
    # --- vowel signs ---
    'Ê': 'ा', 'Ë': 'ी', 'È': 'ु', 'Í': 'ू', 'Î': 'ृ', 'Ò': 'ै', 'Ù': 'ो', 'ı': 'ौ',
    '\uf8ff': 'े', 'Á': I_MARK,
    # --- marks ---
    '¢': 'ं', '¥': 'ं', '°': 'ँ', '—': 'ः', '˜': '्', '¸': REPH, 'Z': REPH + 'ं',
    '˘': 'ऽ', '˙': 'ॐ',
    # --- punctuation ---
    '–': '।', 'H': '॥', 'ó': '—', ' ': ' ', ',': ',', '-': '-', '!': '!', '?': '?',
    '(': '(', ')': ')', '“': '‘', '”': '’', ';': ';', '.': '.', ':': ':', '[': '[', ']': ']',
    # --- digits (rendered as Devanagari numerals) ---
    '0': '०', '1': '१', '2': '२', '3': '३', '4': '४', '5': '५', '6': '६', '7': '७', '8': '८', '9': '९',
    # --- fillers ---
    'U': '', 'Ô': '', '§': '', '*': '',
}
STREAM_ORDER = True
MAXKEY = max(len(k) for k in TABLE)

CONS = set(chr(c) for c in range(0x915, 0x93a)) | set('क़ख़ग़ज़ड़ढ़फ़य़ऱ')
CONS_CLS = ''.join(sorted(CONS))
MATRAS = set('ािीुूृॄेैोौंँः़')


def tokenize(raw, unknown):
    out = []
    i = 0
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


def _cluster_end(s, j):
    """s[j] is start of a consonant cluster; return index after the cluster."""
    n = len(s)
    if j >= n or s[j] not in CONS:
        return j
    k = j + 1
    while k < n:
        if s[k] == '़':
            k += 1
        elif s[k] == '्' and k + 1 < n and s[k + 1] in CONS:
            k += 2
        else:
            break
    return k


def _cluster_start(s, j):
    """s[j] is a consonant; extend backwards over C्  prefixes."""
    while j >= 2 and s[j - 1] == '्' and s[j - 2] in CONS:
        j -= 2
    return j


def reorder(s):
    s = s.replace(REPH + REPH, REPH).replace('ेे', 'े').replace('ृृ', 'ॄ')
    # reph / bindu typed between a half consonant and its completing stem
    s = s.replace('्' + REPH + 'ा', '्ा' + REPH).replace('्ंा', 'ं')
    # half consonant + stem pieces
    s = s.replace('्ा', '').replace('्ो', 'े').replace('्ौ', 'ै')
    # ि + reph prefix glyph (र्...ि)
    while '\x03' in s:
        i = s.index('\x03')
        j = i + 1
        k = _cluster_end(s, j)
        s = s[:i] + 'र्' + s[j:k] + 'ि' + s[k:]
    # move ि after cluster
    while I_MARK in s:
        i = s.index(I_MARK)
        j = i + 1
        bindu = ''
        if j < len(s) and s[j] in 'ंँ':
            bindu = s[j]
            s = s[:j] + s[j + 1:]
        # bindu typed inside the cluster (C्ंC) belongs to the ि-syllable
        m = re.match('(?:[%s]्)+([ंँ])[%s]' % (CONS_CLS, CONS_CLS), s[j:])
        if m:
            bindu = m.group(1)
            s = s[:j + m.start(1)] + s[j + m.end(1):]
        k = _cluster_end(s, j)
        if bindu:
            s = s[:k] + bindu + s[k:]
        if k == j:            # nothing to attach to; just drop the mark into place
            s = s[:i] + 'ि' + s[i + 1:]
            continue
        s = s[:i] + s[j:k] + 'ि' + s[k:]
    # reph: move before preceding cluster
    while REPH in s:
        i = s.index(REPH)
        j = i - 1
        while j >= 0 and s[j] in MATRAS:
            j -= 1
        if j >= 0 and s[j] in CONS:
            st = _cluster_start(s, j)
            s = s[:st] + 'र्' + s[st:i] + s[i + 1:]
        else:
            s = s[:i] + 'र्' + s[i + 1:]
    # bindu written after a half consonant / before a subscript ra
    s = re.sub('((?:[%s]्)+)ं' % ''.join(sorted(CONS)), r'ं\1', s)
    s = s.replace('ं्र', '्रं')
    s = re.sub('([ािीुूृेैोौंँ]+)्र', r'्र\1', s)      # subscript ra typed after the vowel sign
    s = re.sub('([ंँ])([ुूृ])', r'\2\1', s)
    # vowel combinations
    for a, b in (('अा', 'आ'), ('आे', 'ओ'), ('आै', 'औ'), ('अो', 'ओ'), ('अौ', 'औ'), ('एै', 'ऐ'), ('एे', 'ऐ'),
                 ('ाे', 'ो'), ('ाै', 'ौ'), ('ेा', 'ो'), ('ैा', 'ौ'), ('््', '्')):
        s = s.replace(a, b)
    s = s.replace('अा', 'आ')
    s = s.replace('ड्.', 'ङ्')          # ङ is set as ड + virama + dot
    return unicodedata.normalize('NFC', s)


def convert(raw, unknown=None):
    if unknown is None:
        unknown = []
    return reorder(tokenize(raw, unknown))


def page_lines(page, tol=0.35):
    """Group pdfplumber chars of a page into lines; returns list of (top, x0, font_kind, raw, chars)."""
    cs = [c for c in page.chars if 'Chanakya' in c['fontname'] and tuple(c['non_stroking_color'] or (0,)) != (1.0,)]
    for n, c in enumerate(cs):
        c['_n'] = n
    cs.sort(key=lambda c: (round(c['top'], 1), c['x0']))
    lines = []
    for c in cs:
        if lines and abs(c['top'] - lines[-1][0]) <= tol * c['size']:
            lines[-1][1].append(c)
        else:
            lines.append([c['top'], [c]])
    res = []
    for top, chs in lines:
        chs.sort(key=lambda c: c['_n'] if STREAM_ORDER else c['x0'])
        res.append((top, chs))
    return res


if __name__ == '__main__':
    import pdfplumber
    sys.stdout.reconfigure(encoding='utf-8')
    pdf = pdfplumber.open(sys.argv[1])
    a = int(sys.argv[2]); b = int(sys.argv[3]) if len(sys.argv) > 3 else a
    unk = []
    for p in range(a, b + 1):
        print('=== page', p)
        for top, chs in page_lines(pdf.pages[p - 1]):
            bold = sum('Bold' in c['fontname'] for c in chs) > len(chs) / 2
            print(('B ' if bold else '  ') + convert(''.join(c['text'] for c in chs), unk))
    if unk:
        print('UNKNOWN:', sorted(set(unk)))
