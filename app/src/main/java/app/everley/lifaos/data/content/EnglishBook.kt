// File: app/src/main/java/app/everley/lifaos/data/content/EnglishBook.kt
package app.everley.lifaos.data.content

/** 情境 30 句、OC 英文範本、遊戲英文。句子都短，照唸就能用。 */
object EnglishBook {
    data class Line(val en: String, val zh: String, val tip: String = "")
    data class Scene(val id: String, val name: String, val icon: String, val colorHex: String, val lines: List<Line>)

    val scenes = listOf(
        Scene("work", "接案", "seal", "#F2B23A", listOf(
            Line("Thank you for your interest! My commissions are open.", "謝謝你的詢問！我現在有在接委託。"),
            Line("Could you send me some references?", "可以傳參考圖給我嗎？"),
            Line("The price is 60 US dollars. I ask for half upfront.", "價格是 60 美元，先付一半。", "upfront＝先付"),
            Line("I will send you the sketch by Friday.", "草稿我會在星期五前給你。", "by＝在那天之前"),
            Line("Two rounds of changes are included.", "包含兩次修改。"),
            Line("The final file is ready. Thank you for trusting me!", "完稿好了，謝謝你信任我！"),
        )),
        Scene("hotel", "旅館", "hotel", "#8B9DF2", listOf(
            Line("Hi, I have a reservation under Everley.", "你好，我有訂房，名字是 Everley。", "under＋名字"),
            Line("Could I have a quiet room, please?", "可以給我安靜的房間嗎？"),
            Line("Is there a bathtub in the room?", "房間裡有浴缸嗎？"),
            Line("What time is breakfast?", "早餐是幾點？"),
            Line("The air conditioner is not working.", "冷氣不能用。"),
            Line("Can I check out a little later?", "可以晚一點退房嗎？"),
        )),
        Scene("food", "點餐", "bowl", "#F2A07E", listOf(
            Line("Can I get an iced milk tea with less sugar?", "我要一杯冰奶茶，少糖。"),
            Line("What do you recommend?", "你推薦什麼？"),
            Line("No green peppers, please.", "不要青椒，謝謝。", "No … , please. 可以換成任何不吃的東西"),
            Line("Does this have beans in it?", "這個裡面有豆子嗎？"),
            Line("For here. / To go, please.", "內用。／外帶，謝謝。"),
            Line("Could we have the bill, please?", "可以幫我們結帳嗎？"),
        )),
        Scene("plane", "飛機", "compass", "#7FC0E6", listOf(
            Line("Could I have a window seat?", "可以給我靠窗的位子嗎？"),
            Line("Excuse me, I think this is my seat.", "不好意思，這好像是我的位子。"),
            Line("May I have some water and a blanket?", "可以給我水和毯子嗎？"),
            Line("I am here for vacation. I will stay for ten days.", "我來度假，會待十天。"),
            Line("My luggage did not arrive.", "我的行李沒有到。"),
            Line("Which gate is this flight?", "這班飛機是哪一個登機門？"),
        )),
        Scene("reply", "社群回覆", "chat", "#F2A3BE", listOf(
            Line("Thank you so much! This made my day.", "太謝謝你了！我今天都會很開心。", "made my day＝讓我一整天都開心"),
            Line("I drew this with a mouse and a lot of tea.", "這張是用滑鼠和很多茶畫出來的。"),
            Line("Please do not repost my art. Sharing the link is fine!", "請不要轉載我的圖，分享連結沒問題！"),
            Line("Sorry for the late reply. I was resting.", "抱歉這麼晚回，我剛剛在休息。"),
            Line("This is my original character. Their name is Moss.", "這是我的原創角色，叫做 Moss。", "Moss 換成你的 OC 名字；their 可以換成 her 或 his"),
            Line("I would love to, but I am fully booked this month.", "我很想接，可是這個月已經滿了。"),
        )),
    )

    /** {n}＝角色名字，其他用 ___ 留空 */
    val oc = listOf(
        "This is {n}." to "這是 {n}。", "{n} is ___ years old." to "{n} ___ 歲。", "{n} is a ___ from ___." to "{n} 是來自 ___ 的 ___。", "{n} has ___ hair and ___ eyes." to "{n} 有 ___ 色頭髮和 ___ 色眼睛。",
        "{n} usually wears ___." to "{n} 平常穿 ___。", "{n} loves ___, but hates ___." to "{n} 喜歡 ___，討厭 ___。", "{n} is afraid of ___." to "{n} 怕 ___。", "{n} can ___ better than anyone." to "{n} 比誰都會 ___。",
        "{n} smells like ___." to "{n} 聞起來像 ___。", "When {n} is happy, their ears ___." to "{n} 開心的時候，耳朵會 ___。", "{n} always carries ___." to "{n} 總是帶著 ___。", "{n} speaks in a ___ voice." to "{n} 講話的聲音很 ___。",
        "On rainy days, {n} ___." to "下雨天，{n} 會 ___。", "{n}'s best friend is ___." to "{n} 最好的朋友是 ___。", "{n} has a secret: ___." to "{n} 有一個秘密：___。", "{n} wants to ___ one day." to "有一天，{n} 想要 ___。",
        "Do not touch {n}'s ___!" to "不要碰 {n} 的 ___！", "{n} looks ___, but is actually ___." to "{n} 看起來 ___，其實 ___。", "{n} lives in ___." to "{n} 住在 ___。", "{n} says ___ a lot." to "{n} 常常說 ___。",
        "If {n} were an animal, they would be ___." to "如果 {n} 是動物，會是 ___。", "{n} once ___." to "{n} 曾經 ___。", "{n} eats ___ for breakfast." to "{n} 早餐吃 ___。", "People call {n} \"___\"." to "大家叫 {n}「___」。",
    )
}
