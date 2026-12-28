// File: app/src/main/java/app/everley/lifaos/data/content/Office.kt
package app.everley.lifaos.data.content

import java.time.LocalDate

/** 公司的規矩和文件。一個人開，但事情分部門放。 */
object Office {
    class Dept(val id: String, val zh: String, val en: String, val icon: String, val color: String, val route: String, val say: String)
    val depts = listOf(
        Dept("plan", "企劃部", "Planning", "bulb", "#F2B84B", "atelier/quarter", "主題、點子、一季要賣什麼"), Dept("make", "製作部", "Production", "brush", "#F08FA8", "atelier/case", "每一張圖畫到哪一步"),
        Dept("shop", "商店部", "Shop", "seal", "#77C35B", "atelier/sell", "上架、競標、待收款"), Dept("care", "客服部", "Client Care", "chat", "#5FA9DE", "clients", "委託人、對話、回訪"),
        Dept("post", "行銷部", "Marketing", "feather", "#8B9DF2", "atelier/plan", "貼文和數據"), Dept("cash", "財務部", "Finance", "wallet", "#D98F3E", "atelier/shop", "收支、報價、薪資單"),
    )

    /** 一週的節奏 */
    class Day(val zh: String, val say: String, val make: String)
    val week = listOf(Day("企劃會議", "看整週行程，定這週要完成幾件，選主題", "剪影、草稿"), Day("製作日", "兩段創作都畫圖，不排會議", "線稿"), Day("製作日", "兩段創作都畫圖，不排會議", "上色"), Day("上架日", "商品圖、介紹文、排貼文、15:00 開標", "完稿、透明圖檔"), Day("收帳與檢討", "15:00 結標、對帳、週報、整理檔案", "圖鑑、交檔"))
    fun day(d: LocalDate): Day? = week.getOrNull(d.dayOfWeek.value - 1)

    /** 一張圖的六步 */
    val steps = listOf("縮圖" to "先看三次需求，畫三張很小的草圖，選一張", "草稿" to "動作、表情、構圖", "線稿" to "乾淨的線", "上色" to "底色、陰影、光", "檢查" to "縮小看、左右翻、灰階看", "出檔" to "背景圖檔、透明圖檔、備份")

    /** 職稱只升不降。後面是要完成幾件 */
    val titles = listOf(0 to "新開張的工作室", 3 to "開始接單的工作室", 10 to "站穩腳步的工作室", 25 to "有熟客的工作室", 50 to "小有名氣的工作室", 100 to "要排隊的工作室", 200 to "大家認得的工作室")
    fun title(n: Int): String = titles.last { it.first <= n }.second
    fun next(n: Int): Pair<Int, String>? = titles.firstOrNull { it.first > n }
    /** 桌上的小擺設：每完成幾件多一樣 */
    class Bit(val id: String, val zh: String, val icon: String, val at: Int)
    val bits = listOf(Bit("plant", "小盆栽", "leaf", 1), Bit("cup", "自己的杯子", "coffee", 2), Bit("star", "第一顆星", "star", 3), Bit("photo", "相框", "image", 5), Bit("book", "一疊參考書", "book", 8), Bit("bunny", "兔子紙鎮", "rabbit", 12), Bit("moon", "月亮夜燈", "moon", 16), Bit("flower", "客人送的花", "flower", 20), Bit("globe", "地球儀", "globe", 25), Bit("bird", "木雕小鳥", "bird", 30), Bit("crown", "開張週年", "crown", 40), Bit("rainbow", "彩虹掛飾", "rainbow", 50), Bit("gem", "一顆水晶", "gem", 70), Bit("cake", "一百件蛋糕", "cake", 100))

    /** 文件：key、名字、圖示、給誰看、中文、英文。{價目} 會換成價目表，{名} 換成工作室名字 */
    class Doc(val key: String, val zh: String, val icon: String, val say: String, val body: String, val en: String = "", val steps: Boolean = false)
    val docs = listOf(
        Doc("price", "價目表", "list", "改這裡，其他文件會一起換", "頭像｜600\n半身｜1200\n全身｜2000\n角色設計圖｜3000\n原創物種（直售）｜800"),
        Doc("terms", "委託須知", "scroll", "下訂之前給對方看", """
{名}　委託須知

價目
{價目}

流程
1. 告訴我角色、尺寸、用途和希望的日期。
2. 我報價，付一半訂金之後排進行程。
3. 先看縮圖，再看草稿。這兩個階段可以改，請一次說完。
4. 完稿後付清尾款，我交出檔案。

修改
草稿階段可以改兩次。上色之後只改小地方。要重畫構圖或換角色，會另外報價。

時間
每一張的日期會在報價時說好。生病或有急事，我會先告訴你新的日期。

取消
還沒開始畫，訂金全退。草稿之後取消，訂金當作已完成的部分。

不接的題材
血腥、露骨、仇恨、模仿別人畫風的圖。
""".trim(), """
{名}: Commission Terms

Prices
{價目}

How it works
1. Tell me the character, size, use and the date you need.
2. I'll quote. A 50% deposit reserves your place.
3. You'll see thumbnails first, then a sketch. Changes are welcome at both stages; please send them all at once.
4. Once the final payment arrives, I send the files.

Changes
Two rounds of changes at the sketch stage. After colouring, small edits only. A new composition or a different character is quoted separately.

Dates
We agree on a date with the quote. If I'm ill or something urgent comes up, I'll tell you the new date.

Cancelling
Full refund before I start. After the sketch, the deposit covers the work done.

What I don't draw
Gore, explicit content, hateful content, or copies of another artist's style.
""".trim()),
        Doc("licence", "使用授權說明", "seal", "買了之後可以怎麼用", """
{名}　使用授權

個人使用（已包含）
當頭像、桌布、貼在自己的頁面，請標註作者。可以印一份自己收藏。

要另外談的
印成商品販售、放進遊戲或出版品、當公司的標誌。先問我，我會另外報價。

原創物種
付清之後，設計屬於你。可以改名、改故事、請別人畫，也可以轉讓；轉讓時請告訴我，我會更新圖鑑上的宿主。

都不可以的
拿去訓練 AI、做成 NFT、說是自己畫的。
""".trim(), """
{名}: Usage Licence

Personal use (included)
Avatars, wallpapers and your own pages, with credit. One print for yourself is fine.

Ask first
Merchandise, games, publications or company logos. I'll quote separately.

Original species
Once paid in full, the design is yours. Rename it, rewrite it, commission others, or pass it on. If you pass it on, let me know so I can update the owner in the guide.

Never
Training AI, NFTs, or claiming you drew it.
""".trim()),
        Doc("privacy", "隱私說明", "lock", "怎麼保管客人的資料", """
{名}　隱私說明

我會留下的：你的暱稱、聯絡方式、委託內容、付款紀錄。
用在哪裡：聯絡、交件、記帳。不會給別人，也不會拿去廣告。
放在哪裡：我自己的手機和電腦，有上鎖。
留多久：交件之後五年，方便對帳。你可以請我提早刪掉。
會不會公開：作品預設可以放進作品集。不想公開，告訴我一聲就好。
""".trim(), """
{名}: Privacy

What I keep: your name or handle, contact details, the brief, and payment records.
What it's for: contacting you, delivering files, bookkeeping. Never shared or used for ads.
Where: my own locked phone and computer.
How long: five years after delivery. You can ask me to delete it sooner.
Public or not: finished work may appear in my portfolio unless you ask me not to.
""".trim()),
        Doc("sop_shelf", "怎麼上架", "flag", "照著勾就好", "背景圖檔、透明圖檔都在\n編號和名字對得上圖鑑\n浮水印加好了\n起標價、結標時間、最低加價寫清楚\n授權範圍寫了\n縮成手機大小看一次\n貼文文案唸過一遍\n開標前一天發預告", steps = true),
        Doc("sop_close", "怎麼結標", "timer", "結標當天的十五分鐘", "截圖最後的出價\n公布得標的人\n傳匯款資訊\n寫上付款期限\n沒得標的人謝謝他們\n把狀態改成待付款\n記進明天的待辦：看款項", steps = true),
        Doc("sop_bail", "怎麼處理棄標", "chat", "不用自己想要怎麼說", "過了期限，先問一次\n再等一天\n還是沒有回，說明會轉給下一位\n問第二高的人要不要\n都不要就改成固定價\n把這個人記在客戶名片的「要注意的」\n把貼文改成重新上架", steps = true),
        Doc("sop_backup", "怎麼備份", "folder", "每個工作天收工前", "今天的原始檔存好\n複製一份到外接硬碟或雲端\n檔名有日期和版本\n手機裡的 Lifa 匯出備份\n打開備份檔看一眼", steps = true),
        Doc("sop_month", "月結怎麼做", "wallet", "每個月最後一個工作天", "每一筆收入都記了\n待收的款項列出來\n固定成本扣掉\n看哪一種最好賣\n要不要調價\n發薪資單\n截圖存檔", steps = true),
        Doc("sop_file", "交件怎麼打包", "gift", "每一件都一樣", "檔名：日期_編號_名字_版本\n背景圖檔 PNG\n透明圖檔 PNG\n授權說明放一份\n先自己打開看過\n傳出去之後記下連結和日期", steps = true),
    )
    fun doc(k: String) = docs.firstOrNull { it.key == k }

    /** 追加費用怎麼說 */
    const val EXTRA = "這次的調整我看過了。因為草稿已經確認，現在要改的是構圖（或角色），等於重新畫一部分，會多收 {加}。你可以選：1. 照新的畫，加 {加}，日期往後 {天} 天。2. 照原本確認的繼續，我把小地方改好。告訴我你想要哪一種就好。"
    const val EXTRA_EN = "I've looked at the changes. The sketch was already approved, and this changes the composition (or the character), so part of it has to be redrawn. There's an extra fee of {加}. You can choose: 1. The new version, plus {加}, about {天} days later. 2. The approved version, with small fixes. Just tell me which you'd like."
    const val LATE = "你好，跟你說一聲：我這幾天需要休息，「{稿}」會從 {舊} 改到 {新} 交件。內容和價格都不變。如果這個日期會影響你的安排，跟我說，我們一起想辦法。謝謝你等我。"
    const val LATE_EN = "Hi, a quick note: I need a few days off, so \"{稿}\" will arrive on {新} instead of {舊}. Nothing else changes. If the new date causes a problem, tell me and we'll work something out. Thank you for waiting."
    const val WAIT = "謝謝你想委託我！現在手上的案子排滿了，你排在候補第 {位}，大約 {日} 左右會輪到你。輪到之前不用付錢，想先排著的話跟我說一聲就好。"
    const val WAIT_EN = "Thank you for wanting to commission me! My slots are full right now. You're number {位} on the waiting list, and your turn should come around {日}. Nothing to pay until then; just let me know if you'd like to keep the place."

    /** 一張圖做成四種貼文 */
    class Post4(val kind: String, val gap: Int, val title: String, val body: String)
    val four = listOf(
        Post4("預告", 0, "預告：{名}", "先給你看一個影子。\n猜猜牠是什麼變的？\n\n{日} 見。"), Post4("過程", 2, "過程：{名}", "從三張小草圖開始，最後選了這一張。\n最難的是（寫一個地方）。\n你會選哪一張？"),
        Post4("成品", 4, "完成：{名}", "{名} 完成了。\n我最喜歡牠的（寫一個地方）。\n\n想帶牠回家的話，留言或私訊都可以。"), Post4("日常", 11, "回顧：{名}", "一週前畫完的 {名}。\n現在回頭看，我會改（寫一個地方），也會留下（寫一個地方）。"),
    )
}
