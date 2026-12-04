package com.masjidscreen.test

// نصوص نسخة المساجد (العربية والإنجليزية؛ بقية اللغات تأخذ الإنجليزية، وأسماء الصلوات من L)
object T {
    private val ar = mapOf(
        "next_adhan" to "باقي على أذان {p}",
        "next_iqama" to "باقي على إقامة {p}",
        "u_ms" to "دقيقة : ثانية",
        "u_hms" to "ساعة : دقيقة : ثانية",
        "am" to "صباحًا", "pm" to "مساءً",
        "h_prayer" to "الصلاة", "h_adhan" to "الأذان", "h_iqama" to "الإقامة",
        "sunrise" to "الشروق", "jumua" to "الجمعة",
        "default_name" to "مواقيت الصلاة",
        "scan" to "امسح الرمز بكاميرا الجوال لضبط الشاشة",
        "hint" to "إذا لم يعمل المسح: اكتب الرقم الذي أسفل الرمز في متصفح الجوال، فتفتح لك صفحة ضبط التطبيق.\nبشرط أن يكون جوالك على نفس الواي فاي.",
        "no_wifi" to "التلفزيون غير متصل بالواي فاي",
        "btn_city" to "اختيار المدينة بالريموت",
        "btn_orient" to "الاتجاه: {x}",
        "btn_bg" to "الخلفية: {x}",
        "btn_perm" to "السماح بالرجوع التلقائي",
        "btn_reset" to "إعادة الضبط من البداية",
        "btn_back" to "رجوع للشاشة",
        "btn_keep" to "الوضع الدائم: {x}",
        "on" to "مفعّل", "off" to "مطفأ",
        "p_keep" to "وضع شاشة المسجد الدائم",
        "p_keep_note" to "إذا فعّلته: إذا خرج أحد من التطبيق (زر البيت أو تطبيق آخر) يرجع وحده بعد 30 ثانية. مناسب لشاشة المسجد، ولا يُنصح به لتلفزيون البيت.",
        "reset_q" to "هل تريد مسح كل الإعدادات والبدء من جديد؟",
        "yes" to "نعم", "no" to "لا",
        "time_note" to "تأكد أن وقت التلفزيون وتاريخه مضبوطان حسب مدينتك.\nالإعدادات ← النظام ← التاريخ والوقت ← تلقائي",
        "o_land" to "عرضي", "o_portR" to "طولي ١", "o_portL" to "طولي ٢",
        "city_now" to "المدينة: {c}",
        "no_city" to "اختر المدينة من الجوال أو بالريموت",
        "perm_ok" to "الرجوع التلقائي مفعّل",
        "perm_no" to "الرجوع التلقائي غير مفعّل: اضغط «السماح بالرجوع التلقائي»",
        // صفحة الضبط في الجوال
        "p_title" to "ضبط الشاشة",
        "p_saved" to "تم الحفظ ✓",
        "p_timebad" to "تنبيه: وقت التلفزيون يختلف عن وقت جوالك بحوالي {n} دقيقة. اضبط التاريخ والوقت في التلفزيون على «تلقائي».",
        "p_name" to "اسم المسجد",
        "p_iq" to "الإقامة (دقائق بعد الأذان)",
        "p_ticker" to "شريط الإعلانات (اتركه فارغًا لإخفائه)",
        "p_city" to "المدينة",
        "p_search" to "ابحث عن مدينتك أو قريتك",
        "p_method" to "طريقة الحساب",
        "p_orient" to "اتجاه الشاشة",
        "p_bgP" to "الخلفية (طولي)",
        "p_bgL" to "الخلفية (عرضي)",
        "p_off" to "تصحيح الأوقات (دقائق، مثل 2 أو -1)",
        "p_hadj" to "تعديل التاريخ الهجري (أيام)",
        "p_pray" to "أثناء الصلاة",
        "p_praymin" to "مدة الشاشة السوداء بعد الإقامة (دقائق، 0 = بدون)",
        "p_praymsg" to "الرسالة أثناء الصلاة",
        "p_clock" to "نظام الساعة",
        "p_12" to "12 ساعة", "p_24" to "24 ساعة",
        "p_lang" to "اللغة",
        "p_save" to "حفظ",
        "s_city" to "المدينة وطريقة الحساب",
        "s_look" to "الشكل والخلفية",
        "s_adj" to "تصحيح الأوقات والتاريخ",
        "p_note" to "التطبيق يعمل على ساعة التلفزيون؛ تأكد أن تاريخه ووقته مضبوطان."
    )

    private val en = mapOf(
        "next_adhan" to "{p} adhan in",
        "next_iqama" to "{p} iqama in",
        "u_ms" to "min : sec",
        "u_hms" to "hr : min : sec",
        "am" to "AM", "pm" to "PM",
        "h_prayer" to "Prayer", "h_adhan" to "Adhan", "h_iqama" to "Iqama",
        "sunrise" to "Sunrise", "jumua" to "Jumuah",
        "default_name" to "Prayer Times",
        "scan" to "Scan the code with your phone camera to set up the screen",
        "hint" to "If scanning does not work: type the number below the code in your phone browser to open the setup page.\nYour phone must be on the same Wi-Fi.",
        "no_wifi" to "The TV is not connected to Wi-Fi",
        "btn_city" to "Choose city with remote",
        "btn_orient" to "Orientation: {x}",
        "btn_bg" to "Background: {x}",
        "btn_perm" to "Allow auto return",
        "btn_reset" to "Reset everything",
        "btn_back" to "Back to screen",
        "btn_keep" to "Always-on mode: {x}",
        "on" to "On", "off" to "Off",
        "p_keep" to "Always-on mosque screen",
        "p_keep_note" to "When on: if someone leaves the app (Home button or another app) it comes back by itself after 30 seconds. Good for a mosque screen, not for a home TV.",
        "reset_q" to "Erase all settings and start again?",
        "yes" to "Yes", "no" to "No",
        "time_note" to "Make sure the TV date and time are correct for your city.\nSettings > System > Date & time > Automatic",
        "o_land" to "Landscape", "o_portR" to "Portrait 1", "o_portL" to "Portrait 2",
        "city_now" to "City: {c}",
        "no_city" to "Choose the city from your phone or with the remote",
        "perm_ok" to "Auto return is on",
        "perm_no" to "Auto return is off: press \"Allow auto return\"",
        "p_title" to "Screen setup",
        "p_saved" to "Saved ✓",
        "p_timebad" to "Warning: the TV time differs from your phone by about {n} min. Set the TV date and time to Automatic.",
        "p_name" to "Mosque name",
        "p_iq" to "Iqama (minutes after adhan)",
        "p_ticker" to "Announcement bar (leave empty to hide)",
        "p_city" to "City",
        "p_search" to "Search your city or village",
        "p_method" to "Calculation method",
        "p_orient" to "Screen orientation",
        "p_bgP" to "Background (portrait)",
        "p_bgL" to "Background (landscape)",
        "p_off" to "Time corrections (minutes, e.g. 2 or -1)",
        "p_hadj" to "Hijri date correction (days)",
        "p_pray" to "During prayer",
        "p_praymin" to "Black screen after iqama (minutes, 0 = off)",
        "p_praymsg" to "Message during prayer",
        "p_clock" to "Clock format",
        "p_12" to "12 hours", "p_24" to "24 hours",
        "p_lang" to "Language",
        "p_save" to "Save",
        "s_city" to "City and calculation",
        "s_look" to "Look and background",
        "s_adj" to "Time and date corrections",
        "p_note" to "The app uses the TV clock; make sure its date and time are correct."
    )

    fun t(lang: String, key: String): String =
        (if (lang == "ar") ar[key] else en[key]) ?: en[key] ?: key

    // اسم الصلاة بلغة الواجهة
    fun prayer(lang: String, id: String): String =
        if (id == "sunrise" || id == "jumua") t(lang, id) else L.t(lang, id)

    // أرقام عربية هندية للتاريخ بالعربي
    fun arDigits(s: String): String {
        val sb = StringBuilder()
        for (ch in s) sb.append(if (ch in '0'..'9') ('٠' + (ch - '0')) else ch)
        return sb.toString()
    }
}
