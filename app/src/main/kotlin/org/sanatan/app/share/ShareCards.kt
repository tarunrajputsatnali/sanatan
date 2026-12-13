package org.sanatan.app.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.sanatan.app.R
import org.sanatan.app.data.AppSettings
import org.sanatan.app.ui.Format
import org.sanatan.core.festival.Observance
import org.sanatan.core.i18n.Lang
import org.sanatan.core.i18n.Names
import org.sanatan.core.panchang.DayPanchang
import org.sanatan.core.panchang.MuhuratKind
import java.io.File
import java.io.FileOutputStream

/** Share a day's Panchang or a festival as an image card plus a short text, through the share sheet. */
object ShareCards {
    private const val W = 1080

    suspend fun shareDay(ctx: Context, s: AppSettings, p: DayPanchang, obs: List<Observance>) {
        val f = Format(s)
        val hi = s.lang == Lang.HI
        val place = if (hi) s.place.nameHi ?: s.place.name else s.place.name
        val lines = ArrayList<Pair<String, String>>()
        fun limb(label: String, v: String, end: kotlin.time.Instant) =
            lines.add(label to (if (hi) "$v ${f.timeOn(end, p.date)} तक" else "$v until ${f.timeOn(end, p.date)}"))
        limb(f.str.tithi, "${Names.paksha(p.tithi.paksha, s.lang)} ${Names.tithi(p.tithi, s.lang)}", p.tithis.first().end)
        limb(f.str.nakshatra, Names.nakshatra(p.nakshatras.first().value, s.lang), p.nakshatras.first().end)
        limb(f.str.yoga, Names.yoga(p.yogas.first().value, s.lang), p.yogas.first().end)
        limb(f.str.karana, Names.karana(p.karanas.first().value, s.lang), p.karanas.first().end)
        p.sunrise?.let { sr -> p.sunset?.let { ss -> lines.add("${f.str.sunrise} / ${f.str.sunset}" to "${f.time(sr)} / ${f.time(ss)}") } }
        p.muhurats.firstOrNull { it.kind == MuhuratKind.RAHU_KAAL }?.let { lines.add(Names.muhurat(it.kind, s.lang) to f.range(it.start, it.end)) }
        p.muhurats.firstOrNull { it.kind == MuhuratKind.ABHIJIT }?.let { lines.add(Names.muhurat(it.kind, s.lang) to f.range(it.start, it.end)) }
        val festivals = obs.filter { it.recurring?.name != "PANCHAK" }.map { if (hi) it.nameHi else it.nameEn }
        val title = f.longDate(p.date)
        val subtitle = "${f.hinduMonth(p)} · ${f.samvat(p)}"
        val text = buildString {
            appendLine("${f.str.panchang} · $place")
            appendLine(title)
            appendLine(subtitle)
            festivals.forEach { appendLine("✦ $it") }
            lines.forEach { appendLine("${it.first}: ${it.second}") }
            append(if (hi) "— Calendar Chrono ऐप से · हर दिन में थोड़ा और अर्थ।" else "— from the Calendar Chrono app · A little more meaning in every day.")
        }
        val bmp = withContext(Dispatchers.Default) { card(ctx, title, subtitle, place, festivals, lines, hi) }
        send(ctx, bmp, text)
    }

    fun shareObservance(ctx: Context, s: AppSettings, o: Observance) {
        val f = Format(s)
        val hi = s.lang == Lang.HI
        val place = if (hi) s.place.nameHi ?: s.place.name else s.place.name
        val name = if (hi) o.nameHi else o.nameEn
        val date = f.longDate(o.date) + (o.endDate?.let { " – ${f.longDate(it)}" } ?: "")
        val lines = ArrayList<Pair<String, String>>()
        if (o.start != null && o.end != null && o.recurring?.name != "SANKRANTI") lines.add(f.str.tithiTime to "${f.timeOn(o.start!!, o.date)} – ${f.timeOn(o.end!!, o.date)}")
        if (o.paranaStart != null && o.paranaEnd != null) lines.add(f.str.parana to "${f.weekday(o.paranaStart!!)}, ${f.range(o.paranaStart!!, o.paranaEnd!!)}")
        val about = if (hi) o.aboutHi else o.aboutEn
        val text = buildString {
            appendLine(name); appendLine(date); appendLine(about)
            lines.forEach { appendLine("${it.first}: ${it.second}") }
            append(if (hi) "($place) — Calendar Chrono ऐप से · हर दिन में थोड़ा और अर्थ।" else "($place) — from the Calendar Chrono app · A little more meaning in every day.")
        }
        val bmp = card(ctx, name, date, place, listOf(about), lines, hi)
        send(ctx, bmp, text)
    }

    private fun card(ctx: Context, title: String, subtitle: String, place: String, highlights: List<String>, rows: List<Pair<String, String>>, hi: Boolean): Bitmap {
        val inter = runCatching { ResourcesCompat.getFont(ctx, R.font.inter_regular) }.getOrNull() ?: Typeface.DEFAULT
        val interBold = runCatching { ResourcesCompat.getFont(ctx, R.font.inter_semibold) }.getOrNull() ?: Typeface.DEFAULT_BOLD
        fun tp(size: Float, color: Int, bold: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size; this.color = color; typeface = if (bold) interBold else inter
        }
        fun layout(text: String, p: TextPaint, width: Int) =
            StaticLayout.Builder.obtain(text, 0, text.length, p, width).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(0f, 1.15f).build()

        val pad = 72
        val inner = W - pad * 2
        val titleL = layout(title, tp(60f, 0xFFFFFFFF.toInt(), true), inner)
        val subL = layout(subtitle, tp(38f, 0xFFDBEAFE.toInt()), inner)
        val hlL = highlights.map { layout("✦ $it", tp(38f, 0xFFE0ECFF.toInt(), true), inner) }
        val heroH = pad + titleL.height + 20 + subL.height + hlL.sumOf { it.height + 12 } + pad
        val labelP = tp(32f, 0xFF64748B.toInt())
        val valueP = tp(38f, 0xFF0F172A.toInt(), true)
        val rowLs = rows.map { layout(it.first, labelP, inner) to layout(it.second, valueP, inner) }
        val rowsH = rowLs.sumOf { it.first.height + it.second.height + 36 }
        val h = heroH + 48 + rowsH + 140

        val bmp = Bitmap.createBitmap(W, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFF5F8FD.toInt())
        val hero = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, W.toFloat(), heroH.toFloat(), intArrayOf(0xFF1E40AF.toInt(), 0xFF2563EB.toInt(), 0xFF3B82F6.toInt()), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        }
        c.drawRect(RectF(0f, 0f, W.toFloat(), heroH.toFloat()), hero)
        var y = pad.toFloat()
        fun draw(l: StaticLayout, x: Float = pad.toFloat()) { c.save(); c.translate(x, y); l.draw(c); c.restore(); y += l.height }
        draw(titleL); y += 20; draw(subL)
        for (l in hlL) { y += 12; draw(l) }
        y = heroH + 48f
        val card = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        c.drawRoundRect(RectF(pad / 2f, y - 24, W - pad / 2f, y + rowsH), 36f, 36f, card)
        for ((l, v) in rowLs) { draw(l); draw(v); y += 36 }
        val foot = tp(30f, 0xFF64748B.toInt())
        // Footer: the app icon, then the name with the city, and the tagline a little lighter.
        val icon = 68
        val iy = h - 118
        val iconBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(pad.toFloat(), iy.toFloat(), pad + icon.toFloat(), iy + icon.toFloat(), 0xFF0A63FF.toInt(), 0xFF0442C4.toInt(), Shader.TileMode.CLAMP)
        }
        c.drawRoundRect(RectF(pad.toFloat(), iy.toFloat(), pad + icon.toFloat(), iy + icon.toFloat()), 16f, 16f, iconBg)
        androidx.core.content.ContextCompat.getDrawable(ctx, R.drawable.ic_launcher_foreground)?.let { d ->
            // A quarter larger on each side, the way a launcher crops the layer.
            d.setBounds(pad - icon / 4, iy - icon / 4, pad + icon + icon / 4, iy + icon + icon / 4); d.draw(c)
        }
        val tx = pad + icon + 22f
        c.drawText((if (hi) "Calendar Chrono · $place" else "Calendar Chrono · $place"), tx, iy + 30f, foot)
        c.drawText(if (hi) "हर दिन में थोड़ा और अर्थ।" else "A little more meaning in every day.", tx, iy + 64f, tp(26f, 0xFF94A3B8.toInt()))
        return bmp
    }

    private fun send(ctx: Context, bmp: Bitmap, text: String) {
        val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, "sanatan.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, text)
            clipData = ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(intent, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
