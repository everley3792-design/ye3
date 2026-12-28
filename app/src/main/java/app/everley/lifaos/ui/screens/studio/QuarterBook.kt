// File: app/src/main/java/app/everley/lifaos/ui/screens/studio/QuarterBook.kt
package app.everley.lifaos.ui.screens.studio

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import app.everley.lifaos.data.content.Adopt
import app.everley.lifaos.data.local.entity.Rec
import app.everley.lifaos.data.local.entity.RecordEntity
import app.everley.lifaos.data.repository.GameMath
import app.everley.lifaos.data.repository.LifaRepository
import app.everley.lifaos.data.repository.stSum
import app.everley.lifaos.ui.components.PicStore
import app.everley.lifaos.ui.components.ShareOut
import app.everley.lifaos.util.TimeUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

/** 一季一本：封面、數字、作品、三句感想。買家的名字不放；收入預設不放。 */
internal object QuarterBook {
    private const val W = 595; private const val H = 842
    private fun paint(size: Float, color: Int, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT) = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color; textAlign = align; typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL) }
    private val INK1 = Color.rgb(74, 58, 44); private val SOFT = Color.rgb(134, 114, 94); private val GOLD = Color.rgb(217, 143, 62); private val PAPER = Color.rgb(255, 253, 244)
    private fun lines(s: String, p: Paint, w: Float): List<String> { val out = ArrayList<String>(); s.split('\n').forEach { l0 -> var l = l0; while (l.isNotEmpty()) { val n = p.breakText(l, true, w, null).coerceAtLeast(1); out += l.take(n); l = l.drop(n) } }; return out }

    suspend fun make(ctx: Context, repo: LifaRepository, name: String, r: RecordEntity, a: LocalDate, b: LocalDate, money: Boolean): File = withContext(Dispatchers.IO) {
        val doc = PdfDocument(); pages(repo, name, r, a, b, money).forEachIndexed { i, draw -> val pg = doc.startPage(PdfDocument.PageInfo.Builder(W, H, i + 1).create()); draw(pg.canvas); doc.finishPage(pg) }
        val f = ShareOut.file(ctx, "季報_${r.id.removePrefix("q_")}.pdf"); f.outputStream().use { doc.writeTo(it) }; doc.close(); f
    }
    suspend fun pages(repo: LifaRepository, name: String, r: RecordEntity, a: LocalDate, b: LocalDate, money: Boolean): List<(Canvas) -> Unit> = withContext(Dispatchers.IO) {
        val out = ArrayList<(Canvas) -> Unit>(); val s = repo.stSum(a, b); val q = "${a.year} 年第 ${(a.monthValue - 1) / 3 + 1} 季"
        fun page(draw: (Canvas) -> Unit) { out += { c -> c.drawColor(PAPER); c.drawRoundRect(RectF(24f, 24f, W - 24f, H - 24f), 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = GOLD }); draw(c); c.drawText(name, W / 2f, H - 40f, paint(9f, SOFT, align = Paint.Align.CENTER)) } }
        page { c -> c.drawText(q, W / 2f, 330f, paint(38f, INK1, true, Paint.Align.CENTER)); c.drawText("工作室回顧", W / 2f, 372f, paint(20f, SOFT, align = Paint.Align.CENTER)); c.drawText(name, W / 2f, 440f, paint(24f, INK1, true, Paint.Align.CENTER)); c.drawText("$a – $b", W / 2f, 470f, paint(12f, SOFT, align = Paint.Align.CENTER)) }
        page { c -> c.drawText("這一季", 52f, 90f, paint(28f, INK1, true)); var y = 140f
            (listOf("上班" to "${s.days} 天，${"%.0f".format(s.hours)} 小時", "做好" to "${s.made} 隻", "賣出" to "${s.sold} 件", "貼文" to "${s.posts} 則", "上完的課" to "${s.lessons} 課") + if (money) listOf("收入" to GameMath.formatNt(Math.round(s.income))) else emptyList()).forEach { (k, v) -> c.drawText(k, 52f, y, paint(14f, SOFT)); c.drawText(v, W - 52f, y, paint(18f, INK1, true, Paint.Align.RIGHT)); y += 38f }
            y += 10f; (0..2).forEach { i -> val m = a.plusMonths(i.toLong()); if (r.d("t$i").isNotBlank()) { c.drawText("${m.monthValue} 月主題", 52f, y, paint(14f, SOFT)); c.drawText(r.d("t$i"), W - 52f, y, paint(16f, INK1, true, Paint.Align.RIGHT)); y += 34f } }
            y += 24f; listOf("最喜歡的一件", "學到什麼", "下一季想試什麼").forEachIndexed { i, t -> if (r.d("a$i").isNotBlank()) { c.drawText(t, 52f, y, paint(13f, SOFT)); y += 24f; val p = paint(16f, INK1); lines(r.d("a$i"), p, W - 104f).take(4).forEach { c.drawText(it, 52f, y, p); y += 24f }; y += 14f } } }
        fun inn(x: String): Boolean { return TimeUtil.dateOf(x)?.let { it in a..b } == true }
        val art = repo.database.recordDao().getKind(Rec.DESIGN).filter { it.images.isNotEmpty() && inn(it.d("shelfAt").ifBlank { it.updatedAt.ifBlank { it.at } }) }.map { it.images.first() to "${Adopt.kind(it).zh}　${Adopt.name(it)}" } + repo.database.recordDao().getKind(Rec.ARTWORK).filter { it.images.isNotEmpty() && inn(it.at) }.map { it.images.first() to it.title.ifBlank { "無題" } }
        art.take(24).chunked(6).forEachIndexed { k, part -> page { c -> c.drawText(if (k == 0) "作品" else "作品（${k + 1}）", 52f, 86f, paint(24f, INK1, true)); part.forEachIndexed { i, (pic, t) -> val left = 52f + (i % 2) * 252f; val top = 112f + (i / 2) * 224f
            runCatching { val f = PicStore.file(pic).path; val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeFile(f, o); BitmapFactory.decodeFile(f, BitmapFactory.Options().apply { inSampleSize = maxOf(1, maxOf(o.outWidth, o.outHeight) / 900) })?.let { m -> val z = minOf(236f / m.width, 180f / m.height); val w = m.width * z; val h = m.height * z; c.drawBitmap(m, null, RectF(left + (236f - w) / 2, top + (180f - h) / 2, left + (236f + w) / 2, top + (180f + h) / 2), Paint(Paint.FILTER_BITMAP_FLAG)) } }
            c.drawText(lines(t, paint(11f, INK1, true), 236f).firstOrNull().orEmpty(), left, top + 202f, paint(11f, INK1, true)) } } }
        out
    }
}

/** 測試用：把每一頁畫出來看 */
suspend fun quarterPages(repo: LifaRepository, a: LocalDate): List<(Canvas) -> Unit> = QuarterBook.pages(repo, "Everley 的工作室", RecordEntity("q", "of_q").with("t0" to "花店裡的小動物", "a0" to "那隻會發光的蛾。", "a1" to "先畫三張小草圖，比較不會卡住。", "a2" to "想試試看一次做一整個家族。"), a, a.plusMonths(3).minusDays(1), true)
