#!/usr/bin/env python3
"""يحوّل ملف GeoNames (cities500.txt) من stdin إلى ملف صغير للتطبيق.
الأعمدة الناتجة (مفصولة بـ tab):
مفتاح البحث المطبَّع، الاسم اللاتيني، الاسم العربي، رمز الدولة، خط العرض، خط الطول، المنطقة الزمنية، السكان
مرتّبة من الأكبر سكانًا للأصغر."""
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from extra_places import AR_NAMES, EXTRA_ROWS

AR = re.compile(r'[؀-ۿ]')
# حروف فارسية/أردية: الاسم الذي فيها ليس عربيًا
# الاسم العربي السليم: حروف عربية أساسية وتشكيل ومسافات فقط (يستبعد الفارسي والأردي والكردي والأويغوري)
PURE_AR = re.compile(r'^[\u0621-\u063A\u0641-\u0652 \-]+$')
EMPH = set('طصضظقعحخذث')


def norm(s):
    """نفس تطبيع التطبيق (CityDb.norm): حروف صغيرة، توحيد الألف والياء والتاء المربوطة، حذف التشكيل،
    وحذف «ال» من أول كل كلمة عربية حتى يتطابق «الرياض» و«رياض»."""
    out = []
    for ch in s.lower():
        if ch in 'أإآٱ':
            out.append('ا')
        elif ch == 'ى':
            out.append('ي')
        elif ch == 'ة':
            out.append('ه')
        elif 'ً' <= ch <= 'ْ' or ch in 'ـ\u200e\u200f':
            continue
        else:
            out.append(ch)
    words = []
    for w in ''.join(out).split():
        if w.startswith('ال') and len(w) > 3:
            w = w[2:]
        # al khobar = khobar ، al-batin = batin
        if w == 'al':
            continue
        if w.startswith('al-') and len(w) > 4:
            w = w[3:]
        words.append(w)
    return ' '.join(words).strip()


def clean(s):
    return s.replace('\t', ' ').replace('\n', ' ').strip()


def pick_arabic(cands):
    """يختار الاسم العربي الأنسب للعرض من الأسماء البديلة (بدل أقصر اسم، الذي كان يختار أحيانًا الفارسي)."""
    pure = [c for c in cands if PURE_AR.match(c) and not re.search(r'(.)\1\1', c)]
    if not pure:
        return ''
    shortest = min(len(c) for c in pure)
    ok = [c for c in pure if len(c) <= shortest * 1.8 + 2 and len(c.split()) <= 4]
    if not ok:
        ok = pure

    def score(c):
        words = c.split()
        return (
            1 if any(w.startswith('ال') for w in words) else 0,
            1 if c.endswith('ة') else 0,
            sum(1 for ch in c if ch in EMPH),
            len(c),
        )
    return max(ok, key=score)


# الأسماء العربية الرسمية من GeoNames (alternateNames بلغة ar) إن وُجد الملف
OFFICIAL = {}
if len(sys.argv) > 1:
    with open(sys.argv[1], encoding='utf8') as f:
        for ln in f:
            q = ln.rstrip('\n').split('\t')
            if len(q) < 8 or q[2] != 'ar' or not q[3]:
                continue
            if q[6] == '1' or q[7] == '1':  # عامي أو تاريخي
                continue
            nm = clean(q[3])
            if not PURE_AR.match(nm):
                continue
            # الأولوية: المفضّل، ثم المختصر، ثم غيره
            rank = 2 if q[4] == '1' else (1 if q[5] == '1' else 0)
            old = OFFICIAL.get(q[1])
            if old is None or rank > old[0]:
                OFFICIAL[q[1]] = (rank, nm)

rows = []
for line in sys.stdin:
    p = line.rstrip('\n').split('\t')
    if len(p) < 18:
        continue
    name = p[2] or p[1]
    tz = p[17]
    if not tz or not name:
        continue
    try:
        lat = float(p[4])
        lng = float(p[5])
        pop = int(p[14] or 0)
    except ValueError:
        continue
    cands = [clean(a) for a in p[3].split(',') if AR.search(a)]
    off = OFFICIAL.get(p[0])
    if off:
        ar = off[1]
        cands.append(ar)
    else:
        try:
            ar = pick_arabic(cands)
        except Exception:
            ar = ''
    name = clean(name)
    extra = AR_NAMES.get((p[8], name)) or AR_NAMES.get((p[8], clean(p[1])))
    if extra:
        if not ar:
            ar = extra[0]
        cands = cands + [extra[0]] + list(extra[1])
    # كل الأسماء (اللاتيني + كل الأسماء العربية) في مفتاح البحث
    keys = [norm(name), norm(p[1])] + sorted({norm(a) for a in cands})
    seen = []
    for k in keys:
        if k and k not in seen:
            seen.append(k)
    key = ' '.join(seen)
    rows.append((pop, key, name, ar, p[8], '%.4f' % lat, '%.4f' % lng, tz))

for en, ar, cc, lat, lng, tz, pop, more in EXTRA_ROWS:
    keys = [norm(en), norm(ar)] + [norm(m) for m in more]
    rows.append((pop, ' '.join(k for k in keys if k), en, ar, cc, '%.4f' % lat, '%.4f' % lng, tz))

rows.sort(key=lambda r: -r[0])
out = sys.stdout
for pop, key, name, ar, cc, lat, lng, tz in rows:
    out.write('\t'.join([key, name, ar, cc, lat, lng, tz, str(pop)]) + '\n')
