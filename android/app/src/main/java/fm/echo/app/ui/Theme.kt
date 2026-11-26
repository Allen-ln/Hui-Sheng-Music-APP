package fm.echo.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object Echo {
    val Red = Color(0xFFEC4141)
    val RedSoft = Color(0x14EC4141)
    val Bg = Color(0xFFF5F5F7)
    val Card = Color(0xFFFFFFFF)
    val TextPrimary = Color(0xFF1A1A1A)
    val TextSecondary = Color(0xFF9A9AA0)
    val Line = Color(0xFFEDEDF0)
    val Gold = Color(0xFFF5A623)

    val Gutter = 16.dp
    val Radius = 12.dp
}

/**
 * 解析后端存的 CSS 渐变字符串，例如 "linear-gradient(135deg,#ec4141,#a78bfa)"。
 * 原型阶段封面用渐变代替真实图片，App 端保持一致，避免依赖图片服务。
 */
fun gradientColors(spec: String?): List<Color> {
    val fallback = listOf(Color(0xFFCFCFD6), Color(0xFF9A9AA0))
    if (spec.isNullOrBlank()) return fallback
    val hexes = Regex("#[0-9a-fA-F]{6}").findAll(spec).mapNotNull { m ->
        runCatching { Color(android.graphics.Color.parseColor(m.value)) }.getOrNull()
    }.toList()
    return when {
        hexes.size >= 2 -> listOf(hexes[0], hexes[1])
        hexes.size == 1 -> listOf(hexes[0], hexes[0])
        else -> fallback
    }
}
