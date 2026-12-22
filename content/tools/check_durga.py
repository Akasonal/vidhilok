"""Validate durga-saptashati.txt / durga-saptashati.hi-translation.txt.

python -I check_durga.py [original.txt] [hi-translation.txt]
Checks: section titles identical & in same order in both files; per-chapter verse numbering
1..N with the book's mantra totals (700); every chapter verse covered by a translation marker;
no stray characters (only Devanagari + basic punctuation; ASCII only in '#' lines and [N] markers).
Exit code 1 on any failure.
"""
import os
import re
import sys

sys.stdout.reconfigure(encoding='utf-8')
HERE = os.path.dirname(os.path.abspath(__file__))
# The Gita Press Hindi translation is copyrighted: it is kept under reference/, not in content/books/.
ORIG = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, '..', 'books', 'durga-saptashati.txt')
TRANS = sys.argv[2] if len(sys.argv) > 2 else os.path.join(HERE, '..', '..', 'reference', 'durga-saptashati',
                                                           'durga-saptashati.hi-translation.txt')

CHAPTERS = ['प्रथमोऽध्यायः', 'द्वितीयोऽध्यायः', 'तृतीयोऽध्यायः', 'चतुर्थोऽध्यायः', 'पञ्चमोऽध्यायः',
            'षष्ठोऽध्यायः', 'सप्तमोऽध्यायः', 'अष्टमोऽध्यायः', 'नवमोऽध्यायः', 'दशमोऽध्यायः',
            'एकादशोऽध्यायः', 'द्वादशोऽध्यायः', 'त्रयोदशोऽध्यायः']
EXPECTED = [104, 69, 44, 42, 129, 24, 27, 63, 41, 32, 55, 41, 29]
DIG = str.maketrans('०१२३४५६७८९', '0123456789')
ALLOWED = re.compile(r'[\u0900-\u097F\u200c\u200d \-—–,;:!?‘’“”\'"().\[\]]')

errors = []


def sections(path):
    secs, cur = [], None
    with open(path, encoding='utf-8') as f:
        lines = f.read().split('\n')
    for n, line in enumerate(lines, 1):
        if line.startswith('## '):
            cur = {'title': line[3:].strip(), 'blocks': [], 'buf': []}
            secs.append(cur)
            continue
        if line.startswith('#'):
            continue
        if cur is None:
            if line.strip():
                errors.append(f'{os.path.basename(path)}:{n}: text before first section')
            continue
        if line.strip() == '':
            if cur['buf']:
                cur['blocks'].append(cur['buf'])
                cur['buf'] = []
        else:
            cur['buf'].append((n, line))
    for s in secs:
        if s['buf']:
            s['blocks'].append(s['buf'])
    return secs


def chars_check(path, is_trans):
    with open(path, encoding='utf-8') as f:
        for n, line in enumerate(f.read().split('\n'), 1):
            if line.startswith('#'):
                continue
            if is_trans and re.fullmatch(r'\[(\d+(-\d+)?|-)\]', line):
                continue
            bad = [c for c in line if not ALLOWED.match(c)]
            if bad:
                errors.append(f'{os.path.basename(path)}:{n}: unexpected chars {sorted(set(bad))!r}')


O = sections(ORIG)
T = sections(TRANS)
chars_check(ORIG, False)
chars_check(TRANS, True)

if [s['title'] for s in O] != [s['title'] for s in T]:
    errors.append('section titles differ between the two files')
print(f'sections: original {len(O)}, translation {len(T)}')

total = 0
for ch, exp in zip(CHAPTERS, EXPECTED):
    so = [s for s in O if s['title'].split(' — ')[0] == ch]
    st = [s for s in T if s['title'].split(' — ')[0] == ch]
    if len(so) != 1 or len(st) != 1:
        errors.append(f'{ch}: section missing or duplicated')
        continue
    nums = []
    started = False                       # count from the first speaker line (ध्यान/विनियोग precede it)
    for b in so[0]['blocks']:
        first = b[0][1]
        text = ' '.join(x[1] for x in b)
        if not started:
            started = bool(re.search('(?:उ|ु|ो)वाच|ऊचुः|ूचुः', text))
            if not started:
                continue
        m = re.search(r'॥([०-९]+)॥\s*$', b[-1][1])
        if first.startswith('इति श्री') or first.startswith('॥ इति'):
            continue                      # colophon carries the chapter number
        if m:
            nums.append(int(m.group(1).translate(DIG)))
    if nums != list(range(1, exp + 1)):
        missing = sorted(set(range(1, exp + 1)) - set(nums))
        extra = [n for n in nums if n > exp]
        dup = sorted({n for n in nums if nums.count(n) > 1})
        errors.append(f'{ch}: numbering not 1..{exp} (got {len(nums)}; missing {missing[:15]} extra {extra[:5]} dup {dup[:10]})')
    covered = set()
    for b in st[0]['blocks']:
        if b[0][1] == '[-]':
            continue
        m = re.fullmatch(r'\[(\d+)(?:-(\d+))?\]', b[0][1])
        if not m:
            errors.append(f'translation {ch}: block at line {b[0][0]} has no [N] marker')
            continue
        if len(b) < 2:
            errors.append(f'translation {ch}: empty block at line {b[0][0]}')
        a = int(m.group(1)); z = int(m.group(2) or a)
        covered.update(range(a, z + 1))
    miss = sorted(set(range(1, exp + 1)) - covered)
    if miss:
        errors.append(f'translation {ch}: verses without translation marker {miss[:20]}')
    total += len(nums)
    print(f'{ch:18s} verses {len(nums):4d} / {exp:4d}  translation-covered {len(set(range(1, exp + 1)) & covered):4d}')

print('total chapter verses', total, '/ 700')
for s in T:
    for b in s['blocks']:
        if not re.fullmatch(r'\[(\d+(-\d+)?|-)\]', b[0][1]):
            errors.append(f'translation line {b[0][0]}: block does not start with a [N] marker')
for e in errors:
    print('ERROR', e)
print('OK' if not errors else f'{len(errors)} problem(s)')
sys.exit(1 if errors else 0)
