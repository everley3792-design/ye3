package app.everley.lifaos.data.content

import app.everley.lifaos.ui.i18n.Lang

/** 你用英文打字的時候，她也聽得懂。不管介面是中文或英文都算。 */
object TeaEn {
    private fun rx(s: String) = Regex("\\b(?:$s)", RegexOption.IGNORE_CASE)
    private fun flat(t: String) = t.replace('’', '\'')
    /** 需要小心的字眼：寧可多接住一次，也不要漏掉 */
    private val CRISIS = rx("kill(?:ing)? myself\\b|kill me\\b|suicid|want(?:ed)? to die\\b|wanna die\\b|wish i (?:was|were) dead|(?:end|ending|take|taking) my (?:own )?life|end it all|(?:hurt|hurting|harm|harming|cut|cutting) myself|self[- ]?harm|(?:don'?t|do not|didn'?t) want to (?:live|be alive|exist|be here|wake up)|better off (?:dead|without me)|(?:no|not) (?:reason|point) (?:to|in) liv|not worth living|can'?t (?:go on|do this any ?more|keep living)|want(?:ed)? to (?:disappear|vanish)|wanna disappear|kms\\b")
    private val WORDS: Map<String, Regex> = mapOf(
        "morning" to "good morning|morning\\b|just woke|woke up", "night" to "good ?night|going to (?:bed|sleep)|off to bed|nighty", "hello" to "hey\\b|hi\\b|hello|are you there|you there", "bye" to "bye|see you|talk later|ttyl|gotta go|heading off",
        "tired" to "tired|exhaust|worn out|no energy|drained|sleepy|burn(?:t|ed) out", "sad" to "sad\\b|crying|cried|want to cry|depress|feel(?:ing)? (?:down|low|blue)|heartbroken|unhappy", "anxious" to "anxi|nervous|scared|afraid|panic|worried|worrying|overwhelm|stress",
        "angry" to "angry|so mad|annoy|pissed|furious|hate (?:this|it|him|her|them)\\b", "nothing" to "did nothing|done nothing|unproductive|lazy|procrastinat|no motivation|wasted (?:the|my) day", "selfblame" to "i'?m (?:so )?(?:useless|worthless|awful|terrible|stupid|ugly|a failure|trash|the worst)|hate myself|all my fault|my fault|not good enough|don'?t deserve",
        "draw" to "draw|sketch|paint|line ?art|art block|colou?ring", "commission" to "commission|client|deadline|revision|quote\\b", "money" to "money|broke\\b|can'?t afford|bills?\\b|salary|savings", "want" to "want to buy|wanna buy|shopping|add(?:ed)? to (?:cart|basket)|merch",
        "food" to "hungry|dinner|lunch|breakfast|snack|ramen|hot ?pot|eat(?:ing)?\\b|delicious|yummy", "tea" to "teas?\\b|oolong", "alcohol" to "(?:want|need|craving|crave|wanna|could use) (?:a |to |some |to have a )*(?:drink|alcohol|beer|wine|booze)|alcohol|beer\\b|whisk|tipsy|drunk|relaps", "insomnia" to "can'?t sleep|insomnia|still awake|couldn'?t sleep|3 ?am|midnight",
        "sick" to "headache|stomach ?ache|fever|sick\\b|unwell|a cold\\b|cough|cramps|hurts\\b", "hot" to "so hot|too hot|boiling|sweat|humid", "cold" to "so cold|too cold|freezing|chilly", "rain" to "rain|typhoon|thunder|storm", "pets" to "cats?\\b|kitt|rabbit|bunny|bunnies|dogs?\\b|puppy|momo|lingo|pets?\\b",
        "dad" to "my (?:dad|father)|yell(?:ed|ing) at|shout(?:ed|ing) at|scold|argu(?:ed|ing|ment)", "brother" to "my (?:little |younger )?brother", "mom" to "my (?:mum|mom|mother|aunt|auntie)|miss (?:them|my mum|my mom|my auntie)", "friend" to "friends?\\b|social|awkward|left on read|party",
        "game" to "splatoon|pok[eé]mon|stardew|switch\\b|gaming|play(?:ed|ing) (?:a |some )?games?", "shift" to "shift(?:ing)?\\b|manifest|sats\\b|law of assumption|affirmation|my dr\\b", "tarot" to "tarot|drew a card|a reading|spread\\b", "magic" to "crystal|witch|spell|magic|full moon|new moon|moon\\b", "oc" to "ocs?\\b|my character|world ?build|species",
        "love" to "love you|miss(?:ed)? you|like you|hug", "thanks" to "thank|thx\\b|ty\\b", "praise" to "you'?re (?:so |the )?(?:cute|sweet|kind|best|pretty|lovely|amazing|great)|good job", "her" to "who are you|what are you (?:doing|up to)|introduce yourself|what do you like|your day",
        "arlo" to "ello\\b|everley", "morel" to "king moore|the king|mushroom", "bird" to "birds?\\b|egret|sparrow|kingfisher|heron|feather", "bath" to "shower|bath\\b|wash(?:ed)? my|brush(?:ed)? my teeth", "good" to "happy|good news|i did it|yay|passed|finished|sold\\b|success|great news|so excited",
        "bored" to "bored|nothing to do", "out" to "going out|trip\\b|travel|hotel|walk\\b", "english" to "english|vocab|new word|ielts|toefl", "birthday" to "birthday|how old", "home" to "my room|leak|bathroom|moving out|new home|messy", "joke" to "joke|funny|haha|lol\\b|lmao",
        "class" to "class(?:es)?\\b|school\\b|teacher|professor|timetable", "exam" to "exam|test tomorrow|study(?:ing)?\\b|revise|revising", "homework" to "homework|essay|assignment", "work" to "work(?:ing)?\\b|busy\\b|overtime|my job", "launch" to "auction|bid(?:s|ding)?\\b|launch|closing time", "sold" to "sold (?:it|one|out)|someone bought|adopted", "unsold" to "didn'?t sell|no (?:one|body) (?:bought|bid)|no bids", "payment" to "payment|hasn'?t paid|transfer(?:red)? the money|deposit\\b",
        "rabbit" to "rabbits?\\b|bunn|momo|lingo", "clean" to "clean(?:ing|ed)?\\b|laundry|tidy|dishes", "move" to "mov(?:e|ing) out|new (?:house|flat|apartment)", "music" to "song\\b|music|playlist", "show" to "episode|anime|arcane|series\\b", "book" to "reading\\b|book\\b|chapter", "dream" to "dream(?:t|ed|s)?\\b|nightmare", "meds" to "meds\\b|medicine|pills?\\b", "doctor" to "doctor|appointment|hospital|therap", "lonely" to "lonely|alone\\b|no one (?:gets|understands)", "confused" to "don'?t know what to do|confus|can'?t decide", "sorry" to "sorry", "sun" to "sunny|nice weather", "compare" to "everyone else|jealous|envy", "proud" to "i did it|finally (?:done|finished)|finished it",
        "yes" to "yes|yeah|yep|ok\\b|okay|sure|right\\b", "no" to "no\\b|nope|nah|don'?t want|never ?mind", "library" to "library|museum|gallery", "fridge" to "fridge|expir", "color" to "palette|colou?r scheme", "comic" to "comic|manga", "novel" to "novel|wrote a (?:bit|scene|chapter)|my story",
    ).mapValues { rx(it.value) }

    fun crisis(t: String): Boolean = CRISIS.containsMatchIn(flat(t))
    fun wantsDrink(t: String): Boolean = WORDS.getValue("alcohol").containsMatchIn(flat(t))
    /** 這一句對到哪幾種情境，和對到的字有多長 */
    fun hits(t: String): Map<String, Int> { val s = flat(t); if (s.none { it in 'a'..'z' || it in 'A'..'Z' }) return emptyMap(); return WORDS.mapNotNull { (k, r) -> r.find(s)?.let { k to it.value.length } }.toMap() }

    private val WHAT = rx("what(?:'?re| are) you (?:doing|up to)|where are you|are you (?:busy|free)|wyd\\b")
    private val WANT = rx("(?:shall|should|can|could) we|let'?s|do you want|want to|wanna|come with|with me|together|how about|will you")
    private val PLACE = mapOf("lake" to "lake|birdwatch|watch birds", "tea" to "teas?\\b", "draw" to "draw|sketch", "walk" to "walk\\b|go out", "movie" to "movie|film|watch (?:a|something)", "library" to "library", "cook" to "cook|dinner", "stars" to "star(?:s|gaz)", "night" to "before (?:bed|sleep)|fall asleep", "bake" to "bake|baking|cake", "photo" to "photo|pictures?\\b", "market" to "market|groceries", "rain" to "listen to (?:the )?rain", "trpg" to "trpg|d&d|dnd|campaign|session", "tarot" to "tarot|cards?\\b", "study" to "study|revise|read together").mapValues { rx(it.value) }
    fun asksNow(t: String): Boolean = WHAT.containsMatchIn(flat(t))
    fun invite(t: String): String? { val s = flat(t); return if (!WANT.containsMatchIn(s)) null else PLACE.entries.firstOrNull { it.value.containsMatchIn(s) }?.key }

    /** 你打的英文像不像這個選項（選項寫的是中文，拿英文版來比） */
    fun picks(option: String, said: String): Boolean {
        val s = flat(said).lowercase().trim(); if (s.isBlank() || Lang.hasHan(s)) return false
        val o = flat(Lang.toEn(option)).lowercase().trim(); if (Lang.hasHan(o)) return false
        if (s == o || o in s || s.length >= 4 && s in o) return true
        fun w(x: String) = x.split(Regex("[^a-z0-9']+")).filter { it.length > 2 && it !in STOP }.toSet()
        val a = w(o); return a.isNotEmpty() && a.count { it in w(s) } * 2 >= a.size
    }
    private val STOP = setOf("the", "and", "for", "you", "with", "that", "this", "them", "they", "it's", "its", "let's", "are")
    /** 電話裡的關鍵字：[keys] 是中文逗號清單，翻好的也是逗號清單 */
    fun hears(keys: String, said: String): Boolean = keys.split(',').any { it.isNotBlank() && it in said } || Lang.toEn(keys).takeIf { !Lang.hasHan(it) }?.split(',')?.any { k -> k.isNotBlank() && Regex("\\b" + Regex.escape(k.trim()), RegexOption.IGNORE_CASE).containsMatchIn(flat(said)) } == true
}
