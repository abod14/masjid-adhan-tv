package com.masjidscreen.test

import android.content.Context
import fi.iki.elonen.NanoHTTPD
import fi.iki.elonen.NanoHTTPD.IHTTPSession
import fi.iki.elonen.NanoHTTPD.Response

// سيرفر صغير داخل التلفزيون: الجوال (على نفس الواي فاي) يفتح صفحة الضبط بمسح الباركود
// لا يوجد رمز دخول: الباركود لا يظهر إلا لمن يفتح الإعدادات بريموت التلفزيون
class SetupServer(private val ctx: Context) : NanoHTTPD(PORT) {

    companion object {
        const val PORT = 8090
    }

    override fun serve(session: IHTTPSession): Response {
        return try {
            if (session.method == NanoHTTPD.Method.POST) {
                session.parseBody(HashMap<String, String>())
            }
            @Suppress("DEPRECATION")
            val p = session.parms
            val uri = session.uri
            when {
                uri == "/save" -> {
                    Prefs.saveAll(ctx, p)
                    val cityChanged = !p["c_lat"].isNullOrEmpty()
                    try {
                        Bus.onSaved?.invoke(cityChanged)
                    } catch (_: Exception) {
                    }
                    redirect("/?saved=1" + (if (cityChanged) "&city=1" else ""))
                }
                uri == "/search" -> json(search(p["q"] ?: ""))
                uri.startsWith("/thumb/") -> thumb(uri.removePrefix("/thumb/"))
                uri == "/favicon.ico" -> NanoHTTPD.newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "")
                else -> html(page(p["saved"] != null, p["city"] != null, p["ui"]))
            }
        } catch (e: Exception) {
            NanoHTTPD.newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain; charset=utf-8", "error: " + e.message)
        }
    }

    private fun search(q: String): String {
        return try {
            val arr = org.json.JSONArray()
            for (pl in CityDb.search(ctx, q)) {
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
            arr.toString()
        } catch (e: Throwable) {
            val o = org.json.JSONObject()
            o.put("error", e.toString())
            o.toString()
        }
    }

    private fun thumb(name: String): Response {
        val id = name.removeSuffix(".jpg")
        if (!Designs.portraitIds.contains(id) && !Designs.landIds.contains(id)) {
            return NanoHTTPD.newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "")
        }
        val bytes = ctx.assets.open("thumb/" + id + ".jpg").use { it.readBytes() }
        val r = NanoHTTPD.newFixedLengthResponse(Response.Status.OK, "image/jpeg", java.io.ByteArrayInputStream(bytes), bytes.size.toLong())
        r.addHeader("Cache-Control", "max-age=86400")
        return r
    }

    private fun json(body: String): Response =
        NanoHTTPD.newFixedLengthResponse(Response.Status.OK, "application/json; charset=utf-8", body)

    private fun html(body: String): Response =
        NanoHTTPD.newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", body)

    private fun redirect(to: String): Response {
        val r = NanoHTTPD.newFixedLengthResponse(Response.Status.REDIRECT_SEE_OTHER, "text/plain; charset=utf-8", "")
        r.addHeader("Location", to)
        return r
    }

    private fun esc(s: String): String =
        s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("'", "&#39;").replace("\"", "&quot;")

    private fun opt(value: String, label: String, selected: Boolean): String =
        "<option value='" + esc(value) + "'" + (if (selected) " selected" else "") + ">" + esc(label) + "</option>"

    private fun page(saved: Boolean, cityChanged: Boolean, ui: String?): String {
        val lang = if (ui != null && L.langs.containsKey(ui)) ui else Prefs.lang(ctx)
        fun t(k: String) = T.t(lang, k)
        val rtl = L.isRtl(lang)
        val cityLabel = if (Prefs.hasCity(ctx)) Prefs.cityName(ctx) + " - " + Prefs.countryName(ctx) else T.t(lang, "no_city")

        val sb = StringBuilder()
        sb.append("<!DOCTYPE html><html lang='" + lang + "' dir='" + (if (rtl) "rtl" else "ltr") + "'><head><meta charset='utf-8'>")
        sb.append("<meta name='viewport' content='width=device-width,initial-scale=1'>")
        sb.append("<title>" + esc(L.app(lang)) + "</title><style>")
        sb.append("body{font-family:sans-serif;background:#14100c;color:#f6ecd6;margin:0;padding:18px 18px 90px;}")
        sb.append("h1{font-size:22px;margin:0 0 14px;color:#e0b64e;}h2{font-size:18px;margin:28px 0 6px;color:#e0b64e;border-top:1px solid #3a2e22;padding-top:16px;}")
        sb.append("label{display:block;margin:14px 0 6px;font-size:16px;}")
        sb.append("select,input,textarea{width:100%;box-sizing:border-box;padding:12px;font-size:17px;border-radius:8px;border:0;}")
        sb.append(".g{display:grid;grid-template-columns:1fr 1fr;gap:8px 12px;}.g label{margin:6px 0 4px;}")
        sb.append(".btn{position:fixed;left:12px;right:12px;bottom:12px;padding:16px;font-size:20px;border-radius:12px;border:0;background:#c9a24a;color:#14100c;font-weight:bold;}")
        sb.append(".ok{background:#1d4d33;color:#fff;padding:12px;border-radius:8px;margin-bottom:12px;}")
        sb.append(".bad{background:#7a1f1f;color:#fff;padding:12px;border-radius:8px;margin-bottom:12px;display:none;}")
        sb.append(".note{font-size:14px;color:#cdb98f;margin-top:4px;}")
        sb.append(".it{background:#2a2018;padding:12px;margin-top:6px;border-radius:8px;font-size:16px;}")
        sb.append("details{background:#201812;border-radius:10px;margin-top:12px;padding:4px 14px 12px;}summary{font-size:18px;color:#e0b64e;padding:12px 0;cursor:pointer;}")
        sb.append(".ths{display:flex;flex-wrap:wrap;gap:10px;}.th{width:30%;text-align:center;font-size:13px;margin:0;}")
        sb.append(".th input{display:none;}.th img{width:100%;border-radius:8px;border:4px solid transparent;}.th input:checked+img{border-color:#c9a24a;}")
        sb.append("</style></head><body>")
        sb.append("<h1>" + esc(L.app(lang)) + " - " + t("p_title") + "</h1>")

        if (saved) sb.append("<div class='ok'>" + t("p_saved") + (if (cityChanged) "<br>" + esc(t("time_note")).replace("\n", "<br>") else "") + "</div>")
        sb.append("<div id='tb' class='bad'></div>")

        sb.append("<form action='/save' method='post'>")
        sb.append("<input type='hidden' name='lang' value='" + lang + "'>")

        sb.append("<label>" + t("p_name") + "</label><input name='name' maxlength='60' value='" + esc(Prefs.name(ctx)) + "'>")

        // الإقامة أولًا لأنها أكثر ما يتغير
        sb.append("<h2>" + t("p_iq") + "</h2><div class='g'>")
        for (id in Prefs.defaultIqama.keys) {
            sb.append("<div><label>" + esc(T.prayer(lang, id)) + "</label><input type='number' inputmode='numeric' name='iq_" + id + "' min='0' max='120' value='" + Prefs.iqama(ctx, id) + "'></div>")
        }
        sb.append("</div>")

        sb.append("<label>" + t("p_ticker") + "</label><textarea name='ticker' rows='2' maxlength='300'>" + esc(Prefs.ticker(ctx)) + "</textarea>")

        sb.append("<details" + (if (Prefs.hasCity(ctx)) "" else " open") + "><summary>" + t("s_city") + "</summary>")
        sb.append("<div id='sel' class='ok'>" + esc(cityLabel) + "</div>")
        sb.append("<input id='q' type='text' placeholder='" + esc(t("p_search")) + "' oninput='s()' onkeydown='if(event.keyCode==13){return false;}'>")
        sb.append("<div id='res'></div>")
        for (f in listOf("c_name", "c_ar", "c_cc", "c_lat", "c_lng", "c_tz")) sb.append("<input type='hidden' name='" + f + "' id='" + f + "'>")
        sb.append("<div class='note'>" + esc(t("p_note")) + "</div>")

        sb.append("<label>" + t("p_method") + "</label><select name='method'>")
        val curMethod = Prefs.method(ctx)
        for (id in Prefs.methods.keys) sb.append(opt(id, Prefs.methodLabel(lang, id), id == curMethod))
        sb.append("</select>")

        sb.append("</details><details><summary>" + t("s_look") + "</summary><label>" + t("p_orient") + "</label><select name='orient'>")
        val o = Prefs.orient(ctx)
        for (id in Prefs.orients) sb.append(opt(id, t("o_" + id), id == o))
        sb.append("</select>")

        sb.append("<label>" + t("p_bgP") + "</label><div class='ths'>")
        val bp = Prefs.bgP(ctx)
        for (id in Designs.portraitIds) {
            sb.append("<label class='th'><input type='radio' name='bgP' value='" + id + "'" + (if (id == bp) " checked" else "") + "><img src='/thumb/" + id + ".jpg'><div>" + esc(Designs.label(lang, id)) + "</div></label>")
        }
        sb.append("</div>")
        sb.append("<label>" + t("p_bgL") + "</label><div class='ths'>")
        val bl = Prefs.bgL(ctx)
        for (id in Designs.landIds) {
            sb.append("<label class='th'><input type='radio' name='bgL' value='" + id + "'" + (if (id == bl) " checked" else "") + "><img src='/thumb/" + id + ".jpg'><div>" + esc(Designs.label(lang, id)) + "</div></label>")
        }
        sb.append("</div>")

        sb.append("<label>" + t("p_clock") + "</label><select name='h12'>" + opt("1", t("p_12"), Prefs.h12(ctx)) + opt("0", t("p_24"), !Prefs.h12(ctx)) + "</select>")
        sb.append("</details><details><summary>" + t("p_keep") + "</summary><select name='keep'>")
        val kp = Prefs.keep(ctx)
        sb.append(opt("0", t("off"), !kp))
        sb.append(opt("1", t("on"), kp))
        sb.append("</select><div class='note'>" + esc(t("p_keep_note")) + "</div>")

        sb.append("</details><details><summary>" + t("p_pray") + "</summary>")
        sb.append("<label>" + t("p_praymin") + "</label><input type='number' inputmode='numeric' name='praymin' min='0' max='30' value='" + Prefs.prayMin(ctx) + "'>")
        sb.append("<label>" + t("p_praymsg") + "</label><input name='praymsg' maxlength='120' value='" + esc(Prefs.prayMsg(ctx)) + "'>")

        sb.append("</details><details><summary>" + t("s_adj") + "</summary><label>" + t("p_off") + "</label><div class='g'>")
        for (id in Prefs.offsetIds) {
            sb.append("<div><label>" + esc(T.prayer(lang, id)) + "</label><input type='number' inputmode='numeric' name='off_" + id + "' min='-60' max='60' value='" + Prefs.offset(ctx, id) + "'></div>")
        }
        sb.append("</div>")

        sb.append("<label>" + t("p_hadj") + "</label><select name='hadj'>")
        val ha = Prefs.hijriAdj(ctx)
        for (v in -2..2) sb.append(opt(v.toString(), (if (v > 0) "+" else "") + v, v == ha))
        sb.append("</select>")


        sb.append("</details><details><summary>" + t("p_lang") + "</summary><label>" + t("p_lang") + "</label><select name='lang2' onchange=\"location.href='/?ui='+this.value\">")
        for ((code, nm) in L.langs) sb.append(opt(code, nm, code == lang))
        sb.append("</select>")

        sb.append("</details>")
        sb.append("<button class='btn' type='submit'>" + t("p_save") + "</button>")
        sb.append("</form>")
        sb.append("<div class='note'>GeoNames (CC BY 4.0)</div>")

        // فحص وقت التلفزيون مقابل وقت الجوال
        sb.append("<script>")
        sb.append("var TV=" + System.currentTimeMillis() + ";var df=Math.round(Math.abs(Date.now()-TV)/60000);")
        sb.append("if(df>=2){var b=document.getElementById('tb');b.innerText='" + t("p_timebad").replace("'", "") + "'.replace('{n}',df);b.style.display='block';}")
        sb.append("var t;var R=[];var AR=" + (lang == "ar") + ";")
        sb.append("function s(){clearTimeout(t);t=setTimeout(function(){")
        sb.append("var q=document.getElementById('q').value;")
        sb.append("if(q.length<2){document.getElementById('res').innerHTML='';return;}")
        sb.append("document.getElementById('res').innerHTML='<div class=note>...</div>';")
        sb.append("fetch('/search?q='+encodeURIComponent(q)).then(function(r){return r.json();}).then(function(a){")
        sb.append("if(a.error){document.getElementById('res').innerHTML='<div class=note>'+a.error+'</div>';return;}")
        sb.append("R=a;var h='';")
        sb.append("for(var i=0;i<a.length;i++){var x=a[i];var nm=(AR&&x.ar)?(x.ar+' ('+x.n+')'):x.n;")
        sb.append("h+='<div class=it onclick=pick('+i+')>'+nm+' - '+x.cn+'</div>';}")
        sb.append("if(a.length==0){h='<div class=note>-</div>';}")
        sb.append("document.getElementById('res').innerHTML=h;});},350);}")
        sb.append("function pick(i){var x=R[i];")
        sb.append("document.getElementById('c_name').value=x.n;document.getElementById('c_ar').value=x.ar;")
        sb.append("document.getElementById('c_cc').value=x.cc;document.getElementById('c_lat').value=x.lat;")
        sb.append("document.getElementById('c_lng').value=x.lng;document.getElementById('c_tz').value=x.tz;")
        sb.append("document.getElementById('sel').innerText='✓ '+((AR&&x.ar)?x.ar:x.n)+' - '+x.cn;")
        sb.append("document.getElementById('res').innerHTML='';document.getElementById('q').value='';}")
        sb.append("</script></body></html>")
        return sb.toString()
    }
}
