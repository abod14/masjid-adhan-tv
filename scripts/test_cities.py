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
    ws = []
    for w in ''.join(out).split():
        if w.startswith('ال') and len(w) > 3: w = w[2:]
        if w == 'al': continue
        if w.startswith('al-') and len(w) > 4: w = w[3:]
        ws.append(w)
    return ' '.join(ws)
L = gzip.open(sys.argv[1], 'rt', encoding='utf8').read().split('\n')
def full(s):
    o=[]
    for ch in s.lower():
        if ch in 'أإآٱ': o.append('ا')
        elif ch == 'ى': o.append('ي')
        elif ch == 'ة': o.append('ه')
        elif 'ً' <= ch <= 'ْ' or ch in 'ـ\u200e\u200f': continue
        else: o.append(ch)
    return ' '.join(''.join(o).split())
for q in ['الرياض', 'رياض', 'riyadh', 'القاهرة', 'cairo', 'مانشستر', 'manchester', 'لوس انجلوس', 'los angeles', 'طرابلس', 'جدة', 'مكة', 'المدينة المنورة', 'دبي', 'الدوحة', 'لندن', 'باريس', 'اسطنبول', 'بغداد', 'دمشق', 'عمان', 'الخرطوم', 'ابها', 'خميس مشيط', 'حفر الباطن', 'القنفذة', 'محايل عسير', 'رفحاء', 'شرورة', 'وادي الدواسر', 'الأحساء', 'رابغ', 'الخفجي', 'عفيف', 'الدوادمي', 'الليث', 'أبو عريش', 'المدينة', 'al khobar', 'أضم', 'الكامل', 'العديد', 'mecca', 'al ahsa', 'بلقرن', 'سبت العلاية', 'الرين', 'قلوة', 'العرضيات', 'ثار', 'هروب', 'رين']:
    qq = norm(q); top = []; ex = []; st = []
    for line in L:
        t = line.find('\t')
        if t <= 0: continue
        k = ' ' + line[:t] + ' '
        pp = line.split('\t')
        if norm(pp[2]) == qq or norm(pp[1]) == qq: top.append(line)
        elif (' ' + qq + ' ') in k: ex.append(line)
        elif (' ' + qq) in k and len(st) < 4: st.append(line)
    r = [ (lambda p: p[2] + '|' + p[1] + '|' + p[3] + '|' + p[7])(l.split('\t')) for l in (sorted(top + ex, key=lambda l: -(int(l.split('\t')[7] or 0) * ((1000000 if full(l.split('\t')[2]) == full(q) else 100) if l in top else 1) + (1 if l in top else 0))) + st)[:4] ]
    print(q, '=>', ' ; '.join(r))
