package com.tamilnaatkaatti.pro.export

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream

/** Writes files to a place the user picked with the system file picker. */
object FileExport {
    suspend fun writeText(context: Context, uri: Uri, text: String) = withContext(Dispatchers.IO) {
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: error("Could not open the file for writing")
        out.use { it.write(text.toByteArray(Charsets.UTF_8)) }
    }

    suspend fun writePdf(context: Context, uri: Uri, report: PdfReport) = withContext(Dispatchers.IO) {
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: error("Could not open the file for writing")
        out.use { report.writeTo(it) }
    }
}

/**
 * A simple A4 report: title, info lines, a table that flows over pages, and a totals block.
 * Text goes through Android's own font stack, so Tamil is shaped correctly.
 */
class PdfReport(
    private val title: String,
    private val infoLines: List<String>,
    private val columns: List<Column>,
    private val rows: List<List<String>>,
    private val totals: List<Pair<String, String>>,
    private val footer: String,
) {
    /** [weight] shares the page width; [right] aligns numbers to the right. */
    data class Column(val header: String, val weight: Float, val right: Boolean = false)

    private val pageWidth = 595
    private val pageHeight = 842
    private val margin = 40f

    fun writeTo(out: OutputStream) {
        val doc = PdfDocument()
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 18f; typeface = Typeface.DEFAULT_BOLD; color = 0xFF8B1A1A.toInt() }
        val infoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 11f; color = 0xFF333333.toInt() }
        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 11f; typeface = Typeface.DEFAULT_BOLD; color = 0xFF000000.toInt() }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 10.5f; color = 0xFF111111.toInt() }
        val linePaint = Paint().apply { color = 0xFFBBBBBB.toInt(); strokeWidth = 0.6f }
        val totalWeight = columns.sumOf { it.weight.toDouble() }.toFloat()
        val usable = pageWidth - 2 * margin
        val widths = columns.map { usable * it.weight / totalWeight }
        val rowHeight = 18f

        var pageNo = 0
        var page: PdfDocument.Page? = null
        var y = 0f

        fun fit(text: String, paint: Paint, width: Float): String {
            if (paint.measureText(text) <= width - 4) return text
            var t = text
            while (t.isNotEmpty() && paint.measureText("$t…") > width - 4) t = t.dropLast(1)
            return "$t…"
        }

        fun drawRow(cells: List<String>, paint: Paint) {
            val canvas = page!!.canvas
            var x = margin
            cells.forEachIndexed { i, raw ->
                val w = widths[i]
                val text = fit(raw, paint, w)
                if (columns[i].right) canvas.drawText(text, x + w - 2 - paint.measureText(text), y, paint)
                else canvas.drawText(text, x + 2, y, paint)
                x += w
            }
            canvas.drawLine(margin, y + 5, pageWidth - margin, y + 5, linePaint)
            y += rowHeight
        }

        fun newPage() {
            page?.let { doc.finishPage(it) }
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNo).create())
            val canvas = page!!.canvas
            y = margin + 10
            canvas.drawText(title, margin, y, titlePaint)
            y += 22
            if (pageNo == 1) {
                infoLines.forEach { canvas.drawText(it, margin, y, infoPaint); y += 15 }
                y += 6
            }
            drawRow(columns.map { it.header }, headPaint)
            canvas.drawText("$footer · $pageNo", margin, pageHeight - 20f, infoPaint)
        }

        newPage()
        rows.forEach { r ->
            if (y > pageHeight - margin - 40) newPage()
            drawRow(r, cellPaint)
        }
        if (y > pageHeight - margin - 40 - totals.size * rowHeight) newPage()
        y += 6
        totals.forEach { (label, value) ->
            val canvas = page!!.canvas
            canvas.drawText(label, pageWidth - margin - 220, y, headPaint)
            canvas.drawText(value, pageWidth - margin - headPaint.measureText(value), y, headPaint)
            y += rowHeight
        }
        page?.let { doc.finishPage(it) }
        doc.writeTo(out)
        doc.close()
    }
}
