/* أذان المساجد TV — نسخة تلفزيونات ال جي (webOS) */
(function () {
  'use strict';

  // ---------------- النصوص ----------------
  var TX = {
    ar: {
      default_name: 'مواقيت الصلاة', am: 'صباحًا', pm: 'مساءً',
      h_prayer: 'الصلاة', h_adhan: 'الأذان', h_iqama: 'الإقامة',
      fajr: 'الفجر', sunrise: 'الشروق', dhuhr: 'الظهر', asr: 'العصر', maghrib: 'المغرب', isha: 'العشاء', jumua: 'الجمعة',
      next_iqama: 'باقي على إقامة {p}', next_adhan: 'باقي على أذان {p}',
      adhan_now: 'حان الآن أذان {p}', iqama_now: 'إقامة الصلاة الآن',
      sabah: 'أذكار الصباح', masa: 'أذكار المساء',
      hint: 'اضغط OK في الريموت لفتح الإعدادات',
      s_title: 'الإعدادات', s_lang: 'اللغة', s_city: 'المدينة', s_city_ph: 'اكتب اسم المدينة أو القرية',
      s_city_none: 'لم تُختر بعد', s_method: 'طريقة الحساب', s_name: 'اسم المسجد', s_name_ph: 'مثال: جامع الملك فهد',
      s_orient: 'اتجاه الشاشة', o_land: 'عرضي', o_portR: 'طولي (مدار لليمين)', o_portL: 'طولي (مدار لليسار)',
      s_design: 'التصميم', s_font: 'الخط', s_h12: 'نظام الساعة', h12: '12 ساعة', h24: '24 ساعة',
      s_iq: 'إقامة {p} (دقيقة بعد الأذان)', s_off: 'تصحيح وقت {p} (دقيقة)', s_hadj: 'تعديل التاريخ الهجري (يوم)',
      s_pray: 'شاشة أثناء الصلاة (دقيقة)', s_adhkar: 'لوحة الأذكار بعد الصلاة (دقيقة)',
      s_night: 'الشاشة الليلية (بعد صلاة العشاء)', s_nfrom: 'تبدأ بعد العشاء بـ (دقيقة)', s_nto: 'تنتهي قبل الفجر بـ (دقيقة)',
      s_ticker: 'شريط الإعلانات', s_ticker_ph: 'افصل بين كل إعلان والآخر بعلامة |',
      s_demo: '▶ عرض تجريبي لمراحل الصلاة', s_reset: 'إعادة ضبط كل الإعدادات', s_reset_q: 'اضغط OK مرة ثانية للتأكيد',
      s_close: 'إغلاق الإعدادات', on: 'مفعّل', off: 'مطفأ', m_auto: 'تلقائي حسب الدولة',
      s_help: '▲▼ للتنقل   ◀▶ للتغيير   OK للكتابة أو التنفيذ   رجوع للإغلاق',
      need_city: 'اختر مدينتك أولًا: اكتب اسمها ثم اختر من القائمة', official: 'تأكد من الأوقات الرسمية في بلدك.',
      contact: 'للتواصل: sabt2@hotmail.com', searching: 'جارٍ البحث…', no_res: 'لا توجد نتائج'
    },
    en: {
      default_name: 'Prayer Times', am: 'AM', pm: 'PM',
      h_prayer: 'Prayer', h_adhan: 'Adhan', h_iqama: 'Iqama',
      fajr: 'Fajr', sunrise: 'Sunrise', dhuhr: 'Dhuhr', asr: 'Asr', maghrib: 'Maghrib', isha: 'Isha', jumua: 'Jumuah',
      next_iqama: '{p} iqama in', next_adhan: '{p} adhan in',
      adhan_now: '{p} adhan now', iqama_now: 'Prayer is starting now',
      sabah: 'Morning adhkar', masa: 'Evening adhkar',
      hint: 'Press OK on the remote to open settings',
      s_title: 'Settings', s_lang: 'Language', s_city: 'City', s_city_ph: 'Type the city or village name',
      s_city_none: 'Not chosen yet', s_method: 'Calculation method', s_name: 'Mosque name', s_name_ph: 'e.g. King Fahd Mosque',
      s_orient: 'Screen orientation', o_land: 'Landscape', o_portR: 'Portrait (rotated right)', o_portL: 'Portrait (rotated left)',
      s_design: 'Design', s_font: 'Font', s_h12: 'Clock format', h12: '12 hours', h24: '24 hours',
      s_iq: '{p} iqama (minutes after adhan)', s_off: '{p} time correction (minutes)', s_hadj: 'Hijri date adjustment (days)',
      s_pray: 'During-prayer screen (minutes)', s_adhkar: 'Adhkar poster after prayer (minutes)',
      s_night: 'Night screen (after Isha)', s_nfrom: 'Starts after Isha by (minutes)', s_nto: 'Ends before Fajr by (minutes)',
      s_ticker: 'Announcements ticker', s_ticker_ph: 'Separate announcements with |',
      s_demo: '▶ Demo of the prayer stages', s_reset: 'Reset all settings', s_reset_q: 'Press OK again to confirm',
      s_close: 'Close settings', on: 'On', off: 'Off', m_auto: 'Automatic by country',
      s_help: '▲▼ move   ◀▶ change   OK type or run   Back close',
      need_city: 'Choose your city first: type its name, then pick from the list', official: 'Check the official prayer times in your country.',
      contact: 'Contact: sabt2@hotmail.com', searching: 'Searching…', no_res: 'No results'
    }
  };
  function tr(k) { return (TX[cfg.lang] && TX[cfg.lang][k]) || TX.en[k] || k; }
  function arDigits(s) { return String(s).replace(/[0-9]/g, function (c) { return '٠١٢٣٤٥٦٧٨٩'.charAt(+c); }); }

  // ---------------- الإعدادات ----------------
  var DEF = {
    lang: (navigator.language || 'ar').toLowerCase().indexOf('en') === 0 ? 'en' : 'ar',
    orient: 'land', bgP: 'PH2', bgL: 'NH1', font: 'almarai', h12: true, method: 'auto', name: '',
    iq_fajr: 25, iq_dhuhr: 20, iq_asr: 20, iq_maghrib: 10, iq_isha: 20,
    off_fajr: 0, off_sunrise: 0, off_dhuhr: 0, off_asr: 0, off_maghrib: 0, off_isha: 0,
    hadj: 0, asr: 'auto', praymin: 10, adhkar: 5, night: true, night_from: 60, night_to: 60, ticker: '',
    c_lat: null, c_lng: null, c_tz: null, c_name: '', c_ar: '', c_cc: ''
  };
  var cfg = {};
  function loadCfg() {
    var s = {};
    try { s = JSON.parse(localStorage.getItem('cfg') || '{}') || {}; } catch (e) { s = {}; }
    cfg = {};
    for (var k in DEF) cfg[k] = (s[k] !== undefined) ? s[k] : DEF[k];
  }
  function saveCfg() { try { localStorage.setItem('cfg', JSON.stringify(cfg)); } catch (e) {} }
  function hasCity() { return cfg.c_lat !== null && cfg.c_lng !== null && !!cfg.c_tz; }

  var PORTRAIT = ['PH2', 'N1', 'PA', 'PH3', 'BG3', 'BG4', 'BG5', 'BG1', 'BG2', 'NV1', 'NV2', 'NV3', 'NV4', 'NV5', 'NV6', 'NV7', 'NV8'];
  var LAND = ['LBG1', 'SK1', 'SK2', 'SK3', 'SK4', 'SK5', 'SK6', 'SK7', 'SK8', 'SK9', 'SK10', 'SK11', 'NH1', 'NH2', 'NH3', 'NH4', 'NH5', 'NH6', 'NH7', 'NH8', 'BLACKL'];
  var FONTS = [['almarai', 'المراعي', 'Almarai'], ['cairo', 'القاهرة', 'Cairo'], ['reem', 'ريم كوفي', 'Reem Kufi'], ['amiri', 'أميري (نسخ)', 'Amiri'], ['ruqaa', 'رقعة (زخرفي)', 'Aref Ruqaa']];
  var FONT_CSS = { almarai: 'Almarai', cairo: 'CairoV', reem: 'ReemKufi', amiri: 'Amiri', ruqaa: 'ArefRuqaa' };
  var METHODS = [['auto', 'تلقائي حسب الدولة', 'Automatic by country'], ['UMM_AL_QURA', 'أم القرى', 'Umm al-Qura'],
    ['MUSLIM_WORLD_LEAGUE', 'رابطة العالم الإسلامي', 'Muslim World League'], ['EGYPTIAN', 'الهيئة المصرية', 'Egyptian General Authority'],
    ['KARACHI', 'جامعة العلوم الإسلامية - كراتشي', 'Karachi'], ['NORTH_AMERICA', 'أمريكا الشمالية (ISNA)', 'North America (ISNA)'],
    ['SINGAPORE', 'سنغافورة وجنوب شرق آسيا', 'Singapore / SE Asia'],
    ['TURKEY', 'رئاسة الشؤون الدينية (تركيا)', 'Diyanet (Turkey)'], ['MOROCCO', 'وزارة الأوقاف (المغرب)', 'Ministry of Habous (Morocco)'],
    ['ALGERIA', 'وزارة الشؤون الدينية (الجزائر)', 'Ministry of Religious Affairs (Algeria)'], ['TUNISIA', 'وزارة الشؤون الدينية (تونس)', 'Ministry of Religious Affairs (Tunisia)'],
    ['FRANCE', 'فرنسا (زاوية 12)', 'France (12°)'], ['MOON_SIGHTING_COMMITTEE', 'لجنة رؤية الهلال (بريطانيا وأمريكا)', 'Moonsighting Committee (UK / USA)']];
  var HANAFI_CC = ['PK', 'IN', 'BD', 'AF', 'UZ', 'TJ', 'KZ', 'KG', 'TM'];
  function hanafi() { return cfg.asr === 'auto' ? HANAFI_CC.indexOf(cfg.c_cc || '') >= 0 : cfg.asr === 'hanafi'; }
  function methodName(id) { for (var i = 0; i < METHODS.length; i++) if (METHODS[i][0] === id) return cfg.lang === 'ar' ? METHODS[i][1] : METHODS[i][2]; return id; }
  function curMethod() { return cfg.method === 'auto' ? autoMethod(cfg.c_cc || '') : cfg.method; }
  function portrait() { return cfg.orient !== 'land'; }
  function curBg() {
    if (portrait()) return PORTRAIT.indexOf(cfg.bgP) >= 0 ? cfg.bgP : 'PH2';
    return LAND.indexOf(cfg.bgL) >= 0 ? cfg.bgL : 'NH1';
  }
  function designLabel(id) {
    if (id === 'BLACKL') return cfg.lang === 'ar' ? 'أسود (حماية الشاشة)' : 'Black (screen saver)';
    var i = PORTRAIT.indexOf(id);
    if (i >= 0) return (cfg.lang === 'ar' ? 'طولي ' : 'Portrait ') + (i + 1);
    i = LAND.indexOf(id);
    return (cfg.lang === 'ar' ? 'عرضي ' : 'Landscape ') + (i + 1);
  }
  function autoMethod(cc) {
    if (['SA', 'YE'].indexOf(cc) >= 0) return 'UMM_AL_QURA';
    if (['EG', 'SD', 'LY', 'SY', 'LB', 'JO', 'PS'].indexOf(cc) >= 0) return 'EGYPTIAN';
    if (['PK', 'IN', 'BD', 'AF', 'LK', 'NP'].indexOf(cc) >= 0) return 'KARACHI';
    if (['US', 'CA'].indexOf(cc) >= 0) return 'NORTH_AMERICA';
    if (['SG', 'MY', 'ID', 'BN', 'TH'].indexOf(cc) >= 0) return 'SINGAPORE';
    if (cc === 'TR') return 'TURKEY';
    if (cc === 'MA') return 'MOROCCO';
    if (cc === 'DZ') return 'ALGERIA';
    if (cc === 'TN') return 'TUNISIA';
    if (cc === 'FR' || cc === 'BE') return 'FRANCE';
    if (cc === 'GB' || cc === 'IE') return 'MOON_SIGHTING_COMMITTEE';
    return 'MUSLIM_WORLD_LEAGUE';
  }

  // ---------------- الوقت والمنطقة الزمنية ----------------
  var fmtCache = {};
  function tzOffset(ms) {
    var tz = cfg.c_tz;
    // جدول التوقيت داخل التطبيق أولًا: بيانات المتصفح في التلفزيونات القديمة قديمة (المغرب، الأردن، مصر…)
    var tt = tz && typeof TZT !== 'undefined' ? TZT[tz] : null;
    if (tt && ms >= tt[0] * 1000 && ms < 2145916800000) {
      var sec = Math.floor(ms / 1000), lo = 0, hi = tt.length / 2 - 1;
      while (lo < hi) { var mid = (lo + hi + 1) >> 1; if (tt[mid * 2] <= sec) lo = mid; else hi = mid - 1; }
      return tt[lo * 2 + 1] * 60000;
    }
    if (tz) {
      try {
        var f = fmtCache[tz];
        if (!f) {
          f = new Intl.DateTimeFormat('en-US', { timeZone: tz, hour12: false, year: 'numeric', month: 'numeric', day: 'numeric', hour: 'numeric', minute: 'numeric', second: 'numeric' });
          fmtCache[tz] = f;
        }
        var p = {};
        if (f.formatToParts) {
          f.formatToParts(new Date(ms)).forEach(function (x) { p[x.type] = x.value; });
        } else {
          var m = f.format(new Date(ms)).match(/(\d+)\/(\d+)\/(\d+),?\s*(\d+):(\d+):(\d+)/);
          if (!m) throw 0;
          p = { month: m[1], day: m[2], year: m[3], hour: m[4], minute: m[5], second: m[6] };
        }
        var u = Date.UTC(+p.year, +p.month - 1, +p.day, (+p.hour) % 24, +p.minute, +p.second);
        return u - Math.floor(ms / 1000) * 1000;
      } catch (e) { /* يرجع لوقت الجهاز */ }
    }
    return -new Date(ms).getTimezoneOffset() * 60000;
  }
  function local(ms) {
    var d = new Date(ms + tzOffset(ms));
    return { y: d.getUTCFullYear(), mo: d.getUTCMonth() + 1, d: d.getUTCDate(), h: d.getUTCHours(), mi: d.getUTCMinutes(), s: d.getUTCSeconds(), wd: d.getUTCDay() };
  }
  function pad(n) { return (n < 10 ? '0' : '') + n; }
  function fmtTime(ms) {
    var l = local(ms), h = l.h;
    if (cfg.h12) { h = h % 12; if (h === 0) h = 12; }
    return pad(h) + ':' + pad(l.mi);
  }
  function countdown(ms) {
    var sec = Math.max(0, Math.ceil(ms / 1000));
    var h = Math.floor(sec / 3600), m = Math.floor((sec % 3600) / 60), s = sec % 60;
    return h > 0 ? (h + ':' + pad(m) + ':' + pad(s)) : (m + ':' + pad(s));
  }

  // التاريخ الهجري: أم القرى من المتصفح إن توفر، وإلا الحساب الجدولي
  var hijriFmt = null;
  try {
    var hf = new Intl.DateTimeFormat('en-u-ca-islamic-umalqura', { timeZone: 'UTC', day: 'numeric', month: 'numeric', year: 'numeric' });
    if (hf.resolvedOptions().calendar === 'islamic-umalqura' && hf.formatToParts) hijriFmt = hf;
  } catch (e) {}
  function hijri(y, m, d) {
    if (hijriFmt) {
      try {
        var p = {};
        hijriFmt.formatToParts(new Date(Date.UTC(y, m - 1, d, 12))).forEach(function (x) { p[x.type] = x.value; });
        var hy = parseInt(p.year, 10), hm = parseInt(p.month, 10), hd = parseInt(p.day, 10);
        if (hy > 1300 && hm >= 1 && hm <= 12) return [hy, hm, hd];
      } catch (e) {}
    }
    var F = Math.floor;
    var jd = F((1461 * (y + 4800 + F((m - 14) / 12))) / 4) + F((367 * (m - 2 - 12 * F((m - 14) / 12))) / 12) - F((3 * F((y + 4900 + F((m - 14) / 12)) / 100)) / 4) + d - 32075;
    var l = jd - 1948440 + 10632, n = F((l - 1) / 10631);
    l = l - 10631 * n + 354;
    var j = F((10985 - l) / 5316) * F((50 * l) / 17719) + F(l / 5670) * F((43 * l) / 15238);
    l = l - F((30 - j) / 15) * F((17719 * j) / 50) - F(j / 16) * F((15238 * j) / 43) + 29;
    var hm2 = F((24 * l) / 709), hd2 = l - F((709 * hm2) / 24), hy2 = 30 * n + j - 30;
    return [hy2, hm2, hd2];
  }
  var HIJ_AR = ['محرم', 'صفر', 'ربيع الأول', 'ربيع الآخر', 'جمادى الأولى', 'جمادى الآخرة', 'رجب', 'شعبان', 'رمضان', 'شوال', 'ذو القعدة', 'ذو الحجة'];
  var HIJ_EN = ['Muharram', 'Safar', 'Rabi I', 'Rabi II', 'Jumada I', 'Jumada II', 'Rajab', 'Shaban', 'Ramadan', 'Shawwal', 'Dhul Qadah', 'Dhul Hijjah'];
  var GREG_AR = ['يناير', 'فبراير', 'مارس', 'أبريل', 'مايو', 'يونيو', 'يوليو', 'أغسطس', 'سبتمبر', 'أكتوبر', 'نوفمبر', 'ديسمبر'];
  var GREG_EN = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'];
  var DAYS_AR = ['الأحد', 'الاثنين', 'الثلاثاء', 'الأربعاء', 'الخميس', 'الجمعة', 'السبت'];
  var DAYS_EN = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];
  function dateLine(now) {
    var l = local(now), ar = cfg.lang === 'ar';
    var sh = new Date(Date.UTC(l.y, l.mo - 1, l.d) + (cfg.hadj || 0) * 86400000);
    var h = hijri(sh.getUTCFullYear(), sh.getUTCMonth() + 1, sh.getUTCDate());
    if (ar) {
      var rli = function (x) { return '\u2067' + x + '\u2069'; };
      return '\u200F' + [DAYS_AR[l.wd], arDigits(h[2]) + ' ' + HIJ_AR[h[1] - 1] + ' ' + arDigits(h[0]) + ' هـ', arDigits(l.d) + ' ' + GREG_AR[l.mo - 1] + ' ' + arDigits(l.y)].map(rli).join('\u200F  |  \u200F');
    }
    return [DAYS_EN[l.wd], h[2] + ' ' + HIJ_EN[h[1] - 1] + ' ' + h[0] + ' AH', l.d + ' ' + GREG_EN[l.mo - 1] + ' ' + l.y].join('  |  ');
  }

  // ---------------- المواقيت ----------------
  var IDS = ['fajr', 'sunrise', 'dhuhr', 'asr', 'maghrib', 'isha'];
  function params() {
    var m = cfg.method === 'auto' ? autoMethod(cfg.c_cc || '') : cfg.method;
    var C = adhan.CalculationMethod;
    var pr;
    var other = function (f, i) { var x = C.Other(); x.fajrAngle = f; x.ishaAngle = i; return x; };
    switch (m) {
      case 'UMM_AL_QURA': pr = C.UmmAlQura(); break;
      case 'EGYPTIAN': pr = C.Egyptian(); break;
      case 'KARACHI': pr = C.Karachi(); break;
      case 'NORTH_AMERICA': pr = C.NorthAmerica(); break;
      case 'SINGAPORE': pr = C.Singapore(); break;
      case 'TURKEY': pr = C.Turkey ? C.Turkey() : other(18, 17); break;
      case 'MOROCCO': pr = other(19, 17); break;
      case 'ALGERIA': pr = other(18, 17); break;
      case 'TUNISIA': pr = other(18, 18); break;
      case 'FRANCE': pr = other(12, 12); break;
      case 'MOON_SIGHTING_COMMITTEE': pr = C.MoonsightingCommittee(); break;
      default: pr = C.MuslimWorldLeague();
    }
    if (hanafi()) pr.madhab = adhan.Madhab.Hanafi;
    return pr;
  }
  function dayTimes(ms) {
    var l = local(ms);
    var pr = params();
    // أم القرى: العشاء بعد المغرب بساعتين في رمضان (وساعة ونصف بقية السنة)
    var m = cfg.method === 'auto' ? autoMethod(cfg.c_cc || '') : cfg.method;
    if (m === 'UMM_AL_QURA') {
      var sh = new Date(Date.UTC(l.y, l.mo - 1, l.d) + (cfg.hadj || 0) * 86400000);
      if (hijri(sh.getUTCFullYear(), sh.getUTCMonth() + 1, sh.getUTCDate())[1] === 9) pr.ishaInterval = 120;
    }
    var pt = new adhan.PrayerTimes(new adhan.Coordinates(+cfg.c_lat, +cfg.c_lng), new Date(l.y, l.mo - 1, l.d, 12), pr);
    var raw = [pt.fajr, pt.sunrise, pt.dhuhr, pt.asr, pt.maghrib, pt.isha];
    return IDS.map(function (id, i) { return { id: id, t: raw[i].getTime() + (cfg['off_' + id] || 0) * 60000 }; });
  }

  // ---------------- أدوات العرض ----------------
  var $ = function (id) { return document.getElementById(id); };
  function el(tag, cls, parent) { var e = document.createElement(tag); if (cls) e.className = cls; if (parent) parent.appendChild(e); return e; }
  function fontFamily() { return "'" + (FONT_CSS[cfg.font] || 'Almarai') + "', sans-serif"; }

  function slotClone(s) { return { x: s.x, y: s.y, w: s.w, h: s.h, fs: s.fs, col: s.col, al: s.al || 'center', sh: !!s.sh }; }
  function grow(s0, f, dir) {
    var s = slotClone(s0);
    if (f === 1) return s;
    var nh = s.h * f;
    var y = dir === -1 ? s.y - (nh - s.h) : (dir === 1 ? s.y : s.y - (nh - s.h) / 2);
    if (y < 36) { y = Math.min(36, s.y); nh = Math.max(s.h * 0.8, s.y + s.h - y); }
    s.fs = s.fs * (nh / s.h); s.y = y; s.h = nh;
    return s;
  }
  function addText(parent, s) {
    var e = el('div', 'txt', parent);
    e.style.left = s.x + 'px'; e.style.top = s.y + 'px';
    e.style.width = Math.max(1, s.w) + 'px'; e.style.height = Math.max(1, s.h) + 'px';
    e.style.lineHeight = s.h + 'px';
    e.style.color = s.col;
    e.style.textAlign = (s.al === 'right' || s.al === 'end') ? 'right' : ((s.al === 'left' || s.al === 'start') ? 'left' : 'center');
    if (s.sh) e.style.textShadow = '0 3px 10px rgba(0,0,0,.73)';
    e.style.direction = cfg.lang === 'ar' ? 'rtl' : 'ltr';
    e._fs = Math.min(s.fs, s.h * 1.0);
    e._txt = null;
    e.style.fontSize = e._fs + 'px';
    return e;
  }
  // يكتب النص ويصغّره حتى يدخل في مكانه (مثل التحجيم التلقائي في الأندرويد)
  function setText(e, t) {
    if (!e || e._txt === t) return;
    e._txt = t;
    e.textContent = t;
    var fs = e._fs;
    e.style.fontSize = fs + 'px';
    var w = e.clientWidth;
    if (w > 0 && e.scrollWidth > w) {
      var n = Math.max(fs / 5, fs * w / e.scrollWidth * 0.98);
      e.style.fontSize = n + 'px';
      var guard = 0;
      while (e.scrollWidth > w && n > fs / 5 && guard++ < 20) { n *= 0.94; e.style.fontSize = n + 'px'; }
    }
  }

  // ---------------- بناء الشاشة ----------------
  var view, stage, design, T = {}, heads = [], rows = [], hl, band, tickerEl, cover, coverText, poster, dk, dkTitle, dkText, dkNum, notice, panelEl;
  var builtKey = '';
  var SHIFTS = [[0, 0], [15, 0], [15, 15], [0, 15], [-15, 15], [-15, 0], [-15, -15], [0, -15], [15, -15]];
  var shift = 0, lastShiftAt = Date.now();

  function getDesign(id) {
    var black = id === 'BLACKL';
    var src = black ? 'LBG1' : id;
    var o = LAYOUTS[src];
    return { id: id, img: black ? null : 'assets/bg/' + src + '.jpg', w: o.w, h: o.h, o: o, ban: black ? null : o.ban };
  }

  var GROW = { mn: 1.65, dt: 1.35, ap: 1.3, nxl: 1.4, nxu: 1.35 };

  function rebuild(force) {
    var id = curBg();
    var key = id + '|' + cfg.orient + '|' + cfg.lang + '|' + cfg.font;
    if (!force && key === builtKey && stage) return;
    builtKey = key;
    var d = getDesign(id);
    design = d;
    var o = d.o;
    if (stage) stage.parentNode.removeChild(stage);
    stage = el('div', 'stage');
    stage.style.width = d.w + 'px'; stage.style.height = d.h + 'px';
    view.style.setProperty('--f', "'" + (FONT_CSS[cfg.font] || 'Almarai') + "'");
    view.insertBefore(stage, view.firstChild);
    T = {}; heads = []; rows = [];
    if (d.img) { var im = el('img', 'bg', stage); im.src = d.img; im.style.width = d.w + 'px'; im.style.height = d.h + 'px'; }
    if (d.ban) {
      var b = el('div', 'ban', stage);
      b.style.left = d.ban.x + 'px'; b.style.top = d.ban.y + 'px'; b.style.width = d.ban.w + 'px'; b.style.height = d.ban.h + 'px';
      b.style.background = d.ban.bg; b.style.border = '5px solid ' + d.ban.line; b.style.borderRadius = (d.ban.rad || 16) + 'px';
      var bi = el('div', 'ban-in', b); bi.style.borderColor = d.ban.line; bi.style.borderRadius = Math.max(4, (d.ban.rad || 16) - 8) + 'px';
    }
    hl = el('div', 'hl', stage);
    ['mn', 'dt', 'clk', 'ap', 'nxl', 'nxv', 'nxu'].forEach(function (k) {
      var s0 = o[k]; if (!s0) return;
      var f = (k === 'mn' && d.ban) ? 1 : (GROW[k] || 1);
      var dateBelow = (o.dt ? o.dt.y : 9999) >= (o.mn ? o.mn.y : 0);
      var dir = k === 'mn' ? (dateBelow ? -1 : 1) : (k === 'dt' ? (dateBelow ? 1 : -1) : 0);
      var sl = grow(s0, f, dir);
      if (k === 'mn' && o.dt) {
        var od = grow(o.dt, GROW.dt, -dir);
        if (dateBelow && sl.y + sl.h > od.y - 4) { var nh = Math.max(s0.h * 0.8, od.y - 4 - sl.y); sl.fs = sl.fs * nh / sl.h; sl.h = nh; }
        else if (!dateBelow && sl.y < od.y + od.h + 4) { var top = od.y + od.h + 4, nh2 = Math.max(s0.h * 0.8, sl.y + sl.h - top); sl.fs = sl.fs * nh2 / sl.h; sl.y = top; sl.h = nh2; }
      }
      var ck = o.clk;
      if (k === 'mn' && ck && sl.x < ck.x + ck.w && ck.x < sl.x + sl.w) {
        var gap = Math.max(6, ck.fs * 0.08);
        if (ck.y >= s0.y && sl.y + sl.h > ck.y - gap) { var nh3 = Math.max(40, ck.y - gap - sl.y); sl.fs = sl.fs * nh3 / sl.h; sl.h = nh3; }
        else if (ck.y < s0.y && sl.y < ck.y + ck.h + 6) { var t2 = ck.y + ck.h + 6, nh4 = Math.max(40, sl.y + sl.h - t2); sl.fs = sl.fs * nh4 / sl.h; sl.y = t2; sl.h = nh4; }
      }
      T[k] = addText(stage, sl);
    });
    (o.hd || []).forEach(function (s) { heads.push(addText(stage, grow(s, 1.4, 0))); });
    (o.rows || []).forEach(function (r) { rows.push([addText(stage, slotClone(r.pn)), addText(stage, slotClone(r.ad)), addText(stage, slotClone(r.iq))]); });

    // شريط الإعلانات
    var bandH = d.w > d.h ? 84 : 96;
    band = el('div', 'band', stage);
    band.style.width = (d.w + 6) + 'px'; band.style.height = bandH + 'px'; band.style.left = '-3px';
    // في هذين التصميمين يقع الشريط فوق العدّاد، فله مكان خاص
    band.style.top = (id === 'N1' ? 1503 : (id === 'PA' ? 24 : (d.h - bandH - Math.max(30, d.h * 0.045)))) + 'px';
    tickerEl = el('div', 'tk', band);
    tickerEl.style.fontSize = (bandH * 0.52) + 'px'; tickerEl.style.lineHeight = bandH + 'px';
    tkText = null;

    // الشاشات فوق المواقيت (الأذان، الإقامة، أثناء الصلاة، الأذكار، الليل)
    cover = el('div', 'cover', stage);
    cover.style.width = d.w + 'px'; cover.style.height = d.h + 'px';
    coverText = el('div', 'cover-t', cover);
    poster = el('img', 'poster', cover); poster.src = d.w > d.h ? 'assets/adhkar_h.jpg' : 'assets/adhkar_v.jpg';
    var land = d.w > d.h;
    dk = el('div', 'dk', cover);
    dkNum = el('div', 'dk-num', dk);
    dkNum.style.top = (land ? 120 : 250) + 'px'; dkNum.style.fontSize = (land ? 38 : 44) + 'px';
    dkText = el('div', 'dk-t', dk);
    var zw = d.w - (land ? 160 : 100), zh = land ? 780 : 1380;
    dkText.style.width = zw + 'px'; dkText.style.height = zh + 'px';
    dkText.style.left = ((d.w - zw) / 2) + 'px'; dkText.style.top = (land ? 240 : 430) + 'px';
    dkText._max = land ? 92 : 96; dkText._zh = zh;
    dkShown = '';

    notice = el('div', 'notice', stage);
    notice.style.width = (d.w * 0.9) + 'px'; notice.style.left = (d.w * 0.05) + 'px';
    notice.style.bottom = (d.h * 0.03) + 'px'; notice.style.fontSize = (land ? 30 : 28) + 'px';

    cacheKey = '';
    layout();
    tick();
    refitAfterFont();
  }

  // webOS يفرض خطه؛ نعيد قياس النصوص بعد تحميل خطنا حتى لا تنقص الأطراف
  function refitAfterFont() {
    var fam = FONT_CSS[cfg.font] || 'Almarai';
    var again = function () {
      var all = [];
      for (var k in T) all.push(T[k]);
      heads.forEach(function (h) { all.push(h); });
      rows.forEach(function (r) { all.push(r[0], r[1], r[2]); });
      all.forEach(function (e) { if (e) { var t = e._txt; e._txt = null; if (t !== null) setText(e, t); } });
      tkText = null; dkShown = '';
      tick();
    };
    try {
      if (document.fonts && document.fonts.load) {
        Promise.all([document.fonts.load("100px '" + fam + "'", 'مواقيت 0123'), document.fonts.load("100px 'Amiri'", 'ذكر')]).then(again, again);
        if (document.fonts.ready) document.fonts.ready.then(again);
      }
    } catch (e) {}
    setTimeout(again, 1500);
    setTimeout(again, 4000);
  }

  // تكبير التصميم على الشاشة وتدويره في الوضع الطولي، مع إزاحة خفيفة ضد احتراق الشاشة
  function layout() {
    var W = window.innerWidth, H = window.innerHeight;
    var rot = cfg.orient === 'portR' ? 90 : (cfg.orient === 'portL' ? 270 : 0);
    var vw = rot ? H : W, vh = rot ? W : H;
    view.style.width = vw + 'px'; view.style.height = vh + 'px';
    var tx = 0, ty = 0;
    if (rot === 90) tx = W;
    if (rot === 270) ty = H;
    view.style.transform = 'translate(' + tx + 'px,' + ty + 'px) rotate(' + rot + 'deg)';
    if (!design) return;
    var s = Math.min(vw / design.w, vh / design.h);
    var sh = SHIFTS[shift % SHIFTS.length];
    var ox = (vw - design.w * s) / 2 + sh[0], oy = (vh - design.h * s) / 2 + sh[1];
    stage.style.transform = 'translate(' + ox + 'px,' + oy + 'px) scale(' + s + ')';
  }

  // ---------------- التحديث كل ثانية ----------------
  var cacheKey = '', today = [], tomorrowFajr = 0, yIsha = 0;
  var demoStart = 0, noticeUntil = 0, tkText = null, tkW = 0, tkStart = 0, dkShown = '';
  var hlKey = '';

  function prayerName(id) { return tr(id); }

  function tick() {
    var now = Date.now();
    var d = design; if (!d) return;
    var city = hasCity();
    if (noticeUntil && now > noticeUntil) { notice.style.display = 'none'; noticeUntil = 0; }
    if (now - lastShiftAt > 120000) { lastShiftAt = now; shift++; layout(); }

    if (city) {
      var l0 = local(now);
      var key = cfg.c_lat + ',' + cfg.c_lng + '|' + cfg.method + '|' + cfg.asr + '|' + cfg.hadj + '|' + l0.y + '-' + l0.mo + '-' + l0.d + '|' + IDS.map(function (i) { return cfg['off_' + i]; }).join(',');
      if (key !== cacheKey) {
        cacheKey = key;
        today = dayTimes(now);
        tomorrowFajr = dayTimes(now + 86400000)[0].t;
        yIsha = dayTimes(now - 86400000)[5].t;
      }
    }
    var lc = local(now);
    var friday = lc.wd === 5;

    setText(T.mn, cfg.name ? cfg.name : (tr('default_name') + (city ? ' - ' + (cfg.lang === 'ar' && cfg.c_ar ? cfg.c_ar : cfg.c_name) : '')));
    setText(T.dt, dateLine(now));
    setText(T.clk, fmtTime(now));
    setText(T.ap, cfg.h12 ? (lc.h < 12 ? tr('am') : tr('pm')) : '');
    if (heads.length >= 3) { setText(heads[0], tr('h_prayer')); setText(heads[1], tr('h_adhan')); setText(heads[2], tr('h_iqama')); }

    function iqMin(id) { return cfg['iq_' + id] || 0; }

    for (var i = 0; i < rows.length && i < 6; i++) {
      var v = rows[i], e = today[i];
      var pid = IDS[i] === 'dhuhr' && friday ? 'jumua' : IDS[i];
      setText(v[0], prayerName(pid));
      setText(v[1], city && e ? fmtTime(e.t) : '--:--');
      var jum = IDS[i] === 'dhuhr' && friday;
      setText(v[2], (IDS[i] === 'sunrise' || jum || !city || !e) ? '—' : fmtTime(e.t + iqMin(e.id) * 60000));
      var a = IDS[i] === 'sunrise' ? (d.o.sunop !== undefined ? d.o.sunop : 0.65) : 1;
      for (var j = 0; j < 3; j++) v[j].style.opacity = a;
    }

    // ---- الحالة الآن ----
    var hlIdx = -1, label = '', target = 0, cv = 0, ct = '', dkKey = '', dkIdx = 0;
    var prayMs = (cfg.praymin || 0) * 60000, adhkarMs = (cfg.adhkar || 0) * 60000;
    if (city) {
      for (i = 0; i < today.length; i++) {
        e = today[i];
        if (e.id === 'sunrise') continue;
        var q = e.t + iqMin(e.id) * 60000;
        var pn = prayerName(e.id === 'dhuhr' && friday ? 'jumua' : e.id);
        if (e.id === 'dhuhr' && friday) {
          if (now >= e.t && now < e.t + 120000) { cv = 1; ct = tr('adhan_now').replace('{p}', pn); hlIdx = i; break; }
          continue;
        }
        if (now >= e.t && now < q) {
          hlIdx = i; label = tr('next_iqama').replace('{p}', pn); target = q;
          if (now < e.t + 120000) { cv = 1; ct = tr('adhan_now').replace('{p}', pn); }
          else if (q - now <= 60000) { cv = 6; ct = String(Math.min(59, Math.ceil((q - now) / 1000))); }
          break;
        }
        if (now >= q && now < q + 60000) { cv = 2; ct = tr('iqama_now') + '\n📵'; break; }
        if (now >= q && now < q + prayMs) { cv = 3; ct = fmtTime(now); break; }
        var zl = e.id === 'fajr' ? ADHKAR_SABAH : (e.id === 'asr' ? ADHKAR_MASA : null);
        var zs = q + prayMs + adhkarMs;
        if (zl && now >= zs && now < zs + zl.length * 30000) { cv = 7; dkKey = e.id === 'fajr' ? 'sabah' : 'masa'; dkIdx = Math.floor((now - zs) / 30000); break; }
        if (now >= q + prayMs && now < q + prayMs + adhkarMs) { cv = 4; break; }
      }
      if (hlIdx < 0) {
        for (i = 0; i < today.length; i++) {
          e = today[i];
          if (e.id === 'sunrise') continue;
          if (e.t > now) { hlIdx = i; label = tr('next_adhan').replace('{p}', prayerName(e.id === 'dhuhr' && friday ? 'jumua' : e.id)); target = e.t; break; }
        }
        if (hlIdx < 0) { hlIdx = 0; label = tr('next_adhan').replace('{p}', prayerName('fajr')); target = tomorrowFajr; }
      }
    }
    // العرض التجريبي
    if (demoStart > 0) {
      var de = now - demoStart, pa = prayerName('asr');
      if (de < 8000) { cv = 1; ct = tr('adhan_now').replace('{p}', pa); }
      else if (de < 18000) { cv = 6; ct = String(Math.ceil((18000 - de) / 1000)); }
      else if (de < 24000) { cv = 2; ct = tr('iqama_now') + '\n📵'; }
      else if (de < 30000) { cv = 3; ct = fmtTime(now); }
      else if (de < 40000) { cv = 4; }
      else if (de < 55000) { cv = 7; dkKey = 'sabah'; dkIdx = Math.floor((de - 40000) / 5000); }
      else { demoStart = 0; cv = 0; }
    }
    // الشاشة الليلية: بعد العشاء بمدة، وحتى قبل الفجر بمدة (تتوقف 10 دقائق بعد أي تعديل)
    if (cv === 0 && city && cfg.night && today.length >= 6 && now >= nightPauseUntil) {
      var from = today[5].t + cfg.night_from * 60000;
      var to = today[0].t - cfg.night_to * 60000;
      var toT = tomorrowFajr - cfg.night_to * 60000;
      if ((now >= from && now < toT) || now < to) cv = 5;
    }

    setText(T.nxl, city ? label : '');
    setText(T.nxv, city ? countdown(target - now) : '');
    setText(T.nxu, '');

    if (city && hlIdx >= 0 && d.o.rows && hlIdx < d.o.rows.length) {
      var r = d.o.rows[hlIdx].r;
      if (hlKey !== hlIdx + '|' + d.id) {
        hlKey = hlIdx + '|' + d.id;
        hl.style.left = r.x + 'px'; hl.style.top = r.y + 'px'; hl.style.width = r.w + 'px'; hl.style.height = r.h + 'px';
        hl.style.background = d.o.cur.bg; hl.style.border = '3px solid ' + d.o.cur.ring; hl.style.borderRadius = (d.o.cur.rad || 14) + 'px';
      }
      hl.style.display = 'block';
    } else hl.style.display = 'none';

    // شريط الإعلانات
    var parts = (cfg.ticker || '').split(/[|\n]/).map(function (x) { return x.trim(); }).filter(function (x) { return x; });
    setTicker(parts.join('          ◆          '));

    // الشاشات فوق المواقيت
    var open = panelOpen();
    poster.style.display = cv === 4 ? 'block' : 'none';
    dk.style.display = cv === 7 ? 'block' : 'none';
    if (cv === 7) showDhikr(dkKey, dkIdx);
    if (cv === 0 || open) { cover.style.display = 'none'; }
    else {
      cover.style.display = 'block';
      cover.style.background = cv === 1 ? 'rgba(18,13,9,.9)' : (cv === 4 ? 'rgb(255,253,246)' : '#000');
      var col = { 1: '#e0b64e', 2: '#e0b64e', 4: '#f6ecd6', 6: '#f6ecd6', 3: '#6f6a60', 5: '#4a443a' }[cv] || '#8a7a60';
      var big = d.w > d.h ? 110 : 96, minSide = Math.min(d.w, d.h);
      var fs = { 1: big, 2: big, 4: big * 0.6, 6: minSide * 0.62, 3: minSide * 0.30, 5: minSide * 0.12 }[cv] || 54;
      coverText.style.color = col; coverText.style.fontSize = fs + 'px';
      var txt = cv === 5 ? fmtTime(now) : ((cv === 4 || cv === 7) ? '' : ct);
      if (coverText._t !== txt) { coverText._t = txt; coverText.textContent = txt; }
    }
  }
  var nightPauseUntil = 0;

  function setTicker(tk) {
    if (tk === tkText) return;
    tkText = tk;
    if (!tk) { band.style.display = 'none'; return; }
    band.style.display = 'block';
    tickerEl.style.direction = cfg.lang === 'ar' ? 'rtl' : 'ltr';
    tickerEl.textContent = tk;
    tkW = tickerEl.scrollWidth + 40;
    tkStart = Date.now();
  }
  function animTicker() {
    if (band && tkText) {
      var bw = design.w, rtl = cfg.lang === 'ar', speed = 110;
      var dist = bw + tkW, p = ((Date.now() - tkStart) / 1000 * speed) % dist;
      var x = rtl ? (-tkW + p) : (bw - p);
      tickerEl.style.transform = 'translateX(' + x + 'px)';
    }
    (window.requestAnimationFrame || function (f) { setTimeout(f, 33); })(animTicker);
  }

  function showDhikr(key, idx) {
    var list = key === 'sabah' ? ADHKAR_SABAH : ADHKAR_MASA;
    var i = Math.max(0, Math.min(list.length - 1, idx));
    var tag = key + i;
    if (tag === dkShown) return;
    dkShown = tag;
    var it = list[i];
    dkText.innerHTML = '';
    var box = el('div', 'dk-in', dkText);
    if (it[0]) { var t = el('div', 'dk-title', box); t.textContent = it[0]; }
    var b = el('div', 'dk-body', box);
    // علامات الوقف: خط أميري يرفعها عاليًا إذا جاءت بعد مسافة، فننزلها قليلًا بجانب الكلمة (النص نفسه لا يتغير)
    var safe = it[1].replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
    b.innerHTML = safe.replace(/ ([\u06D6-\u06ED])/g, ' <span class="wq">\u00a0$1</span>');
    if (it[2]) { var c = el('div', 'dk-count', box); c.textContent = '(' + it[2] + ')'; }
    dkNum.textContent = tr(key) + '   ' + arDigits(i + 1) + ' / ' + arDigits(list.length);
    // أكبر خط يدخل في المساحة
    var lo = 24, hi = dkText._max, best = lo;
    while (lo <= hi) {
      var mid = (lo + hi) >> 1;
      box.style.fontSize = mid + 'px';
      if (box.scrollHeight <= dkText._zh) { best = mid; lo = mid + 1; } else hi = mid - 1;
    }
    box.style.fontSize = best + 'px';
  }

  function showNotice(t, ms) {
    if (!notice) return;
    notice.textContent = t; notice.style.display = 'block';
    noticeUntil = Date.now() + (ms || 10000);
  }

  // ---------------- منع شاشة التوقف ----------------
  // فيديو أسود صغير صامت (بلا صوت) يعمل في الخلفية: التلفزيون لا يُظهر شاشة التوقف أثناء تشغيل فيديو
  var keepVid = null;
  function keepAwake() {
    try {
      if (!keepVid) {
        keepVid = document.createElement('video');
        keepVid.src = 'assets/keep.mp4';
        keepVid.muted = true; keepVid.loop = true; keepVid.autoplay = true;
        keepVid.setAttribute('muted', ''); keepVid.setAttribute('playsinline', '');
        keepVid.style.cssText = 'position:absolute;left:0;top:0;width:2px;height:2px;opacity:0.01;pointer-events:none;';
        document.body.appendChild(keepVid);
      }
      var pr = keepVid.play();
      if (pr && pr.catch) pr.catch(function () {});
    } catch (e) {}
  }

  // ---------------- الإعدادات بالريموت ----------------
  var items = [], focus = 0, resetArmed = false, cityResults = [], cityQuery = '', editing = null;
  function panelOpen() { return panelEl && panelEl.style.display === 'block'; }

  function numItem(k, label, min, max, step) { return { t: 'num', k: k, label: label, min: min, max: max, step: step || 1 }; }
  function buildItems() {
    var it = [];
    it.push({ t: 'choice', k: 'orient', label: tr('s_orient'), opts: [['land', tr('o_land')], ['portR', tr('o_portR')], ['portL', tr('o_portL')]] });
    it.push({ t: 'choice', k: 'lang', label: tr('s_lang'), opts: [['ar', 'العربية'], ['en', 'English']] });
    it.push({ t: 'city', label: tr('s_city') });
    cityResults.forEach(function (c, i) { it.push({ t: 'result', i: i }); });
    it.push({ t: 'choice', k: 'method', label: tr('s_method'), opts: METHODS.map(function (m) { return [m[0], cfg.lang === 'ar' ? m[1] : m[2]]; }) });
    it.push({ t: 'choice', k: 'asr', label: cfg.lang === 'ar' ? 'وقت العصر' : 'Asr time', opts: [['auto', tr('m_auto')], ['shafi', cfg.lang === 'ar' ? 'الجمهور (شافعي، مالكي، حنبلي)' : 'Standard (Shafi, Maliki, Hanbali)'], ['hanafi', cfg.lang === 'ar' ? 'حنفي' : 'Hanafi']] });
    if (hasCity()) it.push({ t: 'info', label: cfg.lang === 'ar' ? ('المطبّق الآن: ' + methodName(curMethod()) + '، والعصر: ' + (hanafi() ? 'حنفي' : 'الجمهور') + '. وتقدر تغيّرها من الخيارين فوق.') : ('Now applied: ' + methodName(curMethod()) + ', Asr: ' + (hanafi() ? 'Hanafi' : 'Standard') + '. You can change them above.') });
    it.push({ t: 'text', k: 'name', label: tr('s_name'), ph: tr('s_name_ph'), max: 60 });
    it.push({ t: 'design', label: tr('s_design') });
    it.push({ t: 'choice', k: 'font', label: tr('s_font'), opts: FONTS.map(function (f) { return [f[0], cfg.lang === 'ar' ? f[1] : f[2]]; }) });
    it.push({ t: 'choice', k: 'h12', label: tr('s_h12'), opts: [[true, tr('h12')], [false, tr('h24')]] });
    ['fajr', 'dhuhr', 'asr', 'maghrib', 'isha'].forEach(function (p) { it.push(numItem('iq_' + p, tr('s_iq').replace('{p}', tr(p)), 0, 120)); });
    IDS.forEach(function (p) { it.push(numItem('off_' + p, tr('s_off').replace('{p}', tr(p)), -60, 60)); });
    it.push(numItem('hadj', tr('s_hadj'), -2, 2));
    it.push(numItem('praymin', tr('s_pray'), 0, 30));
    it.push(numItem('adhkar', tr('s_adhkar'), 0, 15));
    it.push({ t: 'choice', k: 'night', label: tr('s_night'), opts: [[true, tr('on')], [false, tr('off')]] });
    it.push(numItem('night_from', tr('s_nfrom'), 0, 300, 5));
    it.push(numItem('night_to', tr('s_nto'), 0, 300, 5));
    it.push({ t: 'text', k: 'ticker', label: tr('s_ticker'), ph: tr('s_ticker_ph'), max: 800 });
    it.push({ t: 'btn', a: 'demo', label: tr('s_demo') });
    it.push({ t: 'btn', a: 'reset', label: resetArmed ? tr('s_reset_q') : tr('s_reset') });
    it.push({ t: 'btn', a: 'close', label: tr('s_close') });
    items = it;
  }
  function valueText(x) {
    if (x.t === 'choice') {
      for (var i = 0; i < x.opts.length; i++) if (x.opts[i][0] === cfg[x.k]) return x.opts[i][1];
      return x.opts[0][1];
    }
    if (x.t === 'num') return (cfg[x.k] > 0 && x.min < 0 ? '+' : '') + cfg[x.k];
    if (x.t === 'design') return designLabel(curBg());
    return '';
  }
  function cityLabel(c) {
    var nm = cfg.lang === 'ar' && c.ar ? c.ar : c.name;
    var country = c.cc;
    try { if (Intl.DisplayNames) country = new Intl.DisplayNames([cfg.lang], { type: 'region' }).of(c.cc); } catch (e) {}
    return nm + (cfg.lang === 'ar' && c.ar && c.ar !== c.name ? ' (' + c.name + ')' : '') + ' — ' + country;
  }

  function renderPanel() {
    buildItems();
    if (focus >= items.length) focus = items.length - 1;
    var list = $('plist');
    list.innerHTML = '';
    items.forEach(function (x, i) {
      var row = el('div', 'prow' + (i === focus ? ' foc' : '') + (x.t === 'result' ? ' res' : '') + (x.t === 'btn' ? ' btn' : ''), list);
      if (x.t === 'result') { row.textContent = '📍 ' + cityLabel(cityResults[x.i]); return; }
      if (x.t === 'info') { row.className += ' info'; row.textContent = x.label; return; }
      var lb = el('div', 'plab', row); lb.textContent = x.label;
      if (x.t === 'btn') return;
      if (x.t === 'text' || x.t === 'city') {
        var inp = el('input', 'pin', row);
        inp.type = 'text';
        inp.placeholder = x.t === 'city' ? tr('s_city_ph') : x.ph;
        inp.value = x.t === 'city' ? cityQuery : (cfg[x.k] || '');
        inp.maxLength = x.max || 80;
        inp.dir = 'auto';
        inp.setAttribute('data-i', i);
        inp.oninput = function () { onType(x, inp); };
        if (x.t === 'city') {
          var cur = el('div', 'pval small', row);
          cur.textContent = hasCity() ? ('✓ ' + (cfg.lang === 'ar' && cfg.c_ar ? cfg.c_ar : cfg.c_name)) : tr('s_city_none');
        }
        return;
      }
      var vl = el('div', 'pval', row);
      vl.textContent = (x.t === 'num' || x.t === 'choice' || x.t === 'design') ? '◀  ' + valueText(x) + '  ▶' : valueText(x);
    });
    var f = list.children[focus];
    if (f) {
      var top = f.offsetTop, bottom = top + f.offsetHeight;
      if (top < list.scrollTop + 20) list.scrollTop = Math.max(0, top - 20);
      else if (bottom > list.scrollTop + list.clientHeight - 20) list.scrollTop = bottom - list.clientHeight + 20;
    }
    $('pmsg').textContent = hasCity() ? (tr('official') + '   ' + tr('contact')) : tr('need_city');
    $('phelp').textContent = tr('s_help');
    $('ptitle').textContent = tr('s_title');
    panelEl.dir = cfg.lang === 'ar' ? 'rtl' : 'ltr';
  }

  var typeTimer = null;
  function onType(x, inp) {
    if (x.t === 'city') {
      cityQuery = inp.value;
      clearTimeout(typeTimer);
      typeTimer = setTimeout(function () { searchCity(cityQuery); }, 350);
    } else {
      cfg[x.k] = inp.value.slice(0, x.max || 80);
      saveCfg(); tkText = null;
    }
  }

  // البحث في قاعدة المدن (GeoNames) داخل التطبيق بدون نت
  var shardCache = {};
  function norm(s) {
    s = String(s || '').toLowerCase().replace(/[أإآٱ]/g, 'ا').replace(/ى/g, 'ي').replace(/ة/g, 'ه').replace(/[\u064B-\u0652\u0640\u200e\u200f]/g, '');
    s = s.replace(/[٠-٩]/g, function (c) { return String('٠١٢٣٤٥٦٧٨٩'.indexOf(c)); });
    return s.trim().split(/\s+/).map(function (w) {
      if (w.indexOf('ال') === 0 && w.length > 3) return w.substring(2);
      if (w.indexOf('al-') === 0 && w.length > 4) return w.substring(3);
      return w;
    }).filter(function (w) { return w !== 'al'; }).join(' ');
  }
  function loadShard(name, cb) {
    if (shardCache[name]) return cb(shardCache[name]);
    var xhr = new XMLHttpRequest();
    xhr.open('GET', 'cities/' + name, true);
    xhr.onload = function () { if (xhr.status === 200 || xhr.status === 0) { shardCache = {}; shardCache[name] = xhr.responseText; cb(xhr.responseText); } else cb(''); };
    xhr.onerror = function () { cb(''); };
    xhr.send();
  }
  function searchCity(qRaw) {
    var q = norm(qRaw);
    if (q.length < 2) { cityResults = []; renderKeep(); return; }
    var shard = CITY_SHARDS[q.charAt(0)];
    if (!shard) { cityResults = []; renderKeep(); return; }
    loadShard(shard, function (txt) {
      if (norm(cityQuery) !== q) return;
      // الترتيب: اسم مطابق تمامًا، ثم اسم يبدأ بكلمة البحث (وكل قسم من الأكبر سكانًا)
      var top = [], exact = [], starts = [], pos = 0, needle = ' ' + q, whole = ' ' + q + ' ';
      while (true) {
        var at = txt.indexOf(q, pos);
        if (at < 0) break;
        var ls = txt.lastIndexOf('\n', at) + 1;
        var le = txt.indexOf('\n', at); if (le < 0) le = txt.length;
        var line = txt.substring(ls, le);
        pos = le + 1;
        var p = line.split('\t');
        if (p.length < 8) continue;
        var key = ' ' + p[0] + ' ';
        var c = { name: p[1], ar: p[2], cc: p[3], lat: +p[4], lng: +p[5], tz: CITY_TZ[+p[6]], pop: +p[7] };
        // المدينة التي اسمها نفس كلمة البحث بالضبط أولًا (المدينة ← المدينة المنورة)
        if (norm(p[2]) === q || norm(p[1]) === q) { if (top.length < 8) top.push(c); }
        else if (key.indexOf(whole) >= 0) { if (exact.length < 8) exact.push(c); }
        else if (key.indexOf(needle) >= 0 && starts.length < 8) starts.push(c);
      }
      // الاسم المطابق تمامًا يتقدم، إلا إذا كانت مدينة أكبر منه بكثير فيها نفس الكلمة (mecca ← مكة المكرمة)
      var full = function (x) { return String(x || '').toLowerCase().replace(/[أإآٱ]/g, 'ا').replace(/ى/g, 'ي').replace(/ة/g, 'ه').replace(/[\u064B-\u0652\u0640\u200e\u200f]/g, '').trim().replace(/\s+/g, ' '); };
      var qf = full(qRaw);
      // نفس الاسم بالضبط مع «ال» يتقدم (الرين ← الرين لا رين)
      top.forEach(function (c) { c._s = c.pop * (full(c.ar) === qf ? 1000000 : 100) + 1; });
      exact.forEach(function (c) { c._s = c.pop; });
      var out = top.concat(exact).sort(function (a, b) { return b._s - a._s; }).concat(starts).slice(0, 8);
      cityResults = out;
      renderKeep();
    });
  }
  // يعيد رسم القائمة مع إبقاء الكتابة في خانة المدينة
  function renderKeep() {
    var active = document.activeElement && document.activeElement.classList && document.activeElement.classList.contains('pin');
    var idx = active ? +document.activeElement.getAttribute('data-i') : -1;
    var caret = active ? document.activeElement.selectionStart : 0;
    renderPanel();
    if (idx >= 0) {
      var inp = document.querySelector('input[data-i="' + idx + '"]');
      if (inp) { inp.focus(); try { inp.setSelectionRange(caret, caret); } catch (e) {} editing = inp; }
    }
  }

  function openPanel() {
    panelEl.style.display = 'block';
    resetArmed = false;
    focus = hasCity() ? Math.min(focus, 99) : 2;
    renderPanel();
    tick();
  }
  function exitApp() {
    if (window.PalmSystem && PalmSystem.platformBack) PalmSystem.platformBack(); else window.close();
  }
  function closePanel(fromBack) {
    if (!hasCity()) { if (fromBack) exitApp(); else renderPanel(); return; }
    if (editing) { editing.blur(); editing = null; }
    panelEl.style.display = 'none';
    nightPauseUntil = Date.now() + 10 * 60000;
    tick();
  }
  function changed(rebuildNeeded) {
    saveCfg();
    nightPauseUntil = Date.now() + 10 * 60000;
    cacheKey = '';
    if (rebuildNeeded) rebuild();
    renderPanel();
    tick();
  }
  function adjust(x, dir) {
    if (x.t === 'choice') {
      var idx = 0;
      for (var i = 0; i < x.opts.length; i++) if (x.opts[i][0] === cfg[x.k]) idx = i;
      idx = (idx + (cfg.lang === 'ar' ? -dir : dir) + x.opts.length) % x.opts.length;
      cfg[x.k] = x.opts[idx][0];
      changed(['lang', 'orient', 'font'].indexOf(x.k) >= 0);
    } else if (x.t === 'num') {
      var v = (cfg[x.k] || 0) + (cfg.lang === 'ar' ? -dir : dir) * x.step;
      cfg[x.k] = Math.max(x.min, Math.min(x.max, v));
      changed(false);
    } else if (x.t === 'design') {
      var list = portrait() ? PORTRAIT : LAND, k = portrait() ? 'bgP' : 'bgL';
      var j = list.indexOf(curBg());
      j = (j + (cfg.lang === 'ar' ? -dir : dir) + list.length) % list.length;
      cfg[k] = list[j];
      changed(true);
    }
  }
  function activate(x, i) {
    if (x.t === 'text' || x.t === 'city') {
      var inp = document.querySelector('input[data-i="' + i + '"]');
      if (inp) { inp.focus(); editing = inp; }
    } else if (x.t === 'result') {
      var c = cityResults[x.i];
      cfg.c_lat = c.lat; cfg.c_lng = c.lng; cfg.c_tz = c.tz; cfg.c_name = c.name; cfg.c_ar = c.ar; cfg.c_cc = c.cc;
      cityResults = []; cityQuery = '';
      fmtCache = {};
      focus = 2;
      changed(false);
    } else if (x.t === 'btn') {
      if (x.a === 'close') closePanel();
      else if (x.a === 'demo') { if (!hasCity()) return; demoStart = Date.now(); closePanel(); nightPauseUntil = Date.now() + 10 * 60000; }
      else if (x.a === 'reset') {
        if (!resetArmed) { resetArmed = true; renderPanel(); return; }
        try { localStorage.removeItem('cfg'); } catch (e) {}
        loadCfg(); resetArmed = false; focus = 2; cityResults = []; cityQuery = '';
        rebuild(true); renderPanel();
      }
    } else if (x.t === 'choice' || x.t === 'num' || x.t === 'design') adjust(x, 1);
  }

  var K = { LEFT: 37, UP: 38, RIGHT: 39, DOWN: 40, OK: 13, BACK: 461, ESC: 27, BKSP: 8 };
  function onKey(ev) {
    var k = ev.keyCode;
    // أثناء الكتابة في خانة
    if (editing && document.activeElement === editing) {
      if (k === K.OK || k === K.UP || k === K.DOWN || k === K.BACK || k === K.ESC) {
        editing.blur(); editing = null;
        if (k === K.DOWN || k === K.OK) focus = Math.min(items.length - 1, focus + 1);
        if (k === K.UP) focus = Math.max(0, focus - 1);
        renderPanel();
        ev.preventDefault();
      }
      return;
    }
    if (!panelOpen()) {
      if (k === K.BACK || k === K.ESC) {
        ev.preventDefault();
        exitApp();
        return;
      }
      if (k === K.OK || k === K.UP || k === K.DOWN || k === K.LEFT || k === K.RIGHT || (k >= 403 && k <= 406) || k === 457) { openPanel(); ev.preventDefault(); }
      return;
    }
    ev.preventDefault();
    var x = items[focus];
    if (k === K.UP) { focus = Math.max(0, focus - 1); resetArmed = false; renderPanel(); }
    else if (k === K.DOWN) { focus = Math.min(items.length - 1, focus + 1); resetArmed = false; renderPanel(); }
    else if (k === K.LEFT) adjust(x, -1);
    else if (k === K.RIGHT) adjust(x, 1);
    else if (k === K.OK) activate(x, focus);
    else if (k === K.BACK || k === K.ESC) closePanel(true);
  }

  // ---------------- التشغيل ----------------
  function start() {
    loadCfg();
    view = $('view');
    panelEl = $('panel');
    view.appendChild(panelEl);
    document.addEventListener('keydown', onKey, true);
    // الماوس (ريموت ماجك): الضغط على الشاشة يفتح الإعدادات
    document.addEventListener('click', function (ev) {
      if (!panelOpen()) { openPanel(); return; }
      var row = ev.target.closest ? ev.target.closest('.prow') : null;
      if (row) {
        var i = Array.prototype.indexOf.call($('plist').children, row);
        if (i >= 0) { focus = i; var x = items[i]; if (x.t === 'text' || x.t === 'city') { renderPanel(); activate(items[i], i); } else activate(x, i); }
      }
    });
    window.addEventListener('resize', layout);
    document.addEventListener('visibilitychange', function () { if (!document.hidden) { keepAwake(); tick(); } });
    rebuild(true);
    keepAwake();
    setInterval(function () { if (keepVid && keepVid.paused) keepAwake(); }, 60000);
    if (!hasCity()) openPanel(); else showNotice(tr('hint'), 10000);
    setInterval(tick, 1000);
    animTicker();
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', start); else start();
})();
