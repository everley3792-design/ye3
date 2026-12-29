package app.everley.lifaos.ui.navigation

/** Only the launcher hides entries. Explicit search/deep links remain possible.
 * Locked record previews are a different concern and must not expose private content. */
object NavigationPolicy {
    fun representatives(ordered:List<String>, hidden:Set<String>, groups:Map<String,String>):List<String> =
        ordered.filterNot(hidden::contains).distinctBy{groups[it]?:it}
    fun groupOf(id:String,groups:Map<String,String>)=groups[id]?:id
    private val protected = setOf("tea","sanctuary","papers","weekly","insight","moodHistory")
    private val related = mapOf(
        "atelier/sell" to setOf("batch","clients","income","wallet"),
        "atelier" to setOf("bounty"),
        "today" to setOf("calendar"),
        "vocab" to setOf("academy"),
        "tea" to setOf("tulpa")
    )
    fun previewAllowed(route:String,sealed:Boolean,locked:Set<String>):Boolean{
        if(!sealed)return true
        val root=route.substringBefore('/')
        if(root in protected || root in locked)return false
        return related.entries.none{(r,dependencies)->(route==r||route.startsWith("$r/"))&&dependencies.any(locked::contains)}
    }
}
