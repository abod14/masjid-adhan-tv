#!/usr/bin/env python3
"""فحص سريع لقاعدة المدن في البناء: يطبع أول نتائج البحث لمدن معروفة."""
import gzip, sys

def norm(s):
    out = []
    for ch in s.lower():
        if ch in 'أإآٱ': out.append('ا')
        elif ch == 'ى': out.append('ي')
        elif ch == 'ة': out.append('ه')
        elif 'ً' <= ch <= 'ْ' or ch in 'ـ\u200e\u200f': continue
        else: out.append(ch)
    return ' '.join(w[2:] if w.startswith('ال') and len(w) > 3 else w for w in ''.join(out).split())
L = gzip.open(sys.argv[1], 'rt', encoding='utf8').read().split('\n')
for q in ['الرياض', 'رياض', 'riyadh', 'القاهرة', 'cairo', 'مانشستر', 'manchester', 'لوس انجلوس', 'los angeles', 'طرابلس', 'جدة', 'مكة', 'المدينة المنورة', 'دبي', 'الدوحة', 'لندن', 'باريس', 'اسطنبول', 'بغداد', 'دمشق', 'عمان', 'الخرطوم', 'ابها', 'خميس مشيط', 'حفر الباطن', 'القنفذة', 'محايل عسير', 'رفحاء', 'شرورة', 'وادي الدواسر', 'الأحساء', 'رابغ', 'الخفجي', 'عفيف', 'الدوادمي', 'الليث', 'أبو عريش']:
    qq = norm(q); r = []
    for line in L:
        t = line.find('\t')
        if t > 0 and ((' ' + line[:t]).find(' ' + qq) >= 0):
            p = line.split('\t'); r.append(p[2] + '|' + p[1] + '|' + p[3] + '|' + p[7])
            if len(r) >= 4: break
    print(q, '=>', ' ; '.join(r))
