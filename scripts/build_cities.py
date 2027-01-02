#!/usr/bin/env python3
"""يحوّل ملف GeoNames (cities500.txt) من stdin إلى ملف صغير للتطبيق.
الأعمدة الناتجة (مفصولة بـ tab):
مفتاح البحث المطبَّع، الاسم اللاتيني، الاسم العربي، رمز الدولة، خط العرض، خط الطول، المنطقة الزمنية، السكان
مرتّبة من الأكبر سكانًا للأصغر."""
import re
import sys

AR = re.compile(r'[؀-ۿ]')
# حروف فارسية/أردية: الاسم الذي فيها ليس عربيًا
NON_AR = re.compile(r'[پچژگکیۀےںہٹڈڑۃۓ]')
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
        elif 'ً' <= ch <= 'ْ' or ch == 'ـ':
            continue
        else:
            out.append(ch)
    words = []
    for w in ''.join(out).split():
        if w.startswith('ال') and len(w) > 3:
            w = w[2:]
        words.append(w)
    return ' '.join(words).strip()


def clean(s):
    return s.replace('\t', ' ').replace('\n', ' ').strip()


def pick_arabic(cands):
    """يختار الاسم العربي الأنسب للعرض من الأسماء البديلة (بدل أقصر اسم، الذي كان يختار أحيانًا الفارسي)."""
    pure = [c for c in cands if not NON_AR.search(c) and not re.search(r'[A-Za-z0-9]', c)]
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
    try:
        ar = pick_arabic(cands)
    except Exception:
        ar = ''
    name = clean(name)
    # كل الأسماء (اللاتيني + كل الأسماء العربية) في مفتاح البحث
    keys = [norm(name), norm(p[1])] + sorted({norm(a) for a in cands})
    seen = []
    for k in keys:
        if k and k not in seen:
            seen.append(k)
    key = ' '.join(seen)
    rows.append((pop, key, name, ar, p[8], '%.4f' % lat, '%.4f' % lng, tz))

rows.sort(key=lambda r: -r[0])
out = sys.stdout
for pop, key, name, ar, cc, lat, lng, tz in rows:
    out.write('\t'.join([key, name, ar, cc, lat, lng, tz, str(pop)]) + '\n')
