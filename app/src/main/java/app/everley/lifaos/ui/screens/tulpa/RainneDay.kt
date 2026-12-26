// File: app/src/main/java/app/everley/lifaos/ui/screens/tulpa/RainneDay.kt
package app.everley.lifaos.ui.screens.tulpa

/** 認得出霖蘅。她在做什麼看 HerClock，全 App 只有一份作息。 */
internal object RainneDay { fun isRainne(name: String) = "霖蘅" in name || name.contains("rainne", ignoreCase = true) }
