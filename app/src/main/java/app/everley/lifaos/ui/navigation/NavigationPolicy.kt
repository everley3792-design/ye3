package app.everley.lifaos.ui.navigation

/** Only the launcher hides entries. Explicit search/deep links remain possible.
 * Locked record previews are a different concern and must not expose private content. */
object NavigationPolicy {
    val aliases = mapOf("practice" to "art", "music" to "notes", "spell" to "witch")
    fun canonical(id:String):String = aliases[id]?:id
    fun canonicalSet(ids:Set<String>):Set<String> = ids.map(::canonical).toSet()
    fun canonicalRoute(route:String):String {
        val root=route.substringBefore('/')
        return canonical(root)+route.removePrefix(root)
    }
    fun representatives(ordered:List<String>, hidden:Set<String>, groups:Map<String,String>):List<String> =
        ordered.map(::canonical).filterNot(canonicalSet(hidden)::contains).distinctBy{groups[it]?:it}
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
        val normalized=canonicalRoute(route)
        val root=normalized.substringBefore('/')
        val locks=canonicalSet(locked)
        if(root in protected || root in locks)return false
        return related.entries.none{(r,dependencies)->(normalized==r||normalized.startsWith("$r/"))&&dependencies.any(locks::contains)}
    }
}
