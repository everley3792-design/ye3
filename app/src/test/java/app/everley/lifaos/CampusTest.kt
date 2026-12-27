package app.everley.lifaos

import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 學院和工作室：入學、上課、考試、開工、排發售。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class CampusTest {
    private val p = Phone(File(System.getProperty("shots")!!, "campus"))
    private fun calm(n: Int = 6) = repeat(n) { p.swipe(500f, 640f, 500f, 640f, 40); if (p.has("收下")) p.tap("收下") }
    private fun see(r: String, name: String, ms: Long = 2500) { p.go(r, ms); p.shot(name) }
    private fun up(n: Int = 1) = repeat(n) { p.swipe(540f, 1700f, 540f, 500f, 260); p.pass(500) }
    @Test fun campus() {
        p.start(); calm(26)
        see("academy", "a0_letter"); up(2); p.shot("a1_form"); p.tap("接受錄取", 2500); p.shot("a2_joined"); calm(4); see("academy", "a3_campus"); up(); p.shot("a4_campus2"); up(); p.shot("a5_campus3")
        see("academy/course", "b0_courses"); p.tap("數學", 1500); p.shot("b1_math"); see("academy/lesson-math-1", "b2_lesson"); up(3); p.shot("b3_lesson2"); up(4); p.shot("b4_lesson3")
        see("academy/lesson-arthistory-3", "b5_art", 4000); up(5); p.shot("b6_art2"); p.tap("寫下來交", 1800); p.shot("b7_hand"); p.type("This painting feels like a warm afternoon. She look at me."); p.pass(500); p.tap("交給教授", 2500); p.shot("b8_back"); p.back()
        see("academy/lab", "c0_lab"); see("academy/talk", "c1_talk"); see("academy/prof", "c2_prof"); see("academy/gym", "c3_gym"); p.tap("看過程", 1200); p.shot("c4_gym"); see("academy/gallery", "c5_gal", 5000); up(3); p.shot("c6_gal"); see("academy/works", "c7_works")
        see("academy/exam", "d0_exam"); p.tap("開始", 1500); p.shot("d1_place"); repeat(26) { p.tap("不確定，下一題", 250) }; p.pass(1500); p.shot("d2_done"); calm(3)
        listOf("托福模擬 1", "雅思模擬 1").forEachIndexed { i, t -> p.go("home"); p.go("academy/exam", 1500); up(); p.tap(t, 1500); p.shot("e${i}_paper"); listOf("閱讀", "聽力", "寫作", "口說").forEachIndexed { k, s -> if (p.tap(s, 1500)) { p.shot("e${i}_${k}a"); up(2); p.shot("e${i}_${k}b"); p.back(); p.pass(600); p.shot("zz") } } }
        see("academy/library", "f0_lib"); up(2); p.shot("f1_lib")
        see("atelier", "g0_day"); p.tap("開工", 1500); up(); p.shot("g1_day"); see("atelier/launch", "g2_launch"); p.tap("排發售", 1500); p.shot("g3_form"); p.type("初春的茶點"); p.pass(400); p.tap("收好", 1500); p.shot("g4_launch"); see("atelier/calc", "g5_calc"); up(2); p.shot("g6_split"); see("atelier/post", "g7_post"); see("atelier/review", "g8_review"); see("today", "g9_today")
        println("errors ${p.errors.size}"); File(p.out, "errors.txt").writeText(p.errors.joinToString("\n\n")); assertTrue(p.errors.isEmpty())
    }
}
