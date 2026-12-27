// File: app/src/main/java/app/everley/lifaos/ui/screens/academy/TermBook.kt
package app.everley.lifaos.ui.screens.academy

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import app.everley.lifaos.data.content.Adopt
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.repository.LifaRepository
import app.everley.lifaos.data.repository.Report
import app.everley.lifaos.ui.components.PicStore
import app.everley.lifaos.ui.components.ShareOut
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** A4 的成績單和學期手冊。只放學業、作品和孩子，不放心情、金額和買家的名字。 */
internal object TermBook {
    private const val W = 595; private const val H = 842
    private fun paint(size: Float, color: Int, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT) = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color; textAlign = align; typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL) }
    private val INK1 = Color.rgb(74, 58, 44); private val SOFT = Color.rgb(134, 114, 94); private val LEAF = Color.rgb(111, 174, 156); private val PAPER = Color.rgb(255, 253, 244)
    private fun cut(s: String, p: Paint, w: Float): String { if (p.measureText(s) <= w) return s; val n = p.breakText(s, true, w - p.measureText("…"), null); return s.take(n) + "…" }

    suspend fun make(ctx: Context, repo: LifaRepository, name: String, r: Report, book: Boolean): File = withContext(Dispatchers.IO) {
        val doc = PdfDocument(); pages(repo, name, r, book).forEachIndexed { i, draw -> val pg = doc.startPage(PdfDocument.PageInfo.Builder(W, H, i + 1).create()); draw(pg.canvas); doc.finishPage(pg) }
        val f = ShareOut.file(ctx, if (book) "學期手冊_${r.term.from}.pdf" else "成績單_${r.term.from}.pdf"); f.outputStream().use { doc.writeTo(it) }; doc.close(); f
    }
    suspend fun pages(repo: LifaRepository, name: String, r: Report, book: Boolean): List<(Canvas) -> Unit> = withContext(Dispatchers.IO) {
        val out = ArrayList<(Canvas) -> Unit>()
        fun page(draw: (Canvas) -> Unit) { out += { c -> c.drawColor(PAPER); c.drawRoundRect(RectF(24f, 24f, W - 24f, H - 24f), 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = LEAF }); draw(c); c.drawText("Lifa Academy・International Division", W / 2f, H - 38f, paint(9f, SOFT, align = Paint.Align.CENTER)) } }
        val art = if (book) repo.database.recordDao().getKind(Rec.ARTWORK).filter { it.images.isNotEmpty() && TimeUtil.dateOf(it.at)?.let { d -> d in r.term.from..r.term.to } == true }.sortedByDescending { it.at }.take(18) else emptyList()
        val kids = if (book) repo.database.recordDao().getKind(Rec.DESIGN).filter { it.state == "賣出" && TimeUtil.dateOf(it.d("soldAt").ifBlank { it.updatedAt })?.let { d -> d in r.term.from..r.term.to } == true }.take(24) else emptyList()
        if (book) page { c -> c.drawText(r.term.zh, W / 2f, 330f, paint(40f, INK1, true, Paint.Align.CENTER)); c.drawText(r.term.en, W / 2f, 362f, paint(16f, SOFT, align = Paint.Align.CENTER)); c.drawText(name, W / 2f, 430f, paint(26f, INK1, true, Paint.Align.CENTER)); c.drawText("${r.term.from}　–　${r.term.to}", W / 2f, 458f, paint(12f, SOFT, align = Paint.Align.CENTER)); c.drawText("${r.marks.sumOf { it.lessons }} 課　${art.size} 件作品　${kids.size} 個孩子有了家", W / 2f, 520f, paint(14f, INK1, align = Paint.Align.CENTER)) }
        page { c ->
            c.drawText("成績單", 52f, 86f, paint(28f, INK1, true)); c.drawText("Report Card", 52f, 106f, paint(12f, SOFT)); c.drawText(name, W - 52f, 82f, paint(18f, INK1, true, Paint.Align.RIGHT)); c.drawText("${r.term.zh}　${r.term.from} – ${r.term.to}", W - 52f, 104f, paint(10f, SOFT, align = Paint.Align.RIGHT))
            val x = listOf(310f, 372f, 434f, 506f); var y = 150f; listOf("平時 40", "期中 30", "期末 30", "總評").forEachIndexed { i, t -> c.drawText(t, x[i], y, paint(11f, SOFT, align = Paint.Align.CENTER)) }; y += 12f
            val line = Paint().apply { color = Color.rgb(225, 214, 196); strokeWidth = 1f }
            r.marks.forEach { m -> c.drawLine(52f, y, W - 52f, y, line); y += 24f; c.drawText(m.course.zh, 52f, y, paint(13f, INK1, true)); c.drawText("${m.course.en}・${m.came}/${m.held}", 150f, y, paint(9f, SOFT)); listOf(m.daily, m.mid, m.fin, m.total).forEachIndexed { i, v -> c.drawText(v?.let { grade(it) } ?: "—", x[i], y, paint(13f, if (v == null) SOFT else INK1, i == 3, Paint.Align.CENTER)) }; y += 12f }
            c.drawLine(52f, y, W - 52f, y, line); y += 34f; c.drawText("職業實習　${r.credits} 學分", 52f, y, paint(14f, INK1, true)); c.drawText("工作室 ${"%.0f".format(r.hours)} 小時，每 36 小時一學分", 200f, y, paint(11f, SOFT)); y += 26f; c.drawText("作業　${r.works} 份　　錯題畢業　${r.solved} 題", 52f, y, paint(12f, INK1)); y += 40f; c.drawText("— 表示還沒考，不算進總評。", 52f, y, paint(10f, SOFT)); c.drawText("${TimeUtil.today()}", W - 52f, H - 70f, paint(10f, SOFT, align = Paint.Align.RIGHT)); c.drawText("這是自己的學習紀錄，不是官方學歷證明。", 52f, H - 70f, paint(10f, SOFT))
        }
        fun wall(title: String, l: List<Pair<String, String>>) { l.chunked(6).forEachIndexed { k, part -> page { c -> c.drawText(if (k == 0) title else "$title（${k + 1}）", 52f, 86f, paint(24f, INK1, true)); part.forEachIndexed { i, (pic, t) -> val left = 52f + (i % 2) * 252f; val top = 112f + (i / 2) * 222f; val box = RectF(left, top, left + 238f, top + 186f); c.drawRoundRect(box, 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(244, 236, 219) })
            runCatching { val f = PicStore.file(pic).path; val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeFile(f, o); BitmapFactory.decodeFile(f, BitmapFactory.Options().apply { inSampleSize = maxOf(1, maxOf(o.outWidth, o.outHeight) / 900) })?.let { b -> val s = minOf(226f / b.width, 174f / b.height); val w = b.width * s; val h = b.height * s; c.drawBitmap(b, null, RectF(box.centerX() - w / 2, box.centerY() - h / 2, box.centerX() + w / 2, box.centerY() + h / 2), Paint(Paint.FILTER_BITMAP_FLAG)) } }
            val q = paint(11f, INK1, true); c.drawText(cut(t, q, 236f), left, top + 202f, q) } } } }
        if (art.isNotEmpty()) wall("這學期的作品", art.map { it.images.first() to it.title.ifBlank { "無題" } }); if (kids.isNotEmpty()) wall("收編出去的孩子", kids.map { it.images.firstOrNull().orEmpty() to "${Adopt.kind(it).zh}　${Adopt.name(it)}" })
        out
    }
}
