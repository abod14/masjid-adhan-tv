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
            if (session.method == NanoHTTPD.Method.POST && (session.uri == "/up1" || session.uri == "/uplogo")) {
                return rawUpload(session)
            }
            val files = HashMap<String, String>()
            if (session.method == NanoHTTPD.Method.POST) {
                session.parseBody(files)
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
                    Sync.push(ctx)
                    redirect("/?saved=1" + (if (cityChanged) "&city=1" else ""))
                }
                uri == "/search" -> json(search(p["q"] ?: ""))
                uri == "/savecity" -> {
                    val m = HashMap<String, String>()
                    for (k in listOf("c_name", "c_ar", "c_cc", "c_lat", "c_lng", "c_tz")) p[k]?.let { m[k] = it }
                    Prefs.saveAll(ctx, m)
                    try {
                        Bus.onSaved?.invoke(true)
                    } catch (_: Exception) {
                    }
                    Sync.push(ctx)
                    json(if (Prefs.hasCity(ctx)) "{\"ok\":true}" else "{\"ok\":false}")
                }
                // صور المعرض والشعار
                uri == "/upload" -> {
                    var n = 0
                    for ((k, path) in files) {
                        if (k == "postData") continue
                        if (Media.addPhoto(ctx, java.io.File(path))) n++
                    }
                    notifySaved()
                    redirect("/?up=" + n + "#gal")
                }
                uri == "/logo" -> {
                    var ok = false
                    for ((k, path) in files) if (k != "postData" && Media.setLogo(ctx, java.io.File(path))) ok = true
                    notifySaved()
                    redirect("/?up=" + (if (ok) 1 else 0) + "#gal")
                }
                uri == "/gdel" -> {
                    val n = p["f"] ?: ""
                    if (Media.safeName(n)) java.io.File(Media.galDir(ctx), n).delete()
                    Media.version++
                    notifySaved()
                    redirect("/#gal")
                }
                uri == "/logodel" -> {
                    Media.logoFile(ctx).delete()
                    Media.version++
                    notifySaved()
                    redirect("/#gal")
                }
                uri.startsWith("/g/") -> {
                    val n = uri.removePrefix("/g/")
                    val f = java.io.File(Media.galDir(ctx), n)
                    if (Media.safeName(n) && f.isFile) fileResp(f) else NanoHTTPD.newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "")
                }
                uri == "/logo.img" -> {
                    val f = Media.logoFile(ctx)
                    if (f.isFile) fileResp(f) else NanoHTTPD.newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "")
                }
                // من الشاشة الرئيسية إلى هذه الشاشة
                uri == "/sync" -> {
                    val body = files["postData"] ?: ""
                    Prefs.import(ctx, org.json.JSONObject(body))
                    notifySaved()
                    json("{\"ok\":true}")
                }
                uri.startsWith("/thumb/") -> thumb(uri.removePrefix("/thumb/"))
                uri == "/favicon.ico" -> NanoHTTPD.newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "")
                else -> html(page(p["saved"] != null, p["city"] != null, p["ui"], p["up"]))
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

    // صورة واحدة يرسلها المتصفح بعد تصغيرها (JPEG مباشرة بدون نموذج)
    private fun rawUpload(session: IHTTPSession): Response {
        val len = (session.headers["content-length"] ?: "0").toLongOrNull() ?: 0L
        if (len <= 0 || len > Media.MAX_BYTES) return json("{\"ok\":false}")
        val tmp = java.io.File(ctx.cacheDir, "up_" + System.nanoTime() + ".jpg")
        try {
            val buf = ByteArray(16384)
            var left = len
            tmp.outputStream().use { out ->
                val inp = session.inputStream
                while (left > 0) {
                    val n = inp.read(buf, 0, minOf(buf.size.toLong(), left).toInt())
                    if (n < 0) break
                    out.write(buf, 0, n)
                    left -= n
                }
            }
            val ok = if (session.uri == "/uplogo") Media.setLogo(ctx, tmp) else Media.addPhoto(ctx, tmp)
            notifySaved()
            return json(if (ok) "{\"ok\":true}" else "{\"ok\":false}")
        } finally {
            tmp.delete()
        }
    }

    private fun notifySaved() {
        try {
            Bus.onSaved?.invoke(false)
        } catch (_: Exception) {
        }
    }

    private fun fileResp(f: java.io.File): Response {
        val bytes = f.readBytes()
        return NanoHTTPD.newFixedLengthResponse(Response.Status.OK, "image/jpeg", java.io.ByteArrayInputStream(bytes), bytes.size.toLong())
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

    private fun page(saved: Boolean, cityChanged: Boolean, ui: String?, up: String?): String {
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
        sb.append(".mini{margin-top:8px;padding:10px 18px;font-size:16px;border-radius:8px;border:0;background:#c9a24a;color:#14100c;}.del{display:block;color:#ff8a80;font-size:13px;margin-top:4px;}")
        sb.append(".ths{display:flex;flex-wrap:wrap;gap:10px;}.th{width:30%;text-align:center;font-size:13px;margin:0;}")
        sb.append(".th input{display:none;}.th img{width:100%;border-radius:8px;border:4px solid transparent;}.th input:checked+img{border-color:#c9a24a;}")
        sb.append("</style></head><body>")
        sb.append("<h1>" + esc(L.app(lang)) + " - " + t("p_title") + "</h1>")

        sb.append("<div class='note' style='margin-bottom:10px'>📺 " + esc(t("open_hint")) + "</div>")
        if (up != null) sb.append("<div class='ok'>" + t("p_up").replace("{n}", esc(up)) + "</div>")
        if (saved) sb.append("<div class='ok'>" + t("p_saved") + (if (cityChanged) "<br>" + esc(t("time_note")).replace("\n", "<br>") else "") + "</div>")
        sb.append("<div id='tb' class='bad'></div>")

        val saveBtn = "<button type='submit' class='mini'>" + t("p_save") + "</button>"
        sb.append("<form action='/save' method='post' novalidate>")
        sb.append("<input type='hidden' name='lang' value='" + lang + "'>")

        sb.append("<label>" + t("p_name") + "</label><input name='name' maxlength='60' value='" + esc(Prefs.name(ctx)) + "'>")

        // الإقامة أولًا لأنها أكثر ما يتغير
        sb.append("<h2>" + t("p_iq") + "</h2><div class='g'>")
        for (id in Prefs.defaultIqama.keys) {
            sb.append("<div><label>" + esc(T.prayer(lang, id)) + "</label><input type='number' inputmode='numeric' name='iq_" + id + "' min='0' max='120' value='" + Prefs.iqama(ctx, id) + "'></div>")
        }
        sb.append("</div>")

        sb.append("<label>" + t("p_ticker") + "</label><div class='note'>" + t("p_ticker_note") + "</div><textarea name='ticker' rows='4' maxlength='800'>" + esc(Prefs.ticker(ctx)) + "</textarea>")
        sb.append("<label>" + t("p_ann_until") + "</label><input type='date' name='ann_until' value='" + esc(Prefs.str(ctx, "ann_until")) + "'><div class='note'>" + t("p_until_note") + "</div>")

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

        sb.append(saveBtn + "</details><details><summary>" + t("s_look") + "</summary><label>" + t("p_orient") + "</label><select name='orient'>")
        val o = Prefs.orient(ctx)
        for (id in Prefs.orients) sb.append(opt(id, t("o_" + id), id == o))
        sb.append("</select>")

        sb.append("<label>" + t("p_font") + "</label><select name='font'>")
        val fc = Fonts.current(ctx)
        for (id in Fonts.ids(ctx)) sb.append(opt(id, Fonts.label(lang, id), id == fc))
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
        sb.append(saveBtn + "</details><details><summary>" + t("p_keep") + "</summary><select name='keep'>")
        val kp = Prefs.keep(ctx)
        sb.append(opt("0", t("off"), !kp))
        sb.append(opt("1", t("on"), kp))
        sb.append("</select><div class='note'>" + esc(t("p_keep_note")) + "</div>")

        sb.append(saveBtn + "</details><details><summary>" + t("p_pray") + "</summary>")
        sb.append("<label>" + t("p_praymin") + "</label><input type='number' inputmode='numeric' name='praymin' min='0' max='30' value='" + Prefs.prayMin(ctx) + "'>")

        sb.append(saveBtn + "</details><details><summary>" + t("s_adj") + "</summary><label>" + t("p_off") + "</label><div class='g'>")
        for (id in Prefs.offsetIds) {
            sb.append("<div><label>" + esc(T.prayer(lang, id)) + "</label><input type='number' inputmode='numeric' name='off_" + id + "' min='-60' max='60' value='" + Prefs.offset(ctx, id) + "'></div>")
        }
        sb.append("</div>")

        sb.append("<label>" + t("p_hadj") + "</label><select name='hadj'>")
        val ha = Prefs.hijriAdj(ctx)
        for (v in -2..2) sb.append(opt(v.toString(), (if (v > 0) "+" else "") + v, v == ha))
        sb.append("</select>")


        // الأذكار والإعلانات
        fun num(k: String, label: String) {
            val rg = Prefs.ints.getValue(k)
            sb.append("<label>" + label + "</label><input type='number' inputmode='numeric' name='" + k + "' min='" + rg.first + "' max='" + rg.second + "' value='" + Prefs.iv(ctx, k) + "'>")
        }
        fun yesno(k: String, label: String) {
            val v = Prefs.bv(ctx, k)
            sb.append("<label>" + label + "</label><select name='" + k + "'>" + opt("1", t("on"), v) + opt("0", t("off"), !v) + "</select>")
        }
        sb.append(saveBtn + "</details><details><summary>" + t("s_adhkar") + "</summary>")
        num("adhkar", t("p_adhkar"))

        // الصور والشعار
        sb.append(saveBtn + "</details><details id='gal'" + (if (up != null) " open" else "") + "><summary>" + t("s_gal") + "</summary>")
        sb.append("<div class='note'>" + esc(t("p_gal_note")) + "</div>")
        num("gal_after", t("p_gal_after"))
        num("gal_every", t("p_gal_every"))
        num("gal_secs", t("p_gal_secs"))
        num("gal_stop", t("p_gal_stop"))
        sb.append("<div class='ok'>" + esc(t(if (Prefs.portrait(ctx)) "p_size_p" else "p_size_l")) + "</div>")
        sb.append("<label>" + t("p_gal_add") + "</label><input type='file' id='fimg' accept='image/*' multiple>")
        sb.append("<button type='button' class='mini' onclick=\"up('fimg','/up1')\">" + t("p_upload") + "</button><div id='ust' class='note'></div>")
        val ph = Media.photos(ctx)
        sb.append("<div class='note'>" + ph.size + " / " + Media.MAX_PHOTOS + "</div><div class='ths'>")
        for (f in ph) {
            sb.append("<div class='th'><img src='/g/" + f.name + "'><a class='del' href='/gdel?f=" + f.name + "'>" + t("p_del") + "</a></div>")
        }
        sb.append("</div>")
        sb.append("<label>" + t("p_logo") + "</label>")
        sb.append("<div class='note'>" + esc(t("p_logo_note")) + "</div>")
        if (Media.logoFile(ctx).isFile) sb.append("<img src='/logo.img?" + Media.logoFile(ctx).lastModified() + "' style='max-height:90px'><br><a class='del' href='/logodel'>" + t("p_del") + "</a>")
        sb.append("<input type='file' id='flogo' accept='image/*'><button type='button' class='mini' onclick=\"up('flogo','/uplogo')\">" + t("p_upload") + "</button>")

        // الألوان
        sb.append(saveBtn + "</details><details><summary>" + t("s_colors") + "</summary>")
        for ((k, lb) in listOf("col_ad" to t("h_adhan"), "col_iq" to t("h_iqama"), "col_hl" to t("p_col_hl"))) {
            val cv = Prefs.str(ctx, k)
            sb.append("<label>" + lb + "</label><select name='" + k + "_def'>" + opt("1", t("p_col_def"), cv.isEmpty()) + opt("0", t("p_col_mine"), cv.isNotEmpty()) + "</select>")
            sb.append("<input type='color' name='" + k + "' value='" + (if (cv.isEmpty()) "#b3202a" else cv) + "' style='height:48px'>")
        }

        // رمضان
        sb.append(saveBtn + "</details><details><summary>" + t("s_rm") + "</summary>")
        yesno("rm_on", t("p_rm_on"))
        sb.append("<label>" + t("p_iq") + "</label><div class='g'>")
        for (id in Prefs.defaultIqama.keys) {
            sb.append("<div><label>" + esc(T.prayer(lang, id)) + "</label><input type='number' inputmode='numeric' name='rm_iq_" + id + "' min='0' max='120' value='" + Prefs.rmIqama(ctx, id) + "'></div>")
        }
        sb.append("</div><label>" + t("p_rm_note") + "</label><input name='rm_note' maxlength='200' value='" + esc(Prefs.str(ctx, "rm_note")) + "'>")

        // الشاشة الليلية
        sb.append(saveBtn + "</details><details><summary>" + t("s_night") + "</summary>")
        yesno("night", t("p_night"))
        num("night_from", t("p_night_from"))
        num("night_to", t("p_night_to"))
        sb.append("<div class='note'>" + esc(t("p_night_note")) + "</div>")

        // عدة شاشات
        sb.append(saveBtn + "</details><details><summary>" + t("s_subs") + "</summary>")
        sb.append("<div class='note'>" + esc(t("p_subs_note")) + "</div>")
        sb.append("<textarea name='subs' rows='3' dir='ltr' placeholder='192.168.1.21'>" + esc(Prefs.str(ctx, "subs")) + "</textarea>")

        sb.append(saveBtn + "</details><details><summary>" + t("p_lang") + "</summary><label>" + t("p_lang") + "</label><select name='lang2' onchange=\"location.href='/?ui='+this.value\">")
        for ((code, nm) in L.langs) sb.append(opt(code, nm, code == lang))
        sb.append("</select>")

        sb.append(saveBtn + "</details>")
        sb.append("<button class='btn' type='submit'>" + t("p_apply") + "</button>")
        sb.append("</form>")
        sb.append("<div class='note'>" + t("contact") + " <a href='mailto:sabt2@hotmail.com' dir='ltr'>sabt2@hotmail.com</a></div>")
        sb.append("<div class='note'>GeoNames (CC BY 4.0)</div>")

        // فحص وقت التلفزيون مقابل وقت الجوال
        sb.append("<script>")
        // اختيار صورة طولية أو عرضية يغيّر قائمة الاتجاه فوق مباشرة
        sb.append("(function(){var o=document.querySelector('select[name=orient]');if(!o)return;")
        sb.append("document.querySelectorAll('input[name=bgL]').forEach(function(r){r.addEventListener('change',function(){o.value='land';});});")
        sb.append("document.querySelectorAll('input[name=bgP]').forEach(function(r){r.addEventListener('change',function(){if(o.value=='land')o.value='portR';});});})();")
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
        sb.append("document.getElementById('res').innerHTML='';document.getElementById('q').value='';")
        // حفظ المدينة فورًا بدون انتظار زر الحفظ
        sb.append("var b=new URLSearchParams();b.append('c_name',x.n);b.append('c_ar',x.ar);b.append('c_cc',x.cc);b.append('c_lat',x.lat);b.append('c_lng',x.lng);b.append('c_tz',x.tz);")
        sb.append("fetch('/savecity',{method:'POST',body:b}).then(function(r){return r.text();}).then(function(){document.getElementById('sel').innerText='✓ '+((AR&&x.ar)?x.ar:x.n)+' - '+x.cn+' — " + t("p_city_saved").replace("'", "") + "';});}")
        sb.append("function up(id,url){var fs=document.getElementById(id).files;var st=document.getElementById('ust');if(!fs||!fs.length){return;}var i=0;")
        sb.append("var fm=document.querySelector('form');fetch('/save',{method:'POST',body:new URLSearchParams(new FormData(fm))}).then(function(){one();}).catch(function(){one();});")
        sb.append("function one(){if(i>=fs.length){location.href='/?up='+fs.length+'#gal';return;}st.innerText=(i+1)+' / '+fs.length+' ...';")
        sb.append("var img=new Image();var u=URL.createObjectURL(fs[i]);img.onload=function(){var m=1920,w=img.naturalWidth,h=img.naturalHeight,k=Math.min(1,m/Math.max(w,h));")
        sb.append("var c=document.createElement('canvas');c.width=Math.round(w*k);c.height=Math.round(h*k);c.getContext('2d').drawImage(img,0,0,c.width,c.height);URL.revokeObjectURL(u);")
        sb.append("c.toBlob(function(b){fetch(url,{method:'POST',headers:{'Content-Type':'image/jpeg'},body:b}).then(function(r){return r.text();}).then(function(){i++;one();}).catch(function(e){st.innerText='خطأ: '+e;});},'image/jpeg',0.85);};")
        sb.append("img.onerror=function(){st.innerText='?';i++;one();};img.src=u;}}")
        sb.append("</script></body></html>")
        return sb.toString()
    }
}
