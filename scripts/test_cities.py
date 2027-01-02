#!/usr/bin/env python3
"""فحص سريع لقاعدة المدن في البناء: يطبع أول نتائج البحث لمدن معروفة."""
import gzip, sys
sys.path.insert(0, 'scripts')
from build_cities import norm
L = gzip.open(sys.argv[1], 'rt', encoding='utf8').read().split('\n')
for q in ['الرياض', 'رياض', 'riyadh', 'القاهرة', 'cairo', 'مانشستر', 'manchester', 'لوس انجلوس', 'los angeles', 'طرابلس', 'جدة', 'مكة', 'المدينة المنورة', 'دبي', 'الدوحة', 'لندن', 'باريس', 'اسطنبول', 'بغداد', 'دمشق', 'عمان', 'الخرطوم', 'ابها', 'خميس مشيط']:
    qq = norm(q); r = []
    for line in L:
        t = line.find('\t')
        if t > 0 and ((' ' + line[:t]).find(' ' + qq) >= 0):
            p = line.split('\t'); r.append(p[2] + '|' + p[1] + '|' + p[3] + '|' + p[7])
            if len(r) >= 4: break
    print(q, '=>', ' ; '.join(r))
