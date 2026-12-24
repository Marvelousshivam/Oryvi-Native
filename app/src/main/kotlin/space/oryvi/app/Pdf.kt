package space.oryvi.app

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import space.oryvi.core.Article
import space.oryvi.core.Summary
import java.io.OutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Draws the doctor's summary and the leaflets on A4, moving to a new page whenever one fills up. */
object Pdf {
    private const val W = 595
    private const val H = 842
    private const val MARGIN = 48

    /** One sheet after another, filled from the top. */
    private class Sheets {
        private val doc = PdfDocument(); private var number = 1; private var page = open(); private var y = MARGIN.toFloat()
        val pages get() = number
        fun drop() { doc.finishPage(page); doc.close() }
        private fun open() = doc.startPage(PdfDocument.PageInfo.Builder(W, H, number).create())
        fun paint(size: Float, bold: Boolean = false, grey: Boolean = false) = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
            textSize = size; color = if (grey) Color.DKGRAY else Color.BLACK
            typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        /** [keepWith] is room that must be left below, so a heading never ends a page. */
        fun text(s: String, p: TextPaint, before: Float, keepWith: Float = 0f, inset: Int = 0, mark: String? = null) {
            val l = StaticLayout.Builder.obtain(s, 0, s.length, p, W - 2 * MARGIN - inset).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(2f, 1f).build()
            if (y + before + l.height + keepWith > H - MARGIN) { doc.finishPage(page); number++; page = open(); y = MARGIN.toFloat() } else y += before
            page.canvas.save(); page.canvas.translate(MARGIN.toFloat() + inset, y)
            if (mark != null) page.canvas.drawText(mark, -12f, l.getLineBaseline(0).toFloat(), p)
            l.draw(page.canvas); page.canvas.restore()
            y += l.height
        }
        private fun lay(s: String, p: TextPaint, width: Int) = StaticLayout.Builder.obtain(s, 0, s.length, p, width).setLineSpacing(2f, 1f).build()
        private fun put(l: StaticLayout, x: Float, at: Float) { page.canvas.save(); page.canvas.translate(x, at); l.draw(page.canvas); page.canvas.restore() }

        /** The coloured top of a leaflet, with the lotus on the right. */
        fun band(c: Context, title: String, big: TextPaint, line: String, small: TextPaint) {
            val art = 118; val width = W - 2 * MARGIN - art - 12
            val t = lay(title, big, width); val l = lay(line, small, width); val tall = maxOf(150, 44 + t.height + 6 + l.height + 34)
            page.canvas.drawRect(0f, 0f, W.toFloat(), tall.toFloat(), Paint().apply { color = LILAC })
            val top = (tall - t.height - l.height - 6) / 2f
            put(t, MARGIN.toFloat(), top); put(l, MARGIN.toFloat(), top + t.height + 6)
            // The icon has wide empty edges, so it's drawn larger than its place.
            c.getDrawable(R.drawable.ic_lotus)?.apply { val s = art * 7 / 5; val x = W - MARGIN - art / 2; setBounds(x - s / 2, tall / 2 - s / 2, x + s / 2, tall / 2 + s / 2); draw(page.canvas) }
            y = tall + 4f
        }

        /** Lines on a tinted panel that is never split over two pages. */
        fun box(lines: List<Pair<String, TextPaint>>, fill: Int, before: Float) {
            val pad = 14; val all = lines.map { (s, p) -> lay(s, p, W - 2 * MARGIN - 2 * pad) }; val tall = all.sumOf { it.height } + 5 * (all.size - 1) + 2 * pad
            if (y + before + tall > H - MARGIN) { doc.finishPage(page); number++; page = open(); y = MARGIN.toFloat() } else y += before
            page.canvas.drawRoundRect(MARGIN.toFloat(), y, (W - MARGIN).toFloat(), y + tall, 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill })
            var at = y + pad; for (l in all) { put(l, (MARGIN + pad).toFloat(), at); at += l.height + 5 }
            y += tall
        }

        fun save(out: OutputStream) { doc.finishPage(page); try { doc.writeTo(out) } finally { doc.close() } }
    }

    fun write(sections: List<Summary.Section>, today: LocalDate, out: OutputStream) = Sheets().run {
        text("Cycle summary", paint(22f, bold = true), 0f)
        text("Made on ${today.format(DateTimeFormatter.ofPattern("d MMMM yyyy"))} with Oryvi, from dates and symptoms I logged myself.", paint(11f, grey = true), 4f)
        for (s in sections) {
            text(s.title, paint(14f, bold = true), 20f, keepWith = 30f)
            for (line in s.lines) text(line, paint(11f), 5f)
        }
        save(out)
    }

    /** A health page as a leaflet for a wall or a bag, in the language Oryvi is set to. */
    fun leaflet(c: Context, a: Article, out: OutputStream) {
        // One sheet is easier to pin up, so long texts get slightly smaller first. Never below about 10 points.
        for (k in listOf(1f, .95f, .9f, .86f)) { val s = leaflet(c, a, k); if (s.pages == 1 || k == .86f) return s.save(out) else s.drop() }
    }

    private fun leaflet(c: Context, a: Article, k: Float) = Sheets().apply {
        val light = c.resources.getFont(R.font.poppins_light); val normal = c.resources.getFont(R.font.poppins_regular); val medium = c.resources.getFont(R.font.poppins_medium)
        fun ink(size: Float, face: Typeface = normal, shade: Int = INK) = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply { textSize = size * k; typeface = face; color = shade }
        val body = ink(12f); val head = ink(15f, medium, PLUM)
        band(c, tr(a.title), ink(27f, light), tr(a.line), ink(13f, normal, SOFT))
        a.urgent?.let { box(listOf(tr(it) to ink(12.5f, medium, RED)), PINK, 14f * k) }
        for (s in a.sections) {
            if (s.title.isNotEmpty()) text(tr(s.title), head, 18f * k, keepWith = 36f)
            if (s.text.isNotEmpty()) text(tr(s.text), body, 5f * k)
            s.points.forEach { text(tr(it), body, 5f * k, inset = 14, mark = "•") }
        }
        box(listOf(tr("Talk to a doctor if") to head) + a.doctor.map { "•  " + tr(it) to body }, LILAC, 18f * k)
        val small = ink(8.5f, normal, SOFT)
        text(tr("Sources"), ink(9.5f, medium, SOFT), 18f * k, keepWith = 26f); a.sources.forEach { text("${it.title}, ${it.url}", small, 2f) }
        text(tr("Written from the sources listed on each page. A doctor hasn't reviewed these pages yet, and they can't tell you what you have."), small, 8f)
    }

    private const val INK = 0xFF2A1636.toInt()
    private const val SOFT = 0xFF655574.toInt()
    private const val PLUM = 0xFF9A3568.toInt()
    private const val RED = 0xFF7A1F2B.toInt()
    private const val LILAC = 0xFFF3EEF8.toInt()
    private const val PINK = 0xFFFBE4E4.toInt()
}
