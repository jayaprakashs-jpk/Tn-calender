package com.tamilnaatkaatti.pro.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.tamilnaatkaatti.pro.data.prefs.AppLanguage
import com.tamilnaatkaatti.pro.engine.calendar.CalendarEvent
import com.tamilnaatkaatti.pro.engine.panchangam.DayPanchangam
import com.tamilnaatkaatti.pro.engine.panchangam.TamilWeekday
import com.tamilnaatkaatti.pro.notify.DayText
import com.tamilnaatkaatti.pro.ui.common.Fmt
import com.tamilnaatkaatti.pro.ui.i18n.S
import com.tamilnaatkaatti.pro.ui.i18n.text
import com.tamilnaatkaatti.pro.ui.theme.SheetPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Draws the daily sheet straight onto a 1080 x 1600 bitmap with android.graphics.
 * Drawing by hand (not screen capture) keeps the image sharp and the same on every phone.
 */
object ShareCardRenderer {
    const val WIDTH = 1080
    const val HEIGHT = 1600

    fun render(p: DayPanchangam, events: List<CalendarEvent>, lang: AppLanguage, pal: SheetPalette): Bitmap {
        val bmp = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paper = pal.paper.toArgb()
        val header = pal.header.toArgb()
        val accent = pal.accent.toArgb()
        val ink = pal.ink.toArgb()
        val muted = pal.mutedInk.toArgb()
        val holiday = pal.holiday.toArgb()
        val good = pal.good.toArgb()
        val bad = pal.bad.toArgb()

        c.drawColor(paper)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 10f; color = accent }
        c.drawRoundRect(RectF(20f, 20f, WIDTH - 20f, HEIGHT - 20f), 40f, 40f, stroke)

        fill.color = header
        c.drawRoundRect(RectF(30f, 30f, WIDTH - 30f, 190f), 32f, 32f, fill)
        c.drawRect(30f, 120f, WIDTH - 30f, 190f, fill)

        fun text(s: String, x: Float, y: Float, size: Float, color: Int, bold: Boolean = false, align: Paint.Align = Paint.Align.CENTER) {
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size
                this.color = color
                typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                textAlign = align
            }
            c.drawText(s, x, y, tp)
        }

        fun block(s: String, top: Float, size: Float, color: Int, bold: Boolean = false): Float {
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size
                this.color = color
                typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            }
            val width = WIDTH - 160
            val layout = StaticLayout.Builder.obtain(s, 0, s.length, tp, width)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(6f, 1f)
                .build()
            c.save()
            c.translate(80f, top)
            layout.draw(c)
            c.restore()
            return top + layout.height
        }

        val cx = WIDTH / 2f
        text("${p.tamilDate.yearName.text(lang)} ${S.year.text(lang)}", 70f, 128f, 46f, pal.onHeader.toArgb(), bold = true, align = Paint.Align.LEFT)
        text(p.weekday.text(lang), WIDTH - 70f, 128f, 46f, accent, bold = true, align = Paint.Align.RIGHT)

        text("${p.tamilDate.month.text(lang)} ${p.tamilDate.day}", cx, 300f, 84f, header, bold = true)
        val red = p.weekday == TamilWeekday.SUNDAY || events.any { it.holiday }
        text(p.date.dayOfMonth.toString(), cx, 560f, 300f, if (red) holiday else ink, bold = true)
        text("${Fmt.monthName(p.date.monthValue, lang)} ${p.date.year}", cx, 650f, 60f, ink, bold = true)
        text("${p.paksha.text(lang)} · ${p.tithiAtSunrise.text(lang)} · ${p.nakshatraAtSunrise.text(lang)}", cx, 730f, 40f, muted)

        var y = 780f
        if (events.isNotEmpty()) {
            y = block(events.joinToString("  ·  ") { it.text(lang) }, y, 42f, holiday, bold = true) + 20f
        }

        fill.color = accent
        c.drawRect(80f, y, WIDTH - 80f, y + 4f, fill)
        y += 40f

        fun row(label: String, value: String, valueColor: Int) {
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 40f; color = muted }
            c.drawText(label, 90f, y + 40f, tp)
            val vp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 40f; color = valueColor; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.RIGHT }
            value.split('\n').forEachIndexed { i, line -> c.drawText(line, WIDTH - 90f, y + 40f + i * 50f, vp) }
            y += 70f + (value.count { it == '\n' } * 50f)
        }

        row(S.nallaNeram.text(lang), Fmt.spans(p.nallaNeramMorning + p.nallaNeramEvening, lang), good)
        row(S.rahuKalam.text(lang), Fmt.span(p.rahuKalam, lang), bad)
        row(S.yamagandam.text(lang), Fmt.span(p.yamagandam, lang), bad)
        row(S.kuligai.text(lang), Fmt.span(p.kuligai, lang), ink)
        row(S.soolam.text(lang), "${p.soolam.direction.text(lang)} · ${S.parigaram.text(lang)}: ${p.soolam.parigaram.text(lang)}", ink)
        row(S.sunrise.text(lang), Fmt.time(p.sunrise, lang), ink)

        text("${S.appName.text(lang)} · ${p.location.text(lang)}", cx, HEIGHT - 60f, 34f, muted)
        return bmp
    }
}

object ShareHelper {
    /** Renders the card, saves it in the app cache and opens the Android share sheet. */
    suspend fun shareDailySheet(context: Context, p: DayPanchangam, events: List<CalendarEvent>, lang: AppLanguage, pal: SheetPalette) {
        val file = withContext(Dispatchers.Default) {
            val bmp = ShareCardRenderer.render(p, events, lang, pal)
            val dir = File(context.cacheDir, "share").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val out = File(dir, "naatkaatti_${p.date}.png")
            withContext(Dispatchers.IO) {
                FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
            bmp.recycle()
            out
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, DayText.title(p, lang) + "\n" + DayText.body(p, events, lang))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, S.shareSheet.text(lang)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
