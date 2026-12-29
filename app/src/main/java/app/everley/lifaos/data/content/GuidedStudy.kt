package app.everley.lifaos.data.content

/** Practical durations, not mandatory targets or guarantees from neuroscience. */
object GuidedStudy {
    data class Phase(val key:String, val title:String, val minutes:Int, val instruction:String)
    fun phases(minutes:Int): List<Phase> = when (minutes) {
        0 -> emptyList()
        5 -> listOf(Phase("recall","回想",3,"不看課文，說出一個重點或做三張到期卡。"),Phase("hook","留下開頭",2,"記一件想在下次接著做的事。"))
        15 -> listOf(Phase("prime","預熱",2,"選一個小目標。"),Phase("learn","看一個重點",4,"讀一段或看一道例題。"),Phase("recall","閉書練習",7,"先自己答，再對照解析。"),Phase("hook","留個開頭",2,"記一個需要再練的地方。"))
        90 -> listOf(Phase("prime","確認今天的目標",5,"先選一個可完成的實作結果。"),Phase("learn","集中練習",35,"看例題、做變體；遇到困難寫下假說。"),Phase("break","休息",5,"喝水、伸展、看看遠處。"),Phase("apply","實作輸出",35,"完成一份可以檢查的作品或題目。"),Phase("hook","回顧與接續",10,"合上課本回想，記下錯因與下次開頭。"))
        60 -> listOf(Phase("start","準備",3,"喝水，關閉不需要的通知。"),Phase("prime","預熱",5,"選三個語塊和本次要回答的問題。"),Phase("learn","聽讀解碼",12,"先抓大意，再分辨語調、轉折、用字。"),Phase("recall","閉書檢索",13,"不看答案試著重述或解題，再看解析。"),Phase("apply","真實輸出",15,"練口說、寫作或真實情境回覆。"),Phase("drill","修正一個弱點",8,"只挑一處最影響清楚程度的問題，做個變體。"),Phase("hook","製卡與收尾",4,"把重點拆成小卡，寫下次要從哪裡開始。"))
        else -> listOf(Phase("start","準備",3,"喝水、放下干擾，寫下一個完成目標。"),Phase("prime","預熱",5,"先看標題、圖或例題，列出已知和待解問題。"),Phase("learn","讀懂與示例",14,"依任務選筆記方法，先看示例再自己做。"),Phase("recall","閉書檢索",12,"試著寫出或說出重點，對照解析、分類錯誤。"),Phase("apply","實作",10,"做一題新情境或產出一個小作品。"),Phase("hook","製卡與接續",4,"記下兩個小概念和下次開頭。"),Phase("finish","收尾",2,"看看實際完成什麼，停下來休息。"))
    }
}
