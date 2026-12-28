// File: app/src/main/java/app/everley/lifaos/data/content/Rain.kt
package app.everley.lifaos.data.content

import app.everley.lifaos.net.DaySky
import app.everley.lifaos.net.SkyKind
import app.everley.lifaos.net.SkyNow
import java.time.LocalDate

/** 一週的天氣：會下雨的那天，把要在外面做的事換成室內版。只給建議，不會自己改行程。 */
object Rain {
    fun wet(d: DaySky): Boolean = d.rain >= 60 && d.kind != SkyKind.CLEAR || d.kind == SkyKind.POUR || d.kind == SkyKind.STORM
    fun on(s: SkyNow?, d: LocalDate): DaySky? = s?.days?.firstOrNull { it.date == d }
    fun wetOn(s: SkyNow?, d: LocalDate): Boolean = on(s, d)?.let(::wet) == true

    private val OUT = Regex("散步|寫生|公園|爬山|步道|海邊|野餐|騎車|腳踏車|慢跑|跑步|市集|賞花|戶外|露營|動物園|植物園|遛")
    /** 這件事是不是要在外面做 */
    fun outside(title: String): Boolean = OUT.containsMatchIn(title)
    /** 換成室內可以怎麼做 */
    fun indoor(title: String): String = when {
        "遛" in title -> "短短出去一趟就好，回來玩嗅聞毯，擦乾腳"
        Regex("寫生").containsMatchIn(title) -> "改畫窗外，或桌上三樣東西"
        Regex("跑|爬|騎|步道").containsMatchIn(title) -> "改在家伸展十分鐘"
        Regex("公園|散步|海邊|賞花|植物園").containsMatchIn(title) -> "改去室內的地方坐一下，或在窗邊聽雨"
        Regex("動物園").containsMatchIn(title) -> "改讀三頁大百科，記一個想問的問題"
        Regex("市集").containsMatchIn(title) -> "先看有沒有改期，再決定要不要出門"
        else -> "改成室內版，或換一天"
    }

    /** 下雨天的散步任務：都在家裡或窗邊就能做 */
    val walks = listOf(
        "站在窗邊聽雨一分鐘，數出幾種聲音", "找出家裡三種不同的木頭紋路", "看雨滴在玻璃上怎麼合在一起", "找一片家裡植物的葉子，畫它的葉脈", "聞三種香草或茶，寫下像什麼", "畫窗外被雨打濕的顏色",
        "看毛孩睡覺時哪裡在動，不要吵牠", "找一樣從大自然來、現在在你家的東西", "拿一顆水果，畫它的切面", "找出三種不同的灰色", "觀察一杯熱水的蒸氣往哪裡飄", "翻一頁大百科，找一種現在也在淋雨的動物",
    )
}
