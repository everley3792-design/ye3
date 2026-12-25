// File: app/src/main/java/app/everley/lifaos/ui/components/LifaIcons.kt
package app.everley.lifaos.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.everley.lifaos.ui.theme.LifaTheme

/**
 * 原創圓角線條圖示（與網頁版同一套 24×24 路徑），用 ImageVector 繪製，零圖片檔。
 * 資料庫裡的 icon 欄位存的是名稱字串（brush、paw、wand…），用 LifaIcons.get(name) 取用。
 */
object LifaIcons {
    private val paths: Map<String, String> = mapOf(
        "home" to "M4 11.5 12 5l8 6.5 M6.5 10v8.5a1 1 0 0 0 1 1h3v-5h3v5h3a1 1 0 0 0 1-1V10",
        "flag" to "M6 20.5V4.5 M6 5h11l-2.2 3.8L17 12.5H6",
        "timer" to "M5 13.5a7 7 0 1 0 14 0a7 7 0 1 0 -14 0Z M12 13.5V10M10 3h4M18.5 6.5 20 5",
        "sparkle" to "M11 3c.8 4.2 2.8 6.2 7 7-4.2.8-6.2 2.8-7 7-.8-4.2-2.8-6.2-7-7 4.2-.8 6.2-2.8 7-7z M19 15.5c.3 1.3.9 1.9 2.2 2.2-1.3.3-1.9.9-2.2 2.2-.3-1.3-.9-1.9-2.2-2.2 1.3-.3 1.9-.9 2.2-2.2z",
        "bag" to "M5 8h14l-1.2 11a1.5 1.5 0 0 1-1.5 1.3H7.7A1.5 1.5 0 0 1 6.2 19L5 8z M9 10V7a3 3 0 0 1 6 0v3",
        "gacha" to "M6 9a6 6 0 1 0 12 0a6 6 0 1 0 -12 0Z M6 9h12M8 15v4.5a1 1 0 0 0 1 1h6a1 1 0 0 0 1-1V15 M11 18a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z",
        "calendar" to "M7 5.5h10a3 3 0 0 1 3 3v8.5a3 3 0 0 1 -3 3h-10a3 3 0 0 1 -3 -3v-8.5a3 3 0 0 1 3 -3Z M4 10h16M8.5 3.5v4M15.5 3.5v4",
        "wallet" to "M4 8.5A2.5 2.5 0 0 1 6.5 6H18a2 2 0 0 1 2 2v9.5a2 2 0 0 1-2 2H6.5A2.5 2.5 0 0 1 4 17V8.5z M4 9.5h12M15.5 14h4.5",
        "fan" to "M12 20.5 3 12.5a10.5 10.5 0 0 1 18 0zM12 20.5 8 9M12 20.5 16 9M12 20.5V8",
        "companion" to "M11 19.5s-6.5-3.8-6.5-8.5A3.5 3.5 0 0 1 11 9.1a3.5 3.5 0 0 1 6.5 1.9c0 4.7-6.5 8.5-6.5 8.5z M18 3l.6 1.4 1.4.6-1.4.6L18 7l-.6-1.4L16 5l1.4-.6z",
        "bubble" to "M5 6.5A2.5 2.5 0 0 1 7.5 4h9A2.5 2.5 0 0 1 19 6.5v6a2.5 2.5 0 0 1-2.5 2.5H11l-4 3.5V15a2.5 2.5 0 0 1-2-2.5z M9 8.5h6M9 11.5h3.5",
        "shield" to "M12 3.5 19 6v5.5c0 4.3-3 7.4-7 9-4-1.6-7-4.7-7-9V6z M9.5 12.5 12 10l2.5 2.5V15h-5z",
        "bulb" to "M9.5 17.5h5M10.5 20.5h3 M12 3.5a5.5 5.5 0 0 0-3.3 9.9c.6.5 1 1.2 1 2v.1h4.6v-.1c0-.8.4-1.5 1-2A5.5 5.5 0 0 0 12 3.5z",
        "gem" to "M7 4h10l3.5 5L12 20.5 3.5 9z M3.5 9h17M9.5 4 8 9l4 11.5L16 9l-1.5-5",
        "cards" to "M5.5 6.5h6a2 2 0 0 1 2 2v10a2 2 0 0 1 -2 2h-6a2 2 0 0 1 -2 -2v-10a2 2 0 0 1 2 -2Z M12 3.5h6a2 2 0 0 1 2 2v10a2 2 0 0 1 -2 2h-6a2 2 0 0 1 -2 -2v-10a2 2 0 0 1 2 -2Z M15 7.5l.8 1.7 1.7.8-1.7.8-.8 1.7-.8-1.7-1.7-.8 1.7-.8z",
        "stamp" to "M10 12V8.5a2 2 0 1 1 4 0V12 M6.5 12h11a1.5 1.5 0 0 1 1.5 1.5v1.5a1.5 1.5 0 0 1 -1.5 1.5h-11a1.5 1.5 0 0 1 -1.5 -1.5v-1.5a1.5 1.5 0 0 1 1.5 -1.5Z M6.5 20h11",
        "sliders" to "M4 7h9M17 7h3M4 17h3M11 17h9M4 12h3.5M11.5 12H20 M13 7a2 2 0 1 0 4 0a2 2 0 1 0 -4 0Z M7 17a2 2 0 1 0 4 0a2 2 0 1 0 -4 0Z M7.5 12a2 2 0 1 0 4 0a2 2 0 1 0 -4 0Z",
        "back" to "M14.5 5.5 8 12l6.5 6.5",
        "chev" to "M9.5 5.5 16 12l-6.5 6.5",
        "down" to "M5.5 9.5 12 16l6.5-6.5",
        "plus" to "M12 5v14M5 12h14",
        "minus" to "M5 12h14",
        "edit" to "M5 19h3.5L18.5 9a2.1 2.1 0 0 0-3-3L5.5 16z M14 7.5 16.5 10",
        "trash" to "M5 7h14M10 7V5h4v2M7 7l1 12a1.5 1.5 0 0 0 1.5 1.3h5A1.5 1.5 0 0 0 16 19l1-12",
        "check" to "M5 12.5 10 17.5 19 7",
        "x" to "M6.5 6.5l11 11M17.5 6.5l-11 11",
        "sound" to "M4.5 9.5h3l4-3.5v12l-4-3.5h-3z M15.5 9a4 4 0 0 1 0 6M18 6.5a7.5 7.5 0 0 1 0 11",
        "mute" to "M4.5 9.5h3l4-3.5v12l-4-3.5h-3z M16 9.5l5 5M21 9.5l-5 5",
        "door" to "M6.5 20.5V5A1.5 1.5 0 0 1 8 3.5h8A1.5 1.5 0 0 1 17.5 5v15.5 M4 20.5h16 M13.6 12.5a0.9 0.9 0 1 0 1.8 0a0.9 0.9 0 1 0 -1.8 0Z M10 8.5c1.2-1.5 3-1.5 4 0",
        "umbrella" to "M12 4.5a8 8 0 0 1 8 7.5H4a8 8 0 0 1 8-7.5z M12 12v5.5a2 2 0 0 0 4 0M12 3v1.5",
        "leaf" to "M5 19c0-8 5-13.5 14-14 0 9-5.5 14-14 14z M5 19c3-3 6-5.5 9.5-7.5",
        "bells" to "M9.5 3.5h5l-1.4 3h-2.2z M10.5 6.5C6.5 8 5 12 5 15c0 3.2 2.8 5.5 7 5.5s7-2.3 7-5.5c0-3-1.5-7-5.5-8.5 M12 10.5c-1.8 1.2-2.5 3-2 5 2-.1 3.6-1.3 4.2-3.5",
        "ticket" to "M4 8a1.5 1.5 0 0 1 1.5-1.5h13A1.5 1.5 0 0 1 20 8v2a2 2 0 0 0 0 4v2a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 4 16v-2a2 2 0 0 0 0-4z M14 7v1.5M14 11v2M14 15.5V17",
        "moon" to "M19 14.5A7.5 7.5 0 1 1 9.5 5a6 6 0 0 0 9.5 9.5z",
        "sun" to "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0Z M12 3v2M12 19v2M3 12h2M19 12h2M5.6 5.6 7 7M17 17l1.4 1.4M5.6 18.4 7 17M17 7l1.4-1.4",
        "cloud" to "M7 18.5a4 4 0 0 1-.5-8A5.5 5.5 0 0 1 17 9a4.5 4.5 0 0 1 .5 9.5z",
        "rain" to "M7 14.5a3.5 3.5 0 0 1-.4-7A5 5 0 0 1 16 6.5a4 4 0 0 1 .5 8z M8.5 17.5l-1 2.5M12.5 17.5l-1 2.5M16.5 17.5l-1 2.5",
        "rainbow" to "M3.5 17a8.5 8.5 0 0 1 17 0M6.5 17a5.5 5.5 0 0 1 11 0M9.5 17a2.5 2.5 0 0 1 5 0",
        "storm" to "M7 14a3.5 3.5 0 0 1-.4-7A5 5 0 0 1 16 6a4 4 0 0 1 .5 8 M12.5 12 10 16.5h3.5L11 21",
        "star" to "M12 4l2.3 4.8 5.2.7-3.8 3.6.9 5.2L12 15.8l-4.6 2.5.9-5.2-3.8-3.6 5.2-.7z",
        "heart" to "M12 19.5s-7-4.2-7-9.2A3.8 3.8 0 0 1 12 8a3.8 3.8 0 0 1 7 2.3c0 5-7 9.2-7 9.2z",
        "drop" to "M12 4s6 6.5 6 10.5a6 6 0 0 1-12 0C6 10.5 12 4 12 4z M9.5 14.5a2.5 2.5 0 0 0 2.5 2.5",
        "flame" to "M12 21c-3.6 0-6-2.4-6-5.6 0-4 4-5.7 4-9.9 2.6 1.4 4 3.6 4 6 1-.5 1.7-1.6 1.9-2.8 1.6 1.5 2.1 3.6 2.1 5.6 0 3.6-2.4 6.7-6 6.7z",
        "battery" to "M5.5 7.5h10.5a2.5 2.5 0 0 1 2.5 2.5v4a2.5 2.5 0 0 1 -2.5 2.5h-10.5a2.5 2.5 0 0 1 -2.5 -2.5v-4a2.5 2.5 0 0 1 2.5 -2.5Z M21 10.5v3M6.5 10.5v3",
        "lock" to "M7.5 10.5h9a2.5 2.5 0 0 1 2.5 2.5v5a2.5 2.5 0 0 1 -2.5 2.5h-9a2.5 2.5 0 0 1 -2.5 -2.5v-5a2.5 2.5 0 0 1 2.5 -2.5Z M8 10.5V8a4 4 0 0 1 8 0v2.5M12 14.5v2",
        "unlock" to "M7.5 10.5h9a2.5 2.5 0 0 1 2.5 2.5v5a2.5 2.5 0 0 1 -2.5 2.5h-9a2.5 2.5 0 0 1 -2.5 -2.5v-5a2.5 2.5 0 0 1 2.5 -2.5Z M8 10.5V8a4 4 0 0 1 7.7-1.6M12 14.5v2",
        "clock" to "M4 12a8 8 0 1 0 16 0a8 8 0 1 0 -16 0Z M12 7.5V12l3 2",
        "play" to "M8 5.5v13l10.5-6.5z",
        "pause" to "M8.5 5.5v13M15.5 5.5v13",
        "stop" to "M9 6.5h6a2.5 2.5 0 0 1 2.5 2.5v6a2.5 2.5 0 0 1 -2.5 2.5h-6a2.5 2.5 0 0 1 -2.5 -2.5v-6a2.5 2.5 0 0 1 2.5 -2.5Z",
        "refresh" to "M19 12a7 7 0 1 1-2.1-5 M19 4.5v4h-4",
        "search" to "M5 11a6 6 0 1 0 12 0a6 6 0 1 0 -12 0Z M15.5 15.5 20 20",
        "folder" to "M4 7.5A1.5 1.5 0 0 1 5.5 6h4l2 2h7A1.5 1.5 0 0 1 20 9.5v8a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 4 17.5z",
        "anchor" to "M12 7.5a2 2 0 1 0 0-4 2 2 0 0 0 0 4zM12 7.5V20M8 11h8M5 14c0 3.5 3 6 7 6s7-2.5 7-6",
        "download" to "M12 4v11M7.5 10.5 12 15l4.5-4.5M5 19.5h14",
        "upload" to "M12 15V4M7.5 8.5 12 4l4.5 4.5M5 19.5h14",
        "copy" to "M10.5 8.5h7a2 2 0 0 1 2 2v7.5a2 2 0 0 1 -2 2h-7a2 2 0 0 1 -2 -2v-7.5a2 2 0 0 1 2 -2Z M15.5 8.5V6a2 2 0 0 0-2-2h-7a2 2 0 0 0-2 2v8a2 2 0 0 0 2 2h2",
        "swirl" to "M12 12.5c0-1 .8-1.5 1.5-1.2.9.4 1.1 1.7.4 2.6-1 1.2-3 1.2-4.1 0-1.4-1.6-1-4.1.8-5.2 2.2-1.3 5.2-.6 6.4 1.7 1.4 2.7.3 6.1-2.5 7.4-3.2 1.5-7.1.2-8.5-3",
        "pinwheel" to "M12 12V4a4 4 0 0 1 0 8zM12 12h8a4 4 0 0 1-8 0zM12 12v8a4 4 0 0 1 0-8zM12 12H4a4 4 0 0 1 8 0z",
        "paw" to "M5.4 10a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0Z M8.6 6.8a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0Z M12.2 6.8a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0Z M15.4 10a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0Z M12 11.5c-2.5 0-5 3.2-5 5.3 0 1.5 1.2 2.2 2.5 2.2 1 0 1.6-.5 2.5-.5s1.5.5 2.5.5c1.3 0 2.5-.7 2.5-2.2 0-2.1-2.5-5.3-5-5.3z",
        "brush" to "M18.5 4.5 11 12l1.5 1.5L20 6z M10 13c-2.2 0-3.5 1.5-3.5 3.5 0 1.3-.7 2.3-2 3 3.5.6 8-.4 7-5z",
        "book" to "M4.5 5.5c2.5-.8 5-.8 7.5.8v13c-2.5-1.6-5-1.6-7.5-.8zM19.5 5.5c-2.5-.8-5-.8-7.5.8v13c2.5-1.6 5-1.6 7.5-.8z",
        "chart" to "M5 19.5V11M10 19.5V6M15 19.5v-6M20 19.5v-10",
        "dots" to "M5 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z M11 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z M17 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0Z",
        "image" to "M7 5h10a3 3 0 0 1 3 3v8a3 3 0 0 1 -3 3h-10a3 3 0 0 1 -3 -3v-8a3 3 0 0 1 3 -3Z M7.5 10a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0Z M20 15.5 15.5 11 7 19",
        "wand" to "M5 19 15.5 8.5 M17 3.5v2M20.5 7h-2M19.5 4.5l-1.3 1.3M13.5 4.5l1 1M14 10l-1.5-1.5",
        "bolt" to "M13 3.5 6 13h5l-1 7.5L17 11h-5z",
        "eye" to "M3 12s3.3-6 9-6 9 6 9 6-3.3 6-9 6-9-6-9-6z M9.5 12a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0Z",
        "wind" to "M4 9h10a2.5 2.5 0 1 0-2.5-2.5M4 13h14a2.5 2.5 0 1 1-2.5 2.5M4 17h6",
        "gift" to "M5 9h14a1 1 0 0 1 1 1v2a1 1 0 0 1 -1 1h-14a1 1 0 0 1 -1 -1v-2a1 1 0 0 1 1 -1Z M5.5 13v6a1 1 0 0 0 1 1h11a1 1 0 0 0 1-1v-6M12 9v11M12 9c-1.5-3-5-3.5-5-1.5S10 9 12 9zm0 0c1.5-3 5-3.5 5-1.5S14 9 12 9z",
        "person" to "M8.5 9a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0 -7 0Z M5.5 19.5a6.5 6.5 0 0 1 13 0",
        "target" to "M4 12a8 8 0 1 0 16 0a8 8 0 1 0 -16 0Z M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0Z M11.2 12a0.8 0.8 0 1 0 1.6 0a0.8 0.8 0 1 0 -1.6 0Z",
        "list" to "M9 7h10M9 12h10M9 17h10M5 7h.01M5 12h.01M5 17h.01",
        "hourglass" to "M7 4h10M7 20h10 M8 4c0 4.5 8 4 8 8s-8 3.5-8 8M16 4c0 4.5-8 4-8 8s8 3.5 8 8",
        "bell" to "M6.5 16.5h11l-1.5-2V11a4 4 0 0 0-8 0v3.5z M10.5 19a1.5 1.5 0 0 0 3 0",
        "globe" to "M4 12a8 8 0 1 0 16 0a8 8 0 1 0 -16 0Z M4 12h16M12 4c2.5 2.5 3.5 5 3.5 8s-1 5.5-3.5 8c-2.5-2.5-3.5-5-3.5-8s1-5.5 3.5-8z",
        "chat" to "M4.5 6.5a2 2 0 0 1 2-2h8a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2H10l-3 2.5v-2.5a2 2 0 0 1-2.5-2z M16.5 9h1a2 2 0 0 1 2 2v4a2 2 0 0 1-2 2v2l-2.5-2h-3.5a2 2 0 0 1-2-1.5",
        "cake" to "M5 20h14v-6.5a2 2 0 0 0-2-2H7a2 2 0 0 0-2 2z M5 15.5c1.8 1.6 3 1.6 4.7 0 1.6 1.6 3 1.6 4.6 0 1.7 1.6 3 1.6 4.7 0 M12 11.5V8 M12 5.5v-1.5",
        "flower" to "M12 9.5a2.5 2.5 0 1 0 0 .1z M12 7c-2-4 2-4.5 2-2.5M14.3 8.6c3.6-2.4 4.4 1.4 2.4 2M13.6 11.6c3 3.4-.8 4.3-1.6 2.2M10.4 11.6c-3 3.4.8 4.3 1.6 2.2M9.7 8.6C6.100 6.200 5.300 10 7.300 10.600M12 14v6.500M12 18c-3 0-4-1.500-4-3 3 0 4 1.500 4 3z",
        "sofa" to "M5 12V8.500a2.500 2.500 0 0 1 2.500-2.500h9A2.500 2.500 0 0 1 19 8.500V12 M3.500 12.500a1.800 1.800 0 0 1 3.600 0V14h9.800v-1.500a1.800 1.800 0 0 1 3.600 0V18h-17z M6 18v1.500M18 18v1.500",
        "send" to "M4.5 12 19.5 5l-4 14-3.5-5.5z M12 13.5 19.5 5",
        "filter" to "M4.5 6h15l-6 7v5l-3 1.5V13z",
        "feather" to "M19 5c-6 0-11 4-11 11v3.5 M8 16c5 0 10-3 11-11 M11 12h4",
        "coffee" to "M5 9.5h11v4a5 5 0 0 1-5 5h-1a5 5 0 0 1-5-5z M16 10.5h1.5a2 2 0 0 1 0 4H16M8 3.5c-.8 1 .8 2-.1 3M11.5 3.5c-.8 1 .8 2-.1 3",
        "bed" to "M3.5 18.5V8M3.5 14h17v4.5M20.5 14v-2.5a2.5 2.5 0 0 0-2.5-2.5h-7v5 M5.2 11.5a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1 0 -3.6 0Z",
        "hotel" to "M7 4h10a2 2 0 0 1 2 2v12.5a2 2 0 0 1 -2 2h-10a2 2 0 0 1 -2 -2v-12.5a2 2 0 0 1 2 -2Z M9 8h2M13 8h2M9 11.5h2M13 11.5h2M10 20.5v-4h4v4",
        "noodle" to "M4 11.5h16a8 8 0 0 1-16 0z M8 11.5V5M11 11.5V4M14.5 5.5 20 3",
        "gamepad" to "M7 8h10a4 4 0 0 1 3.9 4.9l-.8 3.6a2.2 2.2 0 0 1-3.8 1L14.6 16H9.4l-1.7 1.5a2.2 2.2 0 0 1-3.8-1L3.1 13A4 4 0 0 1 7 8z M8 11v3M6.5 12.5h3M15.5 12h.01M17.5 13.5h.01",
        "ear" to "M8 15c0-4 1-8 5-8a4 4 0 0 1 4 4c0 2.5-2.5 3-2.5 5.5a3 3 0 0 1-5.5 1.5 M11 11.5a2 2 0 0 1 3 1.5",
        "crown" to "M4 18.5h16M5 18.5 3.5 8l5 4L12 5l3.5 7 5-4L19 18.5",
        "sword" to "M14.5 4.5H19.5V9.5L9.5 19.5 4.5 14.5Z M6.5 17.5 4 20M9 15l2 2",
        "hammer" to "M14 4l6 6-3 3-6-6z M12.5 9.5 4.5 17.5a1.8 1.8 0 0 0 2.5 2.5l8-8",
        "compass" to "M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0Z m15.5 8.5-2 5-5 2 2-5z",
        "mail" to "M6 6h12a2.5 2.5 0 0 1 2.5 2.5v7.5a2.5 2.5 0 0 1 -2.5 2.5h-12a2.5 2.5 0 0 1 -2.5 -2.5v-7.5a2.5 2.5 0 0 1 2.5 -2.5Z m4 8 8 5.5L20 8",
        "pin" to "M12 21v-6.5M8 4h8l-1 6 3 3.5H6L9 10Z",
        "wheel" to "M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0Z M12 3.5v17M3.5 12h17M6 6l12 12M18 6 6 18 M10 12a2 2 0 1 0 4 0a2 2 0 1 0 -4 0Z",
        "scroll" to "M7 5.5h11a1.5 1.5 0 0 1 1.5 1.5v9a2 2 0 0 1-2 2H8 M7 5.5A2 2 0 0 0 5 7.5V16a2.5 2.5 0 0 0 2.5 2.5H8a2 2 0 0 1-2-2V7.5 M10 9.5h6M10 13h4",
        "tag" to "M3.5 12.5V4.5h8l9 9-8 8z M6.7 9a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0Z",
        "tree" to "M12 21v-6M12 15c-4 0-6-2.5-6-5.5 0-2 1.5-3.5 3-4 .5-2 1.7-3 3-3s2.5 1 3 3c1.5.5 3 2 3 4 0 3-2 5.5-6 5.5z",
        "balloon" to "M12 3.5c-3.3 0-5.5 2.5-5.5 5.7 0 3.2 2.5 5.8 5.5 6.8 3-1 5.5-3.6 5.5-6.8 0-3.2-2.2-5.7-5.5-5.7z M12 16l-1 2h2zM12 18c0 1.5-1 2-1 3.5",
        "seal" to "M5.5 11a6.5 6.5 0 1 0 13 0a6.5 6.5 0 1 0 -13 0Z M9 16.5 7.5 21 12 19l4.5 2L15 16.5 m12 8 1 2.2 2.3.3-1.7 1.6.4 2.3L12 13.3 10 14.4l.4-2.3L8.7 10.5 11 10.2z",
        "cup" to "M5 9h11v5a5 5 0 0 1-5 5h-1a5 5 0 0 1-5-5z M16 10.5h1.5a2.5 2.5 0 0 1 0 5H16M8 3.5c-1 1-1 2 0 3M12 3.5c-1 1-1 2 0 3",
        "chest" to "M5.5 10h13a2 2 0 0 1 2 2v5.5a2 2 0 0 1 -2 2h-13a2 2 0 0 1 -2 -2v-5.5a2 2 0 0 1 2 -2Z M4 10c0-3.5 3.5-6 8-6s8 2.5 8 6M12 13v3",
        "skull" to "M12 3.5c-4.2 0-7 2.8-7 6.5 0 2.3 1 3.8 2.5 4.8V18h9v-3.2c1.5-1 2.5-2.5 2.5-4.8 0-3.7-2.8-6.5-7-6.5z M8 10.5a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0Z M13.4 10.5a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0Z",    )
    private val cache = HashMap<String, ImageVector>()

    val names: Set<String> get() = paths.keys

    fun has(name: String): Boolean = paths.containsKey(name)

    /** 找不到名稱時退回星星，畫面永遠不會出現空白圖示。 */
    fun get(name: String, fallback: String = "star"): ImageVector {
        val key = if (paths.containsKey(name)) name else fallback
        return cache.getOrPut(key) {
            ImageVector.Builder(name = "lifa_$key", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
                .addPath(
                    pathData = addPathNodes(paths[key] ?: paths.getValue("star")),
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 2.6f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
                .build()
        }
    }
}

/** 統一的圖示元件：預設用目前主題的墨色。 */
@Composable
fun LifaIcon(name: String, contentDescription: String?, modifier: Modifier = Modifier, size: Dp = 24.dp, tint: Color = LifaTheme.colors.ink) {
    val p = LifaTheme.colors
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // 放在彩色按鈕上（白字、深字）、或是「還沒解鎖」的灰色，就用單色線條；其他都用填色小圖
    val mono = tint == Color.White || tint == p.ink3 || tint == p.surface || tint == p.paper || tint == p.onMint || tint == p.onStar || tint.alpha < 0.99f
    if (!mono && app.everley.lifaos.ui.art.IconArt.has(ctx, name)) {
        val px = with(androidx.compose.ui.platform.LocalDensity.current) { (size * 1.12f).roundToPx() }
        val art = androidx.compose.runtime.remember(name, px) { app.everley.lifaos.ui.art.IconArt.bitmap(ctx, name, px) }
        if (art != null) {
            androidx.compose.foundation.Image(art, contentDescription, modifier.size(size), contentScale = androidx.compose.ui.layout.ContentScale.Fit)
            return
        }
    }
    Icon(imageVector = LifaIcons.get(name), contentDescription = contentDescription, modifier = modifier.size(size), tint = tint)
}
