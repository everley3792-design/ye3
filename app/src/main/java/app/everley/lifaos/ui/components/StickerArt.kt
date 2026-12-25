// File: app/src/main/java/app/everley/lifaos/ui/components/StickerArt.kt
package app.everley.lifaos.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.everley.lifaos.audio.Cue
import app.everley.lifaos.audio.SoundFx
import app.everley.lifaos.data.content.StickerBook
import app.everley.lifaos.ui.theme.LifaTheme
import app.everley.lifaos.ui.theme.hexColor
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** 一張貼紙：小圖案配一個詞；手札的貼紙是去背插畫加白邊。 */
@Composable
fun StickerArt(id: String, size: Dp = 92.dp, modifier: Modifier = Modifier) {
    val s = remember(id) { StickerBook.def(id) } ?: return
    if (s.icon.startsWith("art:")) { DieCut(s.icon, size, modifier); return }
    Column(modifier.width(size), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(size * 0.82f).clip(RoundedCornerShape(size * 0.26f)).background(hexColor(s.color)).padding(size * 0.05f).clip(RoundedCornerShape(size * 0.22f)).background(Color.White.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) { LifaIcon(s.icon, null, size = size * 0.58f) }
        if (size >= 40.dp) Text(
            s.word, Modifier.offset(y = -(size * 0.10f)).clip(RoundedCornerShape(50)).background(Color(0xFFFFFDF4)).padding(horizontal = size * 0.10f, vertical = 1.dp),
            color = Color(0xFF5B4636), fontSize = (size.value * 0.155f).sp, fontWeight = FontWeight.Black, maxLines = 1,
        )
    }
}

/** 去背插畫加一圈白邊，像真的剪下來的貼紙。 */
@Composable
fun DieCut(art: String, size: Dp, modifier: Modifier = Modifier) {
    val img = rememberPic(art, if (size > 120.dp) 480 else 220)
    Canvas(modifier.size(size)) {
        val i = img ?: return@Canvas
        val m = this.size.minDimension
        val w = (m * 0.94f).roundToInt()
        val o = (m - w) / 2f
        val e = (m * 0.022f).coerceAtLeast(1.5f)
        for (k in 0 until 8) {
            val a = k * Math.PI / 4
            drawImage(i, dstOffset = IntOffset((o + cos(a) * e).roundToInt(), (o + sin(a) * e).roundToInt()), dstSize = IntSize(w, w), colorFilter = ColorFilter.tint(Color(0xFFFFFDF8)))
        }
        drawImage(i, dstOffset = IntOffset(o.roundToInt(), o.roundToInt()), dstSize = IntSize(w, w))
    }
}

/** 選貼紙：基本的加上你收集到的，一套一頁。owned 是已經拿到的貼紙編號。 */
@Composable
fun StickerPicker(owned: Collection<String>, modifier: Modifier = Modifier, rows: Dp = 230.dp, onPick: (String) -> Unit) {
    var set by rememberSaveable { mutableStateOf("base") }
    val mine = remember(owned) { owned.toSet() }
    val sets = remember(mine) { StickerBook.sets.filter { s -> s.id == "base" || mine.any { StickerBook.def(it)?.set == s.id } } }
    val list = remember(set, mine) { if (set == "base") StickerBook.base.map { it.id } else mine.filter { StickerBook.def(it)?.set == set }.sorted() }
    Column(modifier.fillMaxWidth()) {
        if (sets.size > 1) ChoiceChipRow(sets.map { ChipOption(it.id, it.name, it.icon) }, set, { set = it }, Modifier.padding(bottom = 6.dp))
        LazyVerticalGrid(GridCells.Fixed(4), Modifier.fillMaxWidth().height(rows).clip(RoundedCornerShape(26.dp)).background(LifaTheme.colors.surface), contentPadding = PaddingValues(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(list, key = { it }) { s -> Box(Modifier.clip(RoundedCornerShape(20.dp)).clickable { SoundFx.play(Cue.POP); onPick(s) }, contentAlignment = Alignment.Center) { StickerArt(s, 78.dp) } }
        }
    }
}
