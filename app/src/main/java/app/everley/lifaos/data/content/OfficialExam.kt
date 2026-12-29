package app.everley.lifaos.data.content

/** Source-aligned 115-year ordinary-high-school paper structure, not a prediction of the next exam. */
object OfficialExam {
    const val INDEX = "https://www.k12ea.gov.tw/Tw/SingleWindow/QuizList?filter=12445983-2A68-41E7-BC50-E7448925D6BC&type=57"
    const val NOTICE = "https://www.k12ea.gov.tw/Tw/News/K12eaNewsDetail?filter=9F92BBB7-0251-4CB7-BF06-82385FD996A0&id=185e198a-dc09-484b-a8b3-ac8856a6e818"
    const val PAPER115 = "https://www.k12ea.gov.tw/Tw/SingleWindow/QuizDetail?filter=12445983-2A68-41E7-BC50-E7448925D6BC&type=57&year=115"
    data class Section(val key:String,val title:String,val max:Int,val weight:Double,val whole:Boolean=true)
    data class Topic(val name:String,val lessons:List<String>)
    data class Subject(val id:String,val name:String,val sections:List<Section>,val topics:List<Topic>)
    private fun ids(course:String,vararg n:Int)=n.map{"$course-$it"}
    val subjects=listOf(
        Subject("chinese","國文",listOf(Section("mc","30 題選擇：答對幾題",30,2.0),Section("essay","作文：評閱給分（0–40）",40,1.0,false)),listOf(
            Topic("字音字形、字義、語詞與成語",ids("chinese",8,10)),
            Topic("文言、虛詞、經典篇章與諸子",ids("chinese",1,2,5,6,11,12,13,14)),
            Topic("修辭、詩詞、現代閱讀",ids("chinese",3,4,7,15,16)),
            Topic("論述與作文",ids("chinese",9,10,17))
        )),
        Subject("math","數學",listOf(Section("mc","12 題選擇：答對幾題",12,5.0),Section("fill","10 題填充：答對幾題",10,4.0)),listOf(
            Topic("數與式、方程、絕對值",ids("math",1,2,3,4,5,6,7,9,25)),
            Topic("直線與圓、函數及區間",ids("math",10,11,26)),
            Topic("指數、對數、數列",ids("math",12,13,23)),
            Topic("排列組合、機率、統計",ids("math",14,15,21,29,30)),
            Topic("三角、週期、平面向量與空間座標",ids("math",8,16,17,18,19,22,27,28))
        )),
        Subject("english","英文",listOf(Section("vocab","20 題字彙：答對幾題",20,3.0),Section("mixed","20 題綜合：答對幾題",20,2.0)),listOf(
            Topic("語彙與搭配詞",ids("speak",1,9,10)+ids("eng11plus",1,2)),
            Topic("語法、篇章與閱讀",ids("lit",1,2,3)+ids("eng11plus",3)),
            Topic("進階英文另修：真實交流、IELTS、TOEFL",ids("eng11plus",1,2,3,4))
        )),
        Subject("science","自然",listOf(Section("mc","40 題選擇：答對幾題",40,2.5)),listOf(
            Topic("物理（力、運動、能量、光電波）",ids("science",1,2,3,4,15,20,21,28,29,30)),
            Topic("化學（粒子、化學鍵、莫耳、溶液與反應）",ids("science",5,6,7,8,16,25,26,27)),
            Topic("生物（細胞、遺傳、演化、生理與生態）",ids("science",9,10,11)),
            Topic("生活科技（製圖、材料、結構、機構、電路）",ids("science",17,18,19,22,23,24))
        )),
        Subject("social","社會",listOf(Section("mc","40 題選擇：答對幾題",40,2.5)),listOf(
            Topic("歷史（台灣、東亞、世界）",ids("social",1,2,3,4,5,12,13,20,21)),
            Topic("地理（地形、氣候、地圖、產業）",ids("social",6,7,8,14,17,18,19,22)),
            Topic("公民與社會（制度、法律、經濟）",ids("social",9,10,11,15,16,23))
        ))
    )
    fun score(s:Subject,values:Map<String,String>):Double?{
        var score=0.0
        for(sec in s.sections){
            val n=values[sec.key]?.toDoubleOrNull()?:return null
            if(!n.isFinite()||n<0||n>sec.max||sec.whole&&n%1!=0.0)return null
            score+=n*sec.weight
        }
        return score.takeIf{it in 0.0..100.0}
    }
}
