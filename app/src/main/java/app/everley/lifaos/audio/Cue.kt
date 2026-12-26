// File: app/src/main/java/app/everley/lifaos/audio/Cue.kt
package app.everley.lifaos.audio

/** 聲音分五組，各自有一條音量。 */
enum class SndGroup(val label: String, val icon: String) {
    TAP("點按", "stamp"), TALK("說話", "bubble"), AMB("環境", "tree"), MUSIC("音樂", "sparkle"), ALERT("提醒", "bell")
}

/**
 * 每一種音效。檔案在 assets/snd（tools/sound 先算好的），名字就是小寫的列舉名；
 * 有好幾種微小變化的（vars）會輪流放，連點也不膩。
 */
enum class Cue(val label: String, val set: String, val vars: Int = 1, val group: SndGroup = SndGroup.TAP, val gain: Float = 1f) {
    // 點按
    TAP("點一下", "點按", 3), BACK("返回", "點按"), OPEN("打開", "點按"), TAB("切分頁", "點按", 2), ON("打開開關", "點按"), OFF("關掉開關", "點按"), SLIDE("拉滑桿", "點按"),
    HOLD("長按", "點按"), TYPE("打字", "點按", 3, gain = 0.6f), NOPE("現在不行", "點按"), UNDO("復原", "點按"), POP("冒出來", "點按"), SHEET_UP("紙片滑上來", "點按", gain = 0.8f), SHEET_DOWN("紙片收下去", "點按", gain = 0.75f),
    FOLD_OPEN("展開", "點按"), FOLD_CLOSE("收合", "點按"), RING("工具輪", "點按"), TURN("轉一格", "點按"), PULL("往下拉", "點按"), FOCUS("移動黃框", "點按"), PICK("選這個", "點按"),
    DRAG("拿起來", "點按"), DROP("放下", "點按"), SEARCH("找東西", "點按"),
    // 做完
    CHECK("打勾", "做完"), UNCHECK("取消打勾", "做完"), STEP("前進一格", "做完"), STAMP("蓋小章", "做完"), STAMP_BIG("蓋大章", "做完"), STREAK("連續三件", "做完"), DAY_END("今天收尾", "做完"),
    SAVE("存好了", "做完"), DELETE("丟掉", "做完"), LEVEL("升級", "做完"), ACHIEVE("成就", "做完"), FANFARE("拿到東西", "做完"), GLOW("亮起來", "做完"), SOFT("輕輕一聲", "做完"),
    // 遊戲
    COIN_IN("鈴錢進來", "遊戲"), COIN_OUT("花掉鈴錢", "遊戲"), TICKET("扭蛋券", "遊戲"), GACHA_TURN("扭蛋轉下去", "遊戲"), GACHA_OPEN("扭蛋打開", "遊戲"), GACHA_GOOD("扭到好的", "遊戲"), GACHA_RARE("扭到稀有的", "遊戲"),
    WHEEL_TICK("轉盤一格", "遊戲", gain = 0.8f), WHEEL_STOP("轉盤停下", "遊戲"), CHEST("寶箱", "遊戲"), BREW("鍊金冒泡", "遊戲"), BREW_DONE("合成好了", "遊戲"), HIT("打中 Boss", "遊戲"), HIT_BIG("會心一擊", "遊戲"),
    BOSS_DOWN("打倒 Boss", "遊戲"), ALLY("幫手來了", "遊戲"), SHIP_GO("遠征出發", "遊戲"), SHIP_BACK("遠征回來", "遊戲"), PASS("通行證領獎", "遊戲"), BOUNTY("撕下委託", "遊戲"), GIFT("拆禮物", "遊戲"), FATE("奇遇飄過來", "遊戲"),
    // 生活
    WATER("倒水", "生活"), TEA("泡茶", "生活"), KIBBLE("倒飼料", "生活"), LITTER("鏟貓砂", "生活"), CAT("貓", "生活"), DOG("狗", "生活"), RABBIT("兔子", "生活"), FRIDGE("開冰箱", "生活"), DISH("碗盤", "生活"),
    HANGER("掛衣服", "生活"), BROOM("掃地", "生活"), PAGE("翻書", "生活"), PENCIL("寫字", "生活"), SHUTTER("拍照", "生活"), BASKET("放進籃子", "生活"), PILL("吃藥", "生活"), WASH("洗臉洗手", "生活"), JAR("存進罐子", "生活"),
    RECEIPT("記一筆", "生活"), SEED("種下去", "生活"), SPRINKLE("澆水", "生活"), HARVEST("收成", "生活"), DOOR("開門", "生活"), KEY("上鎖開鎖", "生活"), CLOCK("上發條", "生活"), BATTERY("選電量", "生活"),
    // 顯化
    RISE("按住三秒", "顯化"), FALL("放手", "顯化"), WRITE_IN("寫進現實", "顯化"), SHUFFLE("洗牌", "顯化"), CUT("切牌", "顯化"), FLIP("翻牌", "顯化"), CRYSTAL("水晶", "顯化"), PROOF("收證據", "顯化"),
    LAMP_ON("點燈", "顯化"), LAMP_OFF("熄燈", "顯化"), INHALE("吸氣", "顯化"), EXHALE("吐氣", "顯化"), MOON("月亮", "顯化"),
    // 茶話
    MSG_IN("她傳來了", "茶話"), MSG_OUT("送出去", "茶話"), LIKE("一片葉子", "茶話"), UNLIKE("拿回葉子", "茶話"), COMMENT("留言", "茶話"), STORY("限時動態", "茶話"), POST("貼上牆", "茶話"), KNOCK("敲敲門", "茶話"),
    // 提醒
    R_PILL("吃藥時間", "提醒", group = SndGroup.ALERT), R_EVENT("行程快到了", "提醒", group = SndGroup.ALERT), R_TIMER("計時到了", "提醒", group = SndGroup.ALERT), R_HER("霖蘅來訊", "提醒", group = SndGroup.ALERT), R_SOFT("輕輕提醒", "提醒", group = SndGroup.ALERT);

    /** assets 裡的檔名（不含音色和副檔名）。 */
    fun file(turn: Int): String = name.lowercase() + if (vars > 1) (turn % vars + 1).toString() else ""
}
