#!/usr/bin/env python3
"""جدول تغيّرات التوقيت لكل منطقة (من tzdata الحديثة) من 2024 حتى 2038.
كل سطر: المنطقة ثم أزواج «ثانية_UTC:الفرق_بالدقائق» مفصولة بفواصل. أول زوج هو الفرق في بداية 2024."""
import sys
from datetime import datetime, timezone, timedelta
from zoneinfo import ZoneInfo, available_timezones

START = datetime(2024, 1, 1, tzinfo=timezone.utc)
END = datetime(2038, 1, 1, tzinfo=timezone.utc)


def off(z, t):
    return int(t.astimezone(z).utcoffset().total_seconds() // 60)


zones = sorted(z for z in available_timezones() if '/' in z and not z.startswith(('Etc/', 'SystemV/', 'posix/', 'right/')))
out = []
for name in zones:
    z = ZoneInfo(name)
    t = START
    cur = off(z, t)
    pairs = ['%d:%d' % (int(t.timestamp()), cur)]
    step = timedelta(hours=6)
    while t < END:
        n = t + step
        o = off(z, n)
        if o != cur:
            lo, hi = t, n  # بحث ثنائي لدقيقة التغيير
            while hi - lo > timedelta(minutes=1):
                mid = lo + (hi - lo) / 2
                if off(z, mid) == cur:
                    lo = mid
                else:
                    hi = mid
            hi = hi.replace(second=0, microsecond=0)
            if off(z, hi) == cur:
                hi += timedelta(minutes=1)
            pairs.append('%d:%d' % (int(hi.timestamp()), o))
            cur = o
        t = n
    out.append(name + '\t' + ','.join(pairs))
sys.stdout.write('\n'.join(out) + '\n')
