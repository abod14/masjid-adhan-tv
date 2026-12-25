#!/usr/bin/env python3
"""يحوّل ملف GeoNames (cities500.txt) من stdin إلى ملف صغير للتطبيق.
الأعمدة الناتجة (مفصولة بـ tab):
مفتاح البحث المطبَّع، الاسم اللاتيني، الاسم العربي، رمز الدولة، خط العرض، خط الطول، المنطقة الزمنية، السكان
مرتّبة من الأكبر سكانًا للأصغر."""
import re
import sys

AR = re.compile(r'[؀-ۿ]')


def norm(s):
    """نفس تطبيع التطبيق (CityDb.norm): حروف صغيرة، توحيد الألف والياء والتاء المربوطة، حذف التشكيل."""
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
    return ''.join(out).strip()


def clean(s):
    return s.replace('\t', ' ').replace('\n', ' ')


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
    ar = ''
    cands = [a for a in p[3].split(',') if AR.search(a)]
    if cands:
        ar = min(cands, key=len)
    name = clean(name)
    ar = clean(ar)
    # كل الأسماء العربية في مفتاح البحث (مانشستر / منشستر ...) حتى لا تضيع مدينة كُتب اسمها بطريقة أخرى
    keys = [norm(name)] + sorted({norm(clean(a)) for a in cands})
    key = ' '.join(k for k in keys if k)
    rows.append((pop, key, name, ar, p[8], '%.4f' % lat, '%.4f' % lng, tz))

rows.sort(key=lambda r: -r[0])
out = sys.stdout
for pop, key, name, ar, cc, lat, lng, tz in rows:
    out.write('\t'.join([key, name, ar, cc, lat, lng, tz, str(pop)]) + '\n')
