// File: app/src/main/java/app/everley/lifaos/data/content/CreateBook.kt
package app.everley.lifaos.data.content

/** 創作工具箱的內容：五個顏色罐子、題目、小說的車站、關係線。 */
object CreateBook {
    class Ink(val name: String, val hex: String)
    class Jar(val id: String, val name: String, val icon: String, val inks: List<Ink>)

    private fun jar(id: String, name: String, icon: String, s: String) = Jar(id, name, icon, s.split('、').map { val (n, h) = it.split('#'); Ink(n, "#$h") })

    val jars = listOf(
        jar("sky", "天氣", "cloud", "清晨的霧#D9E3E8、午後雷陣雨#5E7387、傍晚的桃子雲#F4A88C、颱風前的天空#C9A24A、雨後的柏油路#4A4F5C、冬天的太陽#F6DFA4、起風的雲#AEBFD1、月光#E9E6D2、彩虹最淡的那條#C7B6E4、霜#E4EEF2、盛夏正午#7FC8EA、快下雪的灰#C3C9D3"),
        jar("tea", "茶湯", "teacup", "凍頂烏龍#D9A441、桂花烏龍#E0B24E、無糖紅茶#B5532E、玄米茶#C9B45A、薄荷茶#B9CC7A、洛神花#B73A4B、普洱#5B2E22、菊花茶#F0D77B、奶茶#C9A07A、抹茶#8FA84E、冬瓜茶#A9713A、蝶豆花#5B6BB5"),
        jar("feather", "羽毛", "feather", "翠鳥的背#2F8DB5、麻雀#B98A62、白鷺#F4F2EA、五色鳥#5FA84A、藍鵲#2E5FA3、夜鷺#5C6B7A、斑鳩#C9A79C、黃鸝#F2C230、綠頭鴨#1F6E5A、燕子#2B3450、紅尾伯勞#C9774B、紅鶴#F5A9A6"),
        jar("crystal", "水晶", "gem", "紫水晶#9A7FC7、粉晶#F2C4CB、黃水晶#F0C766、月光石#DDE6EE、黑曜石#2A2730、綠幽靈#7FA98A、海藍寶#A9D3DA、拉長石#4E6B82、瑪瑙#C4643E、白水晶#F5F7F8、石榴石#8E2B3F、天河石#66BFB4"),
        jar("sweet", "點心", "cake", "布丁#F2C45F、草莓大福#F5B8BE、黑糖#6B4330、抹茶蛋糕#A3B86C、檸檬塔#F7E07A、焦糖#C7772E、鮮奶油#FFF6E6、藍莓#56568C、蜂蜜#E3A43A、巧克力冰砂#7A4E3A、杏仁餅#EAD2B0、櫻桃#C0394B"),
    )

    val prompts = listOf(
        "一件雨天穿的外套", "一雙毛茸茸的耳朵", "下雨的窗戶", "一個人的早餐桌", "會發光的蘑菇", "搭夜車的角色", "一隻不肯起床的貓", "藏在口袋裡的東西", "冬天的圍巾", "魔法用的杯子", "一把舊傘", "睡在書上的精靈",
        "剛剪好的瀏海", "一封寄錯的信", "水面底下的房子", "慶典的燈籠", "角色最喜歡的襪子", "一顆會說話的石頭", "屋頂上的午餐", "被風吹亂的頭髮", "一隻很驕傲的鳥", "書桌最亂的那一角", "月台上的行李", "只在晚上開的店",
    )

    /** 每十段到一站。 */
    val stations = listOf("開頭鎮", "有人敲門", "岔路口", "下雨的月台", "第一個謊", "橋上", "燈塔", "吵架的那一章", "和好前一站", "山洞", "倒數第三章", "終於說出口", "海邊", "回家的路", "最後一段", "再見與下次見")

    class Tie(val name: String, val icon: String, val hex: String)
    val ties = listOf(
        Tie("欠一杯茶", "teacup", "#4FB3A5"), Tie("欠一把傘", "umbrella", "#5EB9E8"), Tie("欠一個道歉", "mail", "#8C8AC0"), Tie("欠一頓飯", "bowl", "#D98F3E"), Tie("搭檔", "two", "#F2A94A"), Tie("家人", "home", "#77C35B"),
        Tie("喜歡", "heart", "#F28FB0"), Tie("合不來", "bolt", "#D9785F"), Tie("有個秘密", "lock", "#5B4A66"), Tie("老師和學生", "school", "#7CCABB"), Tie("自己寫", "edit", "#A3825F"),
    )

    val captions = listOf("第一格先交代在哪裡", "第二格有事情發生", "第三格想辦法", "第四格出乎意料")
}
