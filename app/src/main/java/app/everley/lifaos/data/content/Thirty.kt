// File: app/src/main/java/app/everley/lifaos/data/content/Thirty.kt
package app.everley.lifaos.data.content

/** 三十天主線：把工作室開起來的三十件小事。照順序，一天一件；停幾天再回來，下一件還是同一件。 */
object Thirty {
    class Step(val n: Int, val zh: String, val why: String, val min: Int, val route: String)
    val WEEKS = listOf("把店面整理好", "做出第一批", "第一次發售", "收錢、回頭客、下一輪")
    private val RAW = """
        填好匯款帳號和連結|只存在這支手機，之後每一篇都自動帶入|10|atelier/sell
        寫下這個月想收多少|目標 NT$30,000，先存 NT$3,000|5|atelier/calc
        把現在有的設計全部放進來|草稿也算，一隻一格|25|batch
        選一個這個月主打的物種|只選一種，貼文會比較好認|10|museum
        寫一份規則頁|授權、付款、不能做的事|20|desk
        整理三張最喜歡的作品|之後置頂用|15|art
        替三個平台各寫一句自我介紹|同一句改長短就好|15|atelier/plan
        畫六個剪影|只畫外形，不上色|40|batch
        挑兩個剪影繼續|挑看起來最不一樣的|10|batch
        線稿：第一隻|計時器開著，知道自己畫多久|90|timers
        線稿：第二隻|九十分鐘到了就停|90|timers
        發一張過程圖|半成品就可以|10|atelier/plan
        上色：第一隻|先定三個顏色|90|timers
        上色：第二隻|照第一隻的節奏|90|timers
        決定起標價|看同一種以前賣多少|10|insight
        排一次發售|八天前預告，三點開標|15|atelier/launch
        發剪影預告|不用說價格|10|atelier/plan
        寫好兩隻的小設定|意念一句、筆記一句|20|atelier/sell
        產生全部貼文|直售、競標、留言樓各一份|10|atelier/sell
        公開編號、起標價和規則|開標前一天|15|atelier/sell
        開標|貼上留言樓，剩下的等人來|15|atelier/sell
        結標前三小時提醒一次|整理目前出價|10|atelier/sell
        傳匯款資訊|文字已經寫好了|10|atelier/sell
        交件|背景圖檔和透明圖檔|15|atelier/sell
        更新圖鑑和宿主|寫上牠的新名字|10|museum
        填貼文數據|只看帶來幾個詢問|10|atelier/post
        寫下客戶喜歡什麼|顏色、題材、說過的話|10|clients
        把賺到的分一分|生活費、營運、儲蓄|10|atelier/calc
        沒賣出的換一種賣法|固定價、換一張主圖、或再等等|20|batch
        月底決算|三題，寫一句就好|20|atelier/review:m
    """.trimIndent()
    val STEPS: List<Step> = RAW.lines().mapIndexed { i, l -> val (a, b, c, d) = l.trim().split('|'); Step(i + 1, a, b, c.toInt(), d) }
    fun week(n: Int): Int = when { n <= 7 -> 0; n <= 15 -> 1; n <= 24 -> 2; else -> 3 }
}

/** 內容行事曆：一週三則就夠。發售前後的貼文自動排進來，其他日子輪流發過程、成品、日常。 */
object Posting {
    class Idea(val kind: String, val zh: String, val hint: String)
    val IDEAS = listOf(
        Idea("過程", "一張半成品", "草稿、線稿、只上一半的都可以"), Idea("過程", "配色的三個版本", "問大家喜歡哪一個"), Idea("過程", "十秒縮時", "開始畫的時候按錄影就好"), Idea("過程", "桌上的樣子", "工具、杯子、兔子路過都算"),
        Idea("成品", "完整一張加一個局部", "局部挑你最滿意的那一塊"), Idea("成品", "舊作再發一次", "半年前的，新的追蹤者沒看過"), Idea("成品", "圖鑑卡", "編號、意念、筆記"), Idea("成品", "物種介紹", "三句話說完牠是什麼"),
        Idea("日常", "兔子今天的樣子", "一張照片，一句話"), Idea("日常", "正在聽或正在看的", "名字和一句感想就好"), Idea("日常", "學到的一個英文字", "從晚上的課裡挑"), Idea("日常", "工作室的一個小習慣", "例如開工第一件事"),
        Idea("委託", "還有幾個名額", "寫數量和大概的時間"), Idea("委託", "怎麼下委託，三步驟", "附上規則連結"), Idea("委託", "交件後的樣子", "先問過委託人"), Idea("預告", "剪影猜一猜", "只放外形"),
    )
    /** 台灣的人比較常滑手機、你也醒著的時間 */
    val SLOTS = listOf(2 to "12:30", 4 to "12:30", 6 to "15:30")
    fun idea(kind: String, seed: Int): Idea = IDEAS.filter { it.kind == kind }.ifEmpty { IDEAS }.let { it[Math.floorMod(seed, it.size)] }
    /** 同一段字改成每個平台放得下的長度 */
    val LIMIT = mapOf("Threads" to 500, "X" to 140, "Bluesky" to 300, "Instagram" to 2200, "Facebook" to 5000, "Discord" to 2000)
    val TAGS = mapOf("Threads" to 1, "X" to 2, "Bluesky" to 3, "Instagram" to 5, "Facebook" to 3, "Discord" to 0)
    fun fit(body: String, tags: List<String>, place: String): String {
        val t = tags.map { it.trim().removePrefix("#") }.filter { it.isNotBlank() }.take(TAGS[place] ?: 3).joinToString(" ") { "#$it" }; val max = (LIMIT[place] ?: 500) - (if (t.isBlank()) 0 else t.length + 2); val b = body.trim()
        val cut = if (b.length <= max) b else { val s = b.take(max - 1); val i = s.lastIndexOfAny(charArrayOf('。', '！', '？', '\n')); if (i > max / 2) s.take(i + 1) else "$s…" }
        return if (t.isBlank()) cut else "$cut\n\n$t"
    }
}
