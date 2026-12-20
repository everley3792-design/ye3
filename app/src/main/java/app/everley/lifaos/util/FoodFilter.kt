// File: app/src/main/java/app/everley/lifaos/util/FoodFilter.kt
package app.everley.lifaos.util

import app.everley.lifaos.data.local.entity.ExcludedFoodEntity

/**
 * 忌口黑名單比對器：名稱可用「／」或「/」寫多個（例如「青椒／甜椒」），
 * 再加上 aliases 同義詞。只要文字或標籤含有任一詞，就視為被排除。
 */
class FoodFilter(excluded: List<ExcludedFoodEntity>) {
    private val terms: List<String> = excluded
        .flatMap { e -> e.name.split('／', '/', '、', ',', '，') + e.aliases }
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()

    fun blockedTerm(text: String, tags: List<String> = emptyList()): String? {
        val hay = (listOf(text) + tags).joinToString(" ").lowercase()
        return terms.firstOrNull { hay.contains(it.lowercase()) }
    }

    fun isBlocked(text: String, tags: List<String> = emptyList()): Boolean = blockedTerm(text, tags) != null

    companion object {
        val NONE = FoodFilter(emptyList())
    }
}
