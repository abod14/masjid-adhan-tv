package com.masjidscreen.test

import android.content.Context
import fi.iki.elonen.NanoHTTPD
import fi.iki.elonen.NanoHTTPD.IHTTPSession
import fi.iki.elonen.NanoHTTPD.Response

// سيرفر صغير داخل التلفزيون: الجوال (على نفس الواي فاي) يفتح هذه الصفحة بعد مسح الباركود
class SetupServer(
    private val ctx: Context,
    private val onTest: (Int, String?, Boolean) -> Unit
) : NanoHTTPD(PORT) {

    companion object {
        const val PORT = 8080
    }

    override fun serve(session: IHTTPSession): Response {
        return try {
            val p = session.parms
            if (session.uri == "/favicon.ico") {
                return NanoHTTPD.newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "")
            }
            // الرمز القصير من الباركود شرط لكل الصفحات
            if (Access.normalize(p["k"]) != Access.code) {
                Access.fail()
                val l0 = Prefs.lang(ctx)
                return NanoHTTPD.newFixedLengthResponse(
                    Response.Status.FORBIDDEN,
                    "text/html; charset=utf-8",
                    "<html dir='" + (if (L.isRtl(l0)) "rtl" else "ltr") + "'><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'></head>" +
                        "<body style='font-family:sans-serif;padding:24px;background:#0f1a14;color:#fff'>" +
                        "<h2>" + L.t(l0, "bad1") + "</h2>" +
                        "<p>" + L.t(l0, "bad2") + "</p></body></html>"
                )
            }
            when (session.uri) {
                "/save" -> {
                    Prefs.saveAll(ctx, p)
                    redirect("/?saved=1&k=" + Access.code)
                }
                "/search" -> {
                    var body = ""
                    try {
                        val arr = org.json.JSONArray()
                        for (pl in CityDb.search(ctx, p["q"] ?: "")) {
                            val o = org.json.JSONObject()
                            o.put("n", pl.name)
                            o.put("ar", pl.ar)
                            o.put("cc", pl.cc)
                            o.put("cn", java.util.Locale("", pl.cc).getDisplayCountry(java.util.Locale(Prefs.lang(ctx))))
                            o.put("lat", pl.lat)
                            o.put("lng", pl.lng)
                            o.put("tz", pl.tz)
                            o.put("pop", pl.pop)
                            arr.put(o)
                        }
                        body = arr.toString()
                    } catch (e: Throwable) {
                        // يظهر الخطأ في الصفحة بدل أن يبقى البحث صامتًا
                        val o = org.json.JSONObject()
                        o.put("error", e.toString())
                        body = o.toString()
                    }
                    NanoHTTPD.newFixedLengthResponse(
                        Response.Status.OK,
                        "application/json; charset=utf-8",
                        body
                    )
                }
                "/test" -> {
                    val delay = (p["delay"]?.toIntOrNull() ?: 0).coerceIn(0, 120)
                    onTest(delay, p["theme"], p["pin"] == "1")
                    redirect("/?test=" + delay + "&k=" + Access.code)
                }
                else -> html(page(p["saved"] != null, p["test"], p["ui"]))
            }
        } catch (e: Exception) {
            NanoHTTPD.newFixedLengthResponse(
                Response.Status.INTERNAL_ERROR,
                "text/plain; charset=utf-8",
                "error: " + e.message
            )
        }
    }

    private fun html(body: String): Response =
        NanoHTTPD.newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", body)

    private fun redirect(to: String): Response {
        val r = NanoHTTPD.newFixedLengthResponse(Response.Status.REDIRECT_SEE_OTHER, "text/plain; charset=utf-8", "")
        r.addHeader("Location", to)
        return r
    }

    private fun opt(value: String, label: String, selected: Boolean): String =
        "<option value='" + value + "'" + (if (selected) " selected" else "") + ">" + label + "</option>"

    private fun page(saved: Boolean, test: String?, ui: String?): String {
        val lang = if (ui != null && L.langs.containsKey(ui)) ui else Prefs.lang(ctx)
        fun t(k: String) = L.t(lang, k)
        val rtl = L.isRtl(lang)
        val cur = Prefs.city(ctx)
        val cityName = if (lang == "ar") cur.ar else cur.en
        val cityLabel = if (Prefs.hasCity(ctx)) cityName + " - " + Prefs.countryName(ctx) else t("none")
        val theme = Prefs.theme(ctx)
        val pos = Prefs.pos(ctx)
        val pin = Prefs.pin(ctx)
        val auto = Prefs.auto(ctx)
        val k = Access.code

        val sb = StringBuilder()
        sb.append("<!DOCTYPE html><html lang='" + lang + "' dir='" + (if (rtl) "rtl" else "ltr") + "'><head><meta charset='utf-8'>")
        sb.append("<meta name='viewport' content='width=device-width,initial-scale=1'>")
        sb.append("<title>" + L.app(lang) + " - " + t("setup_h") + "</title><style>")
        sb.append("body{font-family:sans-serif;background:#0f1a14;color:#fff;margin:0;padding:20px;}")
        sb.append("h1{font-size:22px;margin:0 0 16px;}h2{font-size:18px;margin:26px 0 4px;color:#ffd27a;}")
        sb.append("label{display:block;margin:16px 0 6px;font-size:16px;}")
        sb.append("select,input{width:100%;box-sizing:border-box;padding:12px;font-size:17px;border-radius:8px;border:0;}")
        sb.append(".btn{display:block;width:100%;box-sizing:border-box;text-align:center;padding:14px;margin-top:12px;")
        sb.append("font-size:18px;border-radius:10px;border:0;background:#0b6b3a;color:#fff;text-decoration:none;}")
        sb.append(".alt{background:#33443a;}")
        sb.append(".ok{background:#1d4d33;padding:10px;border-radius:8px;margin-bottom:12px;}")
        sb.append(".note{font-size:14px;color:#bcd;margin-top:4px;}")
        sb.append(".it{background:#1d2b24;padding:12px;margin-top:6px;border-radius:8px;font-size:16px;}")
        sb.append("</style></head><body>")
        sb.append("<h1>" + L.app(lang) + " - " + t("setup_h") + "</h1>")

        // تغيير لغة الصفحة فورًا (الحفظ الفعلي بزر حفظ)
        sb.append("<label>" + t("lang") + "</label><select id='ui' onchange=\"location.href='/?k=" + k + "&ui='+this.value\">")
        for ((code, name) in L.langs) sb.append(opt(code, name, code == lang))
        sb.append("</select>")

        if (saved) sb.append("<div class='ok'>" + t("saved") + "</div>")
        if (test != null) {
            if (test == "0") {
                sb.append("<div class='ok'>" + t("t_sent") + "</div>")
            } else {
                sb.append("<div class='ok'>" + t("t_after").replace("{n}", test) + "</div>")
            }
        }

        sb.append("<form action='/save' method='get'>")
        sb.append("<input type='hidden' name='k' value='" + k + "'>")
        sb.append("<input type='hidden' name='lang' value='" + lang + "'>")

        sb.append("<label>" + t("place") + "</label>")
        sb.append("<div id='sel' class='ok'>" + cityLabel + "</div>")
        sb.append("<label>" + t("search") + "</label>")
        sb.append("<input id='q' type='text' placeholder='" + t("search_ph") + "' oninput='s()' onkeydown='if(event.keyCode==13){return false;}'>")
        sb.append("<div id='res'></div>")
        sb.append("<input type='hidden' name='c_name' id='c_name'>")
        sb.append("<input type='hidden' name='c_ar' id='c_ar'>")
        sb.append("<input type='hidden' name='c_cc' id='c_cc'>")
        sb.append("<input type='hidden' name='c_lat' id='c_lat'>")
        sb.append("<input type='hidden' name='c_lng' id='c_lng'>")
        sb.append("<input type='hidden' name='c_tz' id='c_tz'>")
        sb.append("<div class='note'>" + t("village") + "</div>")

        sb.append("<label>" + t("method") + "</label><select name='method'>")
        val curMethod = Prefs.method(ctx)
        for (id in Prefs.methods.keys) sb.append(opt(id, Prefs.methodLabel(lang, id), id == curMethod))
        sb.append("</select>")

        sb.append("<label>" + t("theme") + "</label><select name='theme'>")
        for (id in Themes.labels.keys) sb.append(opt(id, Prefs.themeLabel(lang, id), id == theme))
        sb.append("</select>")

        sb.append("<label>" + t("auto") + "</label><select name='auto'>")
        sb.append(opt("1", t("auto_yes"), auto))
        sb.append(opt("0", t("auto_no"), !auto))
        sb.append("</select>")
        sb.append("<div class='note'>" + t("auto_note") + "</div>")

        sb.append("<label>" + t("pos") + "</label><select name='pos'>")
        sb.append(opt("top", t("top"), pos == "top"))
        sb.append(opt("bottom", t("bottom"), pos == "bottom"))
        sb.append("</select>")

        sb.append("<label>" + t("pin") + "</label><select name='pin'>")
        sb.append(opt("0", t("pin0"), !pin))
        sb.append(opt("1", t("pin1"), pin))
        sb.append("</select>")

        sb.append("<h2>" + t("iq_h") + "</h2>")
        for (id in PrayerCalc.names.keys) {
            sb.append("<label>" + t(id) + "</label>")
            sb.append("<input type='number' name='iq_" + id + "' min='1' max='90' value='" + Prefs.iqama(ctx, id) + "'>")
        }

        sb.append("<button class='btn' type='submit'>" + t("save") + "</button>")
        sb.append("</form>")

        sb.append("<h2>" + t("test_h") + "</h2>")
        sb.append("<a class='btn alt' href='/test?delay=0&k=" + k + "'>" + t("t_now") + "</a>")
        sb.append("<a class='btn alt' href='/test?delay=20&k=" + k + "'>" + t("t_20") + "</a>")
        sb.append("<a class='btn alt' href='/test?delay=20&pin=1&k=" + k + "'>" + t("t_pin") + "</a>")
        sb.append("<a class='btn alt' href='/test?delay=20&theme=ramadan&k=" + k + "'>" + t("t_ram") + "</a>")
        sb.append("<a class='btn alt' href='/test?delay=20&theme=eid&k=" + k + "'>" + t("t_eid") + "</a>")
        sb.append("<div class='note'>" + t("silent") + "</div>")
        sb.append("<div class='note'>" + t("geo") + "</div>")
        // بحث المدن: علامات الاقتباس مفردة، ولا توجد علامة الدولار
        sb.append("<script>")
        sb.append("var t;var R=[];var AR=" + (lang == "ar") + ";")
        sb.append("var T_SEARCHING='" + t("searching").replace("'", "") + "';var T_NORES='" + t("nores").replace("'", "") + "';")
        sb.append("var T_PICKED='" + t("picked").replace("'", "") + "';")
        sb.append("function s(){clearTimeout(t);t=setTimeout(function(){")
        sb.append("var q=document.getElementById('q').value;")
        sb.append("if(q.length<2){document.getElementById('res').innerHTML='';return;}")
        sb.append("document.getElementById('res').innerHTML='<div class=note>'+T_SEARCHING+'</div>';")
        sb.append("fetch('/search?k=" + k + "&q='+encodeURIComponent(q)).then(function(r){return r.json();}).then(function(a){")
        sb.append("if(a.error){document.getElementById('res').innerHTML='<div class=note>'+a.error+'</div>';return;}")
        sb.append("R=a;var h='';")
        sb.append("for(var i=0;i<a.length;i++){var x=a[i];")
        sb.append("var nm=(AR&&x.ar)?(x.ar+' ('+x.n+')'):x.n;")
        sb.append("h+='<div class=it onclick=pick('+i+')>'+nm+' - '+x.cn+' - '+x.pop+'</div>';}")
        sb.append("if(a.length==0){h='<div class=note>'+T_NORES+'</div>';}")
        sb.append("document.getElementById('res').innerHTML=h;}).catch(function(e){")
        sb.append("document.getElementById('res').innerHTML='<div class=note>'+e+'</div>';});},350);}")
        sb.append("function pick(i){var x=R[i];")
        sb.append("document.getElementById('c_name').value=x.n;document.getElementById('c_ar').value=x.ar;")
        sb.append("document.getElementById('c_cc').value=x.cc;document.getElementById('c_lat').value=x.lat;")
        sb.append("document.getElementById('c_lng').value=x.lng;document.getElementById('c_tz').value=x.tz;")
        sb.append("document.getElementById('sel').innerText=T_PICKED.replace('{x}',((AR&&x.ar)?x.ar:x.n)+' - '+x.cn);")
        sb.append("document.getElementById('res').innerHTML='';}")
        sb.append("</script>")
        sb.append("</body></html>")
        return sb.toString()
    }
}
