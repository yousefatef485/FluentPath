package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppShapeTheme
import com.example.data.AppThemeOption
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class CardDecorStyle {
    STANDARD,
    BENTO_HAIRLINE,
    GLASSMORPHIC,
    NEO_BRUTALIST,
    SCIFI_HUD,
    CLAYMORPHISM_3D,
    NEON_GLOW,
    SWISS_GRID,
    EDITORIAL_RULE,
    ROYAL_DOUBLE_BORDER
}

enum class FluentThemeStyle(
    val id: Int,
    val titleAr: String,
    val titleEn: String,
    val isDark: Boolean
) {
    SKY_STONE_RIVER(1, "طبيعي وانسيابي", "Sky, Stone & River", false),
    APPLE_BENTO_GRID(2, "بينتو آبل ونوتشن", "Apple & Notion Bento", false),
    MIDNIGHT_OBSIDIAN_GOLD(3, "ليلي ملكي وذهبي", "Midnight Obsidian & Gold", true),
    EDITORIAL_WARM_PAPER(4, "ورقي دافئ ومجلات", "Editorial Warm Paper", false),
    SPATIAL_GLASSMORPHISM(5, "زجاجي ضبابي عائم", "Spatial Glassmorphism", true),
    MODERN_NEO_BRUTALISM(6, "نيو-بروتاليسم حيوي", "Modern Neo-Brutalism", false),
    SCIFI_TECH_HUD(7, "تقني مستقبلي وسيرف", "Sci-Fi Tech HUD", true),
    NORDIC_EARTH_SAGE(8, "نورديك هادئ وأخضر رملي", "Nordic Earth & Sage", false),
    AURORA_COSMIC_DARK(9, "شفق قطبي وفضاء عميق", "Aurora Cosmic Dark", true),
    GAMIFIED_3D_PLAYFUL(10, "تفاعلي مرح وكارتوني", "Gamified 3D Playful", false),
    VINTAGE_FIELD_GUIDE(11, "دفتر حقل كلاسيكي عتيق", "Vintage Field Guide", false),
    MATERIAL_YOU_DYNAMIC(12, "ماتيريال يو ديناميكي", "Material You Dynamic", false),
    GEOLOGICAL_OBSIDIAN_COPPER(13, "أوبسيديان ونحاس جيولوجي", "Geological Obsidian & Copper", true),
    OCEANIC_COBALT_CORAL(14, "أعماق المحيط والمرجان", "Oceanic Cobalt & Coral", true),
    JAPANESE_ZEN_WABI_SABI(15, "ياباني زين ووابي سابي", "Japanese Zen & Wabi-Sabi", false),
    CYBERPUNK_NEON_NIGHTS(16, "سايبر بانك ليلي نيون", "Cyberpunk Neon Nights", true),
    BAUHAUS_GEOMETRIC(17, "باوهاوس هندسي حديث", "Bauhaus Geometric", false),
    SOFT_CLAYMORPHISM_3D(18, "كلايمورفيزم ثلاثي الأبعاد", "Soft Claymorphism 3D", false),
    DESERT_SANDSTONE_TURQUOISE(19, "الحجر الرملي والفيروز", "Desert Sandstone & Turquoise", false),
    ROYAL_EMERALD_IVORY(20, "الزمرد الملكي والعاج", "Royal Emerald & Ivory", false),
    SWISS_GRID_TYPOGRAPHY(21, "الشبكة السويسرية الحديثة", "Swiss Grid Typography", false),
    ARCTIC_FROST_INDIGO(22, "الصقيع القطبي والنيلي", "Arctic Frost & Indigo", false),
    TERRACOTTA_OLIVE_CLAY(23, "الطين الدافئ والزيتوني", "Terracotta & Olive Clay", false),
    MONOCHROME_SLATE_AMBER(24, "الأردواز الأحادي والعنبر", "Monochrome Slate & Amber", true);

    companion object {
        fun fromKey(raw: String?): FluentThemeStyle? {
            if (raw.isNullOrBlank()) return null
            val asInt = raw.toIntOrNull()
            return entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) || (asInt != null && it.id == asInt)
            }
        }
    }
}

data class FluentStyleSpec(
    val bgTop: Color,
    val bgBottom: Color,
    val surfaceCard: Color,
    val primary: Color,
    val secondary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val borderColor: Color,
    val borderWidth: Dp,
    val cornerRadius: Dp,
    val decorStyle: CardDecorStyle,
    val tileTints: List<Color>,
    val showDotGrid: Boolean = false
)

data class ShapeThemeSpec(
    val shapeTheme: AppShapeTheme,
    val shapes: Shapes,
    val borderWidth: Dp,
    val borderColor: Color,
    val glowAccent: Color,
    val surfaceTint: Color
)

val LocalShapeTheme = staticCompositionLocalOf { AppShapeTheme.CLASSIC }
val LocalFluentThemeStyle = staticCompositionLocalOf<FluentThemeStyle?> { null }

object AppShapeThemeEngine {

    fun getSpec(style: FluentThemeStyle): FluentStyleSpec = when (style) {
        FluentThemeStyle.SKY_STONE_RIVER -> FluentStyleSpec(
            bgTop = Color(0xFFF3F6F9), bgBottom = Color(0xFFE7EEF4),
            surfaceCard = Color(0xFFFFFFFF), primary = Color(0xFF0284C7), secondary = Color(0xFF0D9488),
            textPrimary = Color(0xFF0F172A), textSecondary = Color(0xFF475569),
            borderColor = Color(0xFFCBD5E1), borderWidth = 1.dp, cornerRadius = 22.dp,
            decorStyle = CardDecorStyle.STANDARD,
            tileTints = listOf(Color(0xFFE0F2FE), Color(0xFFCCFBF1), Color(0xFFF1F5F9), Color(0xFFE0E7FF))
        )
        FluentThemeStyle.APPLE_BENTO_GRID -> FluentStyleSpec(
            bgTop = Color(0xFFFAFAFA), bgBottom = Color(0xFFF4F4F5),
            surfaceCard = Color(0xFFFFFFFF), primary = Color(0xFF18181B), secondary = Color(0xFF2563EB),
            textPrimary = Color(0xFF09090B), textSecondary = Color(0xFF52525B),
            borderColor = Color(0xFFE4E4E7), borderWidth = 1.dp, cornerRadius = 18.dp,
            decorStyle = CardDecorStyle.BENTO_HAIRLINE,
            tileTints = listOf(Color(0xFFF4F4F5), Color(0xFFEFF6FF), Color(0xFFF0FDF4), Color(0xFFFAF5FF))
        )
        FluentThemeStyle.MIDNIGHT_OBSIDIAN_GOLD -> FluentStyleSpec(
            bgTop = Color(0xFF090D16), bgBottom = Color(0xFF111827),
            surfaceCard = Color(0xFF141C2E), primary = Color(0xFFF59E0B), secondary = Color(0xFF14B8A6),
            textPrimary = Color(0xFFF8FAFC), textSecondary = Color(0xFF94A3B8),
            borderColor = Color(0x66F59E0B), borderWidth = 1.dp, cornerRadius = 18.dp,
            decorStyle = CardDecorStyle.ROYAL_DOUBLE_BORDER,
            tileTints = listOf(Color(0xFF172036), Color(0xFF1A2234), Color(0xFF142433), Color(0xFF1E2038))
        )
        FluentThemeStyle.EDITORIAL_WARM_PAPER -> FluentStyleSpec(
            bgTop = Color(0xFFFAF7F2), bgBottom = Color(0xFFF3ECE1),
            surfaceCard = Color(0xFFFFFCF7), primary = Color(0xFF15803D), secondary = Color(0xFFB45309),
            textPrimary = Color(0xFF1C1917), textSecondary = Color(0xFF57534E),
            borderColor = Color(0xFFD6CFC2), borderWidth = 1.dp, cornerRadius = 12.dp,
            decorStyle = CardDecorStyle.EDITORIAL_RULE,
            tileTints = listOf(Color(0xFFFDFBF7), Color(0xFFF5F2EB), Color(0xFFF7F4EC), Color(0xFFFAF6EE))
        )
        FluentThemeStyle.SPATIAL_GLASSMORPHISM -> FluentStyleSpec(
            bgTop = Color(0xFF0F172A), bgBottom = Color(0xFF1E1B4B),
            surfaceCard = Color(0x26FFFFFF), primary = Color(0xFF38BDF8), secondary = Color(0xFFA855F7),
            textPrimary = Color(0xFFFFFFFF), textSecondary = Color(0xFFCBD5E1),
            borderColor = Color(0x4DFFFFFF), borderWidth = 1.dp, cornerRadius = 24.dp,
            decorStyle = CardDecorStyle.GLASSMORPHIC,
            tileTints = listOf(Color(0x2B38BDF8), Color(0x2B2DD4BF), Color(0x2BA855F7), Color(0x2B6366F1))
        )
        FluentThemeStyle.MODERN_NEO_BRUTALISM -> FluentStyleSpec(
            bgTop = Color(0xFFFFFDF7), bgBottom = Color(0xFFFEF9C3),
            surfaceCard = Color(0xFFFFFFFF), primary = Color(0xFF0284C7), secondary = Color(0xFFEA580C),
            textPrimary = Color(0xFF09090B), textSecondary = Color(0xFF27272A),
            borderColor = Color(0xFF09090B), borderWidth = 2.dp, cornerRadius = 12.dp,
            decorStyle = CardDecorStyle.NEO_BRUTALIST,
            tileTints = listOf(Color(0xFFBAE6FD), Color(0xFFFEF08A), Color(0xFFBBF7D0), Color(0xFFFED7AA))
        )
        FluentThemeStyle.SCIFI_TECH_HUD -> FluentStyleSpec(
            bgTop = Color(0xFF060D14), bgBottom = Color(0xFF0B1926),
            surfaceCard = Color(0xFF0D2133), primary = Color(0xFF06B6D4), secondary = Color(0xFF10B981),
            textPrimary = Color(0xFFECFEFF), textSecondary = Color(0xFF67E8F9),
            borderColor = Color(0x8006B6D4), borderWidth = 1.dp, cornerRadius = 8.dp,
            decorStyle = CardDecorStyle.SCIFI_HUD,
            tileTints = listOf(Color(0xFF0E2538), Color(0xFF0C2A36), Color(0xFF10243D), Color(0xFF0D2832)),
            showDotGrid = true
        )
        FluentThemeStyle.NORDIC_EARTH_SAGE -> FluentStyleSpec(
            bgTop = Color(0xFFF5F3EE), bgBottom = Color(0xFFEBE7DF),
            surfaceCard = Color(0xFFE2E8E1), primary = Color(0xFF4D7C5B), secondary = Color(0xFFC97A53),
            textPrimary = Color(0xFF1F2922), textSecondary = Color(0xFF4B584E),
            borderColor = Color(0xFFC8D1C7), borderWidth = 1.dp, cornerRadius = 20.dp,
            decorStyle = CardDecorStyle.STANDARD,
            tileTints = listOf(Color(0xFFC97A53), Color(0xFFE2E8E1), Color(0xFFD9DFD7), Color(0xFFEBE4D8))
        )
        FluentThemeStyle.AURORA_COSMIC_DARK -> FluentStyleSpec(
            bgTop = Color(0xFF0A0818), bgBottom = Color(0xFF161032),
            surfaceCard = Color(0xFF1D1742), primary = Color(0xFFA855F7), secondary = Color(0xFF2DD4BF),
            textPrimary = Color(0xFFF5F3FF), textSecondary = Color(0xFFC4B5FD),
            borderColor = Color(0x66A855F7), borderWidth = 1.dp, cornerRadius = 20.dp,
            decorStyle = CardDecorStyle.GLASSMORPHIC,
            tileTints = listOf(Color(0xFF1E224F), Color(0xFF281C54), Color(0xFF182C4C), Color(0xFF231D4E))
        )
        FluentThemeStyle.GAMIFIED_3D_PLAYFUL -> FluentStyleSpec(
            bgTop = Color(0xFFF0F9FF), bgBottom = Color(0xFFE0F2FE),
            surfaceCard = Color(0xFFFFFFFF), primary = Color(0xFF0EA5E9), secondary = Color(0xFFF59E0B),
            textPrimary = Color(0xFF0F172A), textSecondary = Color(0xFF334155),
            borderColor = Color(0x80FFFFFF), borderWidth = 1.5.dp, cornerRadius = 24.dp,
            decorStyle = CardDecorStyle.CLAYMORPHISM_3D,
            tileTints = listOf(Color(0xFF93C5FD), Color(0xFFFDE047), Color(0xFF86EFAC), Color(0xFFFDBA74))
        )
        FluentThemeStyle.VINTAGE_FIELD_GUIDE -> FluentStyleSpec(
            bgTop = Color(0xFFF3EAD8), bgBottom = Color(0xFFE6D8BE),
            surfaceCard = Color(0xFFFAF3E3), primary = Color(0xFF4A5D4E), secondary = Color(0xFF8C583A),
            textPrimary = Color(0xFF2C221A), textSecondary = Color(0xFF5C4B3B),
            borderColor = Color(0xFFB8A382), borderWidth = 1.5.dp, cornerRadius = 10.dp,
            decorStyle = CardDecorStyle.ROYAL_DOUBLE_BORDER,
            tileTints = listOf(Color(0xFFEFE4CE), Color(0xFFE5DEC9), Color(0xFFF2E8D5), Color(0xFFE9DEC7))
        )
        FluentThemeStyle.MATERIAL_YOU_DYNAMIC -> FluentStyleSpec(
            bgTop = Color(0xFFF8FAFC), bgBottom = Color(0xFFEEF2F6),
            surfaceCard = Color(0xFFF0F4F8), primary = Color(0xFF3B82F6), secondary = Color(0xFF6366F1),
            textPrimary = Color(0xFF0F172A), textSecondary = Color(0xFF475569),
            borderColor = Color(0xFFD8E1EB), borderWidth = 1.dp, cornerRadius = 24.dp,
            decorStyle = CardDecorStyle.STANDARD,
            tileTints = listOf(Color(0xFFE2E8F0), Color(0xFFDBEAFE), Color(0xFFE0E7FF), Color(0xFFE2E8F0))
        )
        FluentThemeStyle.GEOLOGICAL_OBSIDIAN_COPPER -> FluentStyleSpec(
            bgTop = Color(0xFF12100E), bgBottom = Color(0xFF1C1815),
            surfaceCard = Color(0xFF241E1A), primary = Color(0xFFD97736), secondary = Color(0xFFB45309),
            textPrimary = Color(0xFFFAF5F0), textSecondary = Color(0xFFD6C7B8),
            borderColor = Color(0x66D97736), borderWidth = 1.dp, cornerRadius = 16.dp,
            decorStyle = CardDecorStyle.ROYAL_DOUBLE_BORDER,
            tileTints = listOf(Color(0xFF28211C), Color(0xFF2E241D), Color(0xFF231E1B), Color(0xFF2B221C))
        )
        FluentThemeStyle.OCEANIC_COBALT_CORAL -> FluentStyleSpec(
            bgTop = Color(0xFF071926), bgBottom = Color(0xFF0D283B),
            surfaceCard = Color(0xFF11324A), primary = Color(0xFF22D3EE), secondary = Color(0xFFFB7185),
            textPrimary = Color(0xFFF0F9FF), textSecondary = Color(0xFF93C5FD),
            borderColor = Color(0x6622D3EE), borderWidth = 1.dp, cornerRadius = 18.dp,
            decorStyle = CardDecorStyle.NEON_GLOW,
            tileTints = listOf(Color(0xFF123650), Color(0xFF153B56), Color(0xFF103048), Color(0xFF163D59))
        )
        FluentThemeStyle.JAPANESE_ZEN_WABI_SABI -> FluentStyleSpec(
            bgTop = Color(0xFFF6F4EE), bgBottom = Color(0xFFECE8DD),
            surfaceCard = Color(0xFFFAF8F3), primary = Color(0xFF3F4E4F), secondary = Color(0xFF7D8F69),
            textPrimary = Color(0xFF222624), textSecondary = Color(0xFF5F6661),
            borderColor = Color(0xFFD6D1C4), borderWidth = 1.dp, cornerRadius = 14.dp,
            decorStyle = CardDecorStyle.EDITORIAL_RULE,
            tileTints = listOf(Color(0xFFF2EFE7), Color(0xFFECEEE6), Color(0xFFF5F2EA), Color(0xFFEDEBE2))
        )
        FluentThemeStyle.CYBERPUNK_NEON_NIGHTS -> FluentStyleSpec(
            bgTop = Color(0xFF090514), bgBottom = Color(0xFF130926),
            surfaceCard = Color(0xFF170D2E), primary = Color(0xFFD946EF), secondary = Color(0xFF06B6D4),
            textPrimary = Color(0xFFFAF5FF), textSecondary = Color(0xFFE879F9),
            borderColor = Color(0xFFD946EF), borderWidth = 1.5.dp, cornerRadius = 16.dp,
            decorStyle = CardDecorStyle.NEON_GLOW,
            tileTints = listOf(Color(0xFF1D1038), Color(0xFF18143B), Color(0xFF12233B), Color(0xFF1D123A))
        )
        FluentThemeStyle.BAUHAUS_GEOMETRIC -> FluentStyleSpec(
            bgTop = Color(0xFFF7F4EB), bgBottom = Color(0xFFEFECE1),
            surfaceCard = Color(0xFFFFFFFF), primary = Color(0xFF1D4ED8), secondary = Color(0xFFDC2626),
            textPrimary = Color(0xFF111827), textSecondary = Color(0xFF374151),
            borderColor = Color(0xFF111827), borderWidth = 1.5.dp, cornerRadius = 6.dp,
            decorStyle = CardDecorStyle.SWISS_GRID,
            tileTints = listOf(Color(0xFFFAF8F2), Color(0xFFF4F1E6), Color(0xFFFAF8F2), Color(0xFFF0EDE2))
        )
        FluentThemeStyle.SOFT_CLAYMORPHISM_3D -> FluentStyleSpec(
            bgTop = Color(0xFFF1F5F9), bgBottom = Color(0xFFE2E8F0),
            surfaceCard = Color(0xFFFFFFFF), primary = Color(0xFF6366F1), secondary = Color(0xFFEC4899),
            textPrimary = Color(0xFF1E293B), textSecondary = Color(0xFF475569),
            borderColor = Color(0xCCFFFFFF), borderWidth = 2.dp, cornerRadius = 26.dp,
            decorStyle = CardDecorStyle.CLAYMORPHISM_3D,
            tileTints = listOf(Color(0xFFDDD6FE), Color(0xFFFED7AA), Color(0xFFBBF7D0), Color(0xFFBAE6FD))
        )
        FluentThemeStyle.DESERT_SANDSTONE_TURQUOISE -> FluentStyleSpec(
            bgTop = Color(0xFFEDE2CE), bgBottom = Color(0xFFE2D3B8),
            surfaceCard = Color(0xFFD6B995), primary = Color(0xFF0D9488), secondary = Color(0xFFB47B44),
            textPrimary = Color(0xFF291D12), textSecondary = Color(0xFF543F2B),
            borderColor = Color(0xFFC2A37D), borderWidth = 1.dp, cornerRadius = 18.dp,
            decorStyle = CardDecorStyle.STANDARD,
            tileTints = listOf(Color(0xFFC89F72), Color(0xFF149E92), Color(0xFFB88D60), Color(0xFF118A80))
        )
        FluentThemeStyle.ROYAL_EMERALD_IVORY -> FluentStyleSpec(
            bgTop = Color(0xFFF9F6EE), bgBottom = Color(0xFFF0EAD8),
            surfaceCard = Color(0xFF134E3A), primary = Color(0xFFD4AF37), secondary = Color(0xFF0F3D2E),
            textPrimary = Color(0xFFFDFBF7), textSecondary = Color(0xFFD1FAE5),
            borderColor = Color(0xFFD4AF37), borderWidth = 1.5.dp, cornerRadius = 14.dp,
            decorStyle = CardDecorStyle.ROYAL_DOUBLE_BORDER,
            tileTints = listOf(Color(0xFF165B44), Color(0xFF124B38), Color(0xFF14533E), Color(0xFF186048))
        )
        FluentThemeStyle.SWISS_GRID_TYPOGRAPHY -> FluentStyleSpec(
            bgTop = Color(0xFFFFFFFF), bgBottom = Color(0xFFF8FAFC),
            surfaceCard = Color(0xFFFFFFFF), primary = Color(0xFF1D4ED8), secondary = Color(0xFF09090B),
            textPrimary = Color(0xFF09090B), textSecondary = Color(0xFF3F3F46),
            borderColor = Color(0xFF09090B), borderWidth = 1.5.dp, cornerRadius = 2.dp,
            decorStyle = CardDecorStyle.SWISS_GRID,
            tileTints = listOf(Color(0xFFFFFFFF), Color(0xFFF8FAFC), Color(0xFFF8FAFC), Color(0xFFFFFFFF)),
            showDotGrid = true
        )
        FluentThemeStyle.ARCTIC_FROST_INDIGO -> FluentStyleSpec(
            bgTop = Color(0xFFEEF4FB), bgBottom = Color(0xFFE0E9F6),
            surfaceCard = Color(0xE6FFFFFF), primary = Color(0xFF4338CA), secondary = Color(0xFF0284C7),
            textPrimary = Color(0xFF1E1B4B), textSecondary = Color(0xFF4338CA),
            borderColor = Color(0xFFFFFFFF), borderWidth = 1.5.dp, cornerRadius = 20.dp,
            decorStyle = CardDecorStyle.GLASSMORPHIC,
            tileTints = listOf(Color(0xFFE2E8F8), Color(0xFFE8EEF9), Color(0xFFDDE5F7), Color(0xFFE5ECF9))
        )
        FluentThemeStyle.TERRACOTTA_OLIVE_CLAY -> FluentStyleSpec(
            bgTop = Color(0xFFF7EFE6), bgBottom = Color(0xFFEDE0D1),
            surfaceCard = Color(0xFFE07A5F), primary = Color(0xFF5F7161), secondary = Color(0xFFD06A4E),
            textPrimary = Color(0xFFFFFFFF), textSecondary = Color(0xFFFDF8F5),
            borderColor = Color(0x33FFFFFF), borderWidth = 1.dp, cornerRadius = 20.dp,
            decorStyle = CardDecorStyle.STANDARD,
            tileTints = listOf(Color(0xFFDF7A5E), Color(0xFF637664), Color(0xFFB38D6D), Color(0xFF81917B))
        )
        FluentThemeStyle.MONOCHROME_SLATE_AMBER -> FluentStyleSpec(
            bgTop = Color(0xFF121417), bgBottom = Color(0xFF1A1D21),
            surfaceCard = Color(0xFF22262C), primary = Color(0xFFF59E0B), secondary = Color(0xFFD97706),
            textPrimary = Color(0xFFF9FAFB), textSecondary = Color(0xFF9CA3AF),
            borderColor = Color(0xFF323842), borderWidth = 1.dp, cornerRadius = 16.dp,
            decorStyle = CardDecorStyle.BENTO_HAIRLINE,
            tileTints = listOf(Color(0xFF23272E), Color(0xFF262B33), Color(0xFF20242A), Color(0xFF252931))
        )
    }

    fun mapToShapeTheme(style: FluentThemeStyle): AppShapeTheme = when (style) {
        FluentThemeStyle.SKY_STONE_RIVER,
        FluentThemeStyle.OCEANIC_COBALT_CORAL -> AppShapeTheme.RIVER
        FluentThemeStyle.SPATIAL_GLASSMORPHISM,
        FluentThemeStyle.AURORA_COSMIC_DARK,
        FluentThemeStyle.ARCTIC_FROST_INDIGO,
        FluentThemeStyle.CYBERPUNK_NEON_NIGHTS -> AppShapeTheme.CRYSTAL
        FluentThemeStyle.NORDIC_EARTH_SAGE,
        FluentThemeStyle.JAPANESE_ZEN_WABI_SABI,
        FluentThemeStyle.ROYAL_EMERALD_IVORY -> AppShapeTheme.NATURE
        FluentThemeStyle.EDITORIAL_WARM_PAPER,
        FluentThemeStyle.VINTAGE_FIELD_GUIDE,
        FluentThemeStyle.DESERT_SANDSTONE_TURQUOISE,
        FluentThemeStyle.TERRACOTTA_OLIVE_CLAY,
        FluentThemeStyle.MODERN_NEO_BRUTALISM -> AppShapeTheme.STONE
        FluentThemeStyle.MIDNIGHT_OBSIDIAN_GOLD,
        FluentThemeStyle.GEOLOGICAL_OBSIDIAN_COPPER,
        FluentThemeStyle.MONOCHROME_SLATE_AMBER -> AppShapeTheme.OBSIDIAN_GOLD
        FluentThemeStyle.APPLE_BENTO_GRID,
        FluentThemeStyle.SCIFI_TECH_HUD,
        FluentThemeStyle.GAMIFIED_3D_PLAYFUL,
        FluentThemeStyle.MATERIAL_YOU_DYNAMIC,
        FluentThemeStyle.BAUHAUS_GEOMETRIC,
        FluentThemeStyle.SOFT_CLAYMORPHISM_3D,
        FluentThemeStyle.SWISS_GRID_TYPOGRAPHY -> AppShapeTheme.CLASSIC
    }

    fun shapesForStyle(style: FluentThemeStyle): Shapes {
        val spec = getSpec(style)
        val r = spec.cornerRadius
        val smallR = (r - 4.dp).coerceAtLeast(2.dp)
        val largeR = (r + 4.dp).coerceAtMost(32.dp)
        val xlR = (r + 8.dp).coerceAtMost(36.dp)
        return if (spec.decorStyle == CardDecorStyle.SCIFI_HUD) {
            Shapes(
                small = CutCornerShape(smallR),
                medium = CutCornerShape(r),
                large = CutCornerShape(largeR),
                extraLarge = CutCornerShape(xlR)
            )
        } else {
            Shapes(
                small = RoundedCornerShape(smallR),
                medium = RoundedCornerShape(r),
                large = RoundedCornerShape(largeR),
                extraLarge = RoundedCornerShape(xlR)
            )
        }
    }

    fun colorSchemeForStyle(style: FluentThemeStyle): Pair<ColorScheme, Boolean> {
        val spec = getSpec(style)
        val solidSurface = if (spec.surfaceCard.alpha < 0.92f) {
            spec.surfaceCard.compositeOver(spec.bgBottom)
        } else {
            spec.surfaceCard
        }
        val bgIsLight = spec.bgTop.luminance() > 0.42f
        val surfaceIsLight = solidSurface.luminance() > 0.42f
        val onBg = if (bgIsLight) {
            if (spec.textPrimary.luminance() < 0.35f) spec.textPrimary else Color(0xFF1C1917)
        } else {
            if (spec.textPrimary.luminance() > 0.50f) spec.textPrimary else Color(0xFFF8FAFC)
        }
        val onSurf = if (surfaceIsLight) {
            if (spec.textPrimary.luminance() < 0.35f) spec.textPrimary else Color(0xFF0F172A)
        } else {
            if (spec.textPrimary.luminance() > 0.50f) spec.textPrimary else Color(0xFFF8FAFC)
        }
        val onSurfVariant = if (surfaceIsLight) {
            if (spec.textSecondary.luminance() < 0.45f) spec.textSecondary else Color(0xFF475569)
        } else {
            if (spec.textSecondary.luminance() > 0.45f) spec.textSecondary else Color(0xFFCBD5E1)
        }
        val onPri = if (spec.primary.luminance() > 0.45f) Color(0xFF0F172A) else Color.White
        val onSec = if (spec.secondary.luminance() > 0.45f) Color(0xFF0F172A) else Color.White
        val priContainer = spec.primary.copy(alpha = if (style.isDark) 0.28f else 0.16f).compositeOver(solidSurface)
        val onPriContainer = if (priContainer.luminance() > 0.42f) Color(0xFF0F172A) else Color(0xFFF8FAFC)
        val surfVar = (if (surfaceIsLight) Color.Black else Color.White)
            .copy(alpha = 0.06f)
            .compositeOver(solidSurface)
        val solidOutline = if (spec.borderColor.alpha < 0.5f) {
            spec.borderColor.copy(alpha = 0.75f).compositeOver(solidSurface)
        } else {
            spec.borderColor
        }

        val scheme = if (style.isDark) {
            darkColorScheme(
                primary = spec.primary,
                onPrimary = onPri,
                primaryContainer = priContainer,
                onPrimaryContainer = onPriContainer,
                secondary = spec.secondary,
                onSecondary = onSec,
                background = spec.bgTop,
                onBackground = onBg,
                surface = solidSurface,
                onSurface = onSurf,
                surfaceVariant = surfVar,
                onSurfaceVariant = onSurfVariant,
                outline = solidOutline,
                outlineVariant = solidOutline.copy(alpha = 0.5f)
            )
        } else {
            lightColorScheme(
                primary = spec.primary,
                onPrimary = onPri,
                primaryContainer = priContainer,
                onPrimaryContainer = onPriContainer,
                secondary = spec.secondary,
                onSecondary = onSec,
                background = spec.bgTop,
                onBackground = onBg,
                surface = solidSurface,
                onSurface = onSurf,
                surfaceVariant = surfVar,
                onSurfaceVariant = onSurfVariant,
                outline = solidOutline,
                outlineVariant = solidOutline.copy(alpha = 0.5f)
            )
        }
        return scheme to style.isDark
    }

    fun shapesFor(theme: AppShapeTheme): Shapes = when (theme) {
        AppShapeTheme.STONE -> Shapes(
            small = CutCornerShape(8.dp),
            medium = CutCornerShape(14.dp),
            large = CutCornerShape(18.dp),
            extraLarge = CutCornerShape(24.dp)
        )
        AppShapeTheme.RIVER -> Shapes(
            small = RoundedCornerShape(14.dp),
            medium = RoundedCornerShape(topStart = 24.dp, topEnd = 10.dp, bottomEnd = 24.dp, bottomStart = 10.dp),
            large = RoundedCornerShape(28.dp),
            extraLarge = RoundedCornerShape(34.dp)
        )
        AppShapeTheme.CRYSTAL -> Shapes(
            small = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
            medium = CutCornerShape(topStart = 18.dp, topEnd = 6.dp, bottomEnd = 18.dp, bottomStart = 6.dp),
            large = CutCornerShape(22.dp),
            extraLarge = CutCornerShape(26.dp)
        )
        AppShapeTheme.NATURE -> Shapes(
            small = RoundedCornerShape(topStart = 12.dp, bottomEnd = 12.dp, topEnd = 4.dp, bottomStart = 4.dp),
            medium = RoundedCornerShape(topStart = 22.dp, bottomEnd = 22.dp, topEnd = 8.dp, bottomStart = 8.dp),
            large = RoundedCornerShape(26.dp),
            extraLarge = RoundedCornerShape(32.dp)
        )
        AppShapeTheme.OBSIDIAN_GOLD -> Shapes(
            small = CutCornerShape(4.dp),
            medium = CutCornerShape(8.dp),
            large = CutCornerShape(12.dp),
            extraLarge = CutCornerShape(16.dp)
        )
        AppShapeTheme.CLASSIC -> Shapes(
            small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(22.dp),
            extraLarge = RoundedCornerShape(28.dp)
        )
    }

    fun resolveCombinedColorScheme(
        appTheme: AppThemeOption,
        shapeTheme: AppShapeTheme,
        darkModeActive: Boolean
    ): Pair<ColorScheme, Boolean> {
        return when (shapeTheme) {
            AppShapeTheme.STONE -> if (darkModeActive) {
                darkColorScheme(
                    primary = Color(0xFFD6A87C),
                    onPrimary = Color(0xFF281A0D),
                    primaryContainer = Color(0xFF473A2C),
                    onPrimaryContainer = Color(0xFFF6E7D7),
                    secondary = Color(0xFFB59E84),
                    onSecondary = Color(0xFF251D15),
                    background = Color(0xFF1A1714),
                    onBackground = Color(0xFFF5EFE6),
                    surface = Color(0xFF25211C),
                    onSurface = Color(0xFFF5EFE6),
                    surfaceVariant = Color(0xFF332D26),
                    onSurfaceVariant = Color(0xFFD0C3B4),
                    outline = Color(0xFF7D6B57),
                    outlineVariant = Color(0xFF4B4136)
                ) to true
            } else {
                lightColorScheme(
                    primary = Color(0xFF7C5836),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFEADBC8),
                    onPrimaryContainer = Color(0xFF3E2914),
                    secondary = Color(0xFF5D6658),
                    onSecondary = Color.White,
                    background = Color(0xFFF5F0E8),
                    onBackground = Color(0xFF2C241B),
                    surface = Color(0xFFFAF6EE),
                    onSurface = Color(0xFF2C241B),
                    surfaceVariant = Color(0xFFE8DFD1),
                    onSurfaceVariant = Color(0xFF5C4F40),
                    outline = Color(0xFFA39079),
                    outlineVariant = Color(0xFFD8CCB9)
                ) to false
            }
            AppShapeTheme.RIVER -> if (darkModeActive) {
                darkColorScheme(
                    primary = Color(0xFF22D3EE),
                    onPrimary = Color(0xFF002730),
                    primaryContainer = Color(0xFF0B4958),
                    onPrimaryContainer = Color(0xFFCFFAFE),
                    secondary = Color(0xFF38BDF8),
                    onSecondary = Color(0xFF042438),
                    background = Color(0xFF041C24),
                    onBackground = Color(0xFFE6FAFE),
                    surface = Color(0xFF082935),
                    onSurface = Color(0xFFE6FAFE),
                    surfaceVariant = Color(0xFF0E3949),
                    onSurfaceVariant = Color(0xFF99E2EE),
                    outline = Color(0xFF165F73),
                    outlineVariant = Color(0xFF124656)
                ) to true
            } else {
                lightColorScheme(
                    primary = Color(0xFF0E7490),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFCFFAFE),
                    onPrimaryContainer = Color(0xFF083344),
                    secondary = Color(0xFF0284C7),
                    onSecondary = Color.White,
                    background = Color(0xFFECFDFD),
                    onBackground = Color(0xFF062C38),
                    surface = Color(0xFFFFFFFF),
                    onSurface = Color(0xFF062C38),
                    surfaceVariant = Color(0xFFD8F6FA),
                    onSurfaceVariant = Color(0xFF155E75),
                    outline = Color(0xFF5BC5D9),
                    outlineVariant = Color(0xFFA5E8F2)
                ) to false
            }
            AppShapeTheme.CRYSTAL -> if (darkModeActive) {
                darkColorScheme(
                    primary = Color(0xFF818CF8),
                    onPrimary = Color(0xFF121542),
                    primaryContainer = Color(0xFF262B70),
                    onPrimaryContainer = Color(0xFFE0E7FF),
                    secondary = Color(0xFF38BDF8),
                    onSecondary = Color(0xFF05243A),
                    background = Color(0xFF090E1E),
                    onBackground = Color(0xFFEEF2FF),
                    surface = Color(0xFF121932),
                    onSurface = Color(0xFFEEF2FF),
                    surfaceVariant = Color(0xFF1D274C),
                    onSurfaceVariant = Color(0xFFA5B4FC),
                    outline = Color(0xFF4F46E5),
                    outlineVariant = Color(0xFF2E3A6B)
                ) to true
            } else {
                lightColorScheme(
                    primary = Color(0xFF4338CA),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFE0E7FF),
                    onPrimaryContainer = Color(0xFF1E1B4B),
                    secondary = Color(0xFF0284C7),
                    onSecondary = Color.White,
                    background = Color(0xFFF3F6FF),
                    onBackground = Color(0xFF131936),
                    surface = Color(0xFFFFFFFF),
                    onSurface = Color(0xFF131936),
                    surfaceVariant = Color(0xFFE6ECFF),
                    onSurfaceVariant = Color(0xFF3B4372),
                    outline = Color(0xFF818CF8),
                    outlineVariant = Color(0xFFC7D2FE)
                ) to false
            }
            AppShapeTheme.NATURE -> if (darkModeActive) {
                darkColorScheme(
                    primary = Color(0xFF4ADE80),
                    onPrimary = Color(0xFF052E14),
                    primaryContainer = Color(0xFF1B4328),
                    onPrimaryContainer = Color(0xFFD9F9E3),
                    secondary = Color(0xFFD97706),
                    onSecondary = Color(0xFF2C1600),
                    background = Color(0xFF121811),
                    onBackground = Color(0xFFEDF7EA),
                    surface = Color(0xFF1A2318),
                    onSurface = Color(0xFFEDF7EA),
                    surfaceVariant = Color(0xFF253222),
                    onSurfaceVariant = Color(0xFFA7D7AD),
                    outline = Color(0xFF4B7C55),
                    outlineVariant = Color(0xFF314D35)
                ) to true
            } else {
                lightColorScheme(
                    primary = Color(0xFF15803D),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFDCFCE7),
                    onPrimaryContainer = Color(0xFF14532D),
                    secondary = Color(0xFFA16207),
                    onSecondary = Color.White,
                    background = Color(0xFFF4F7EE),
                    onBackground = Color(0xFF1E2B1A),
                    surface = Color(0xFFFDFCF7),
                    onSurface = Color(0xFF1E2B1A),
                    surfaceVariant = Color(0xFFE4EDDB),
                    onSurfaceVariant = Color(0xFF3E5636),
                    outline = Color(0xFF84A978),
                    outlineVariant = Color(0xFFC5D8B9)
                ) to false
            }
            AppShapeTheme.OBSIDIAN_GOLD -> darkColorScheme(
                primary = Color(0xFFD4AF37),
                onPrimary = Color(0xFF1B1400),
                primaryContainer = Color(0xFF3B2E0D),
                onPrimaryContainer = Color(0xFFFFEBA8),
                secondary = Color(0xFFF5D061),
                onSecondary = Color(0xFF221800),
                tertiary = Color(0xFFE2E8F0),
                onTertiary = Color(0xFF0F172A),
                background = Color(0xFF09090B),
                onBackground = Color(0xFFFAF6EC),
                surface = Color(0xFF141417),
                onSurface = Color(0xFFFAF6EC),
                surfaceVariant = Color(0xFF211F1A),
                onSurfaceVariant = Color(0xFFE5C878),
                outline = Color(0xFFD4AF37),
                outlineVariant = Color(0xFF4D3F16)
            ) to true
            AppShapeTheme.CLASSIC -> resolveColorScheme(appTheme, darkModeActive)
        }
    }

    fun specFor(theme: AppShapeTheme, colorScheme: ColorScheme): ShapeThemeSpec {
        val (width, borderColor, glow) = when (theme) {
            AppShapeTheme.STONE -> Triple(2.dp, colorScheme.outline, Color(0xFFD4A373))
            AppShapeTheme.RIVER -> Triple(1.2.dp, colorScheme.primary.copy(alpha = 0.40f), Color(0xFF22D3EE))
            AppShapeTheme.CRYSTAL -> Triple(1.5.dp, Color(0xFF818CF8).copy(alpha = 0.65f), Color(0xFF38BDF8))
            AppShapeTheme.NATURE -> Triple(1.2.dp, Color(0xFF6B8E23).copy(alpha = 0.50f), Color(0xFF4ADE80))
            AppShapeTheme.OBSIDIAN_GOLD -> Triple(1.5.dp, Color(0xFFD4AF37).copy(alpha = 0.80f), Color(0xFFF5D061))
            AppShapeTheme.CLASSIC -> Triple(1.dp, colorScheme.outlineVariant, colorScheme.primary)
        }
        return ShapeThemeSpec(
            shapeTheme = theme,
            shapes = shapesFor(theme),
            borderWidth = width,
            borderColor = borderColor,
            glowAccent = glow,
            surfaceTint = colorScheme.surface
        )
    }
}

@Composable
fun FluentThemeBackground(
    style: FluentThemeStyle,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val spec = remember(style) { AppShapeThemeEngine.getSpec(style) }
    val topColor by animateColorAsState(spec.bgTop, tween(400), label = "bgTop")
    val bottomColor by animateColorAsState(spec.bgBottom, tween(400), label = "bgBottom")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .drawBehind {
                if (spec.showDotGrid) {
                    val step = 24.dp.toPx()
                    val dotColor = spec.primary.copy(alpha = 0.14f)
                    var x = step
                    while (x < size.width) {
                        var y = step
                        while (y < size.height) {
                            drawCircle(dotColor, radius = 1.2.dp.toPx(), center = Offset(x, y))
                            y += step
                        }
                        x += step
                    }
                }
            },
        content = content
    )
}

@Composable
fun FluentStyledCard(
    style: FluentThemeStyle,
    modifier: Modifier = Modifier,
    tileIndex: Int = -1,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val spec = remember(style) { AppShapeThemeEngine.getSpec(style) }
    val haptic = LocalHapticFeedback.current
    val baseFill = if (tileIndex in spec.tileTints.indices) spec.tileTints[tileIndex] else spec.surfaceCard
    val animatedFill by animateColorAsState(baseFill, tween(350), label = "cardFill")
    val shape = RoundedCornerShape(spec.cornerRadius)

    val clickMod = if (onClick != null) {
        Modifier.clickable {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
    } else Modifier

    Box(
        modifier = modifier
            .drawBehind {
                when (spec.decorStyle) {
                    CardDecorStyle.NEO_BRUTALIST -> {
                        val offsetPx = 4.dp.toPx()
                        drawRoundRect(
                            color = spec.borderColor,
                            topLeft = Offset(offsetPx, offsetPx),
                            size = size,
                            cornerRadius = CornerRadius(spec.cornerRadius.toPx())
                        )
                    }
                    CardDecorStyle.NEON_GLOW -> {
                        drawRoundRect(
                            color = spec.primary.copy(alpha = 0.25f),
                            topLeft = Offset(-2.dp.toPx(), -2.dp.toPx()),
                            size = Size(size.width + 4.dp.toPx(), size.height + 4.dp.toPx()),
                            cornerRadius = CornerRadius((spec.cornerRadius + 2.dp).toPx())
                        )
                    }
                    CardDecorStyle.CLAYMORPHISM_3D -> {
                        drawRoundRect(
                            color = Color.Black.copy(alpha = 0.10f),
                            topLeft = Offset(0f, 5.dp.toPx()),
                            size = size,
                            cornerRadius = CornerRadius(spec.cornerRadius.toPx())
                        )
                    }
                    else -> Unit
                }
            }
            .clip(shape)
            .background(animatedFill)
            .border(spec.borderWidth, spec.borderColor, shape)
            .drawWithContent {
                drawContent()
                when (spec.decorStyle) {
                    CardDecorStyle.SCIFI_HUD -> {
                        val cLen = 14.dp.toPx()
                        val stroke = 2.5.dp.toPx()
                        val glow = spec.primary
                        drawLine(glow, Offset(0f, 0f), Offset(cLen, 0f), stroke)
                        drawLine(glow, Offset(0f, 0f), Offset(0f, cLen), stroke)
                        drawLine(glow, Offset(size.width - cLen, size.height), Offset(size.width, size.height), stroke)
                        drawLine(glow, Offset(size.width, size.height - cLen), Offset(size.width, size.height), stroke)
                    }
                    CardDecorStyle.ROYAL_DOUBLE_BORDER -> {
                        val inset = 4.dp.toPx()
                        drawRoundRect(
                            color = spec.borderColor.copy(alpha = 0.55f),
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - inset * 2, size.height - inset * 2),
                            cornerRadius = CornerRadius((spec.cornerRadius - 3.dp).coerceAtLeast(2.dp).toPx()),
                            style = Stroke(width = 0.8.dp.toPx())
                        )
                    }
                    CardDecorStyle.CLAYMORPHISM_3D -> {
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.55f), Color.Transparent)
                            ),
                            size = Size(size.width, size.height * 0.45f),
                            cornerRadius = CornerRadius(spec.cornerRadius.toPx())
                        )
                    }
                    CardDecorStyle.EDITORIAL_RULE -> {
                        drawLine(
                            color = spec.primary.copy(alpha = 0.55f),
                            start = Offset(12.dp.toPx(), 0f),
                            end = Offset(size.width - 12.dp.toPx(), 0f),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                    else -> Unit
                }
            }
            .then(clickMod)
            .padding(16.dp)
    ) {
        CompositionLocalProvider(LocalContentColor provides spec.textPrimary) {
            Column(content = content)
        }
    }
}

@Composable
fun FluentThemeGalleryCard(
    style: FluentThemeStyle,
    isSelected: Boolean,
    onSelectStyle: (FluentThemeStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    val spec = remember(style) { AppShapeThemeEngine.getSpec(style) }
    val chipOnPrimary = remember(spec.primary) {
        if (spec.primary.luminance() > 0.55f) Color(0xFF0F172A) else Color.White
    }

    FluentStyledCard(
        style = style,
        tileIndex = 0,
        onClick = { onSelectStyle(style) },
        modifier = modifier
            .fillMaxWidth()
            .height(145.dp)
            .testTag("fluent_theme_${style.id}")
            .then(
                if (isSelected) {
                    Modifier.border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(spec.cornerRadius))
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "#${style.id}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = spec.primary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                spec.tileTints.take(3).forEach { tint ->
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(tint)
                            .border(0.5.dp, spec.borderColor, CircleShape)
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = style.titleAr,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = spec.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = style.titleEn,
            fontSize = 11.sp,
            color = spec.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.weight(1f))
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (isSelected) spec.primary else spec.primary.copy(alpha = 0.16f)
        ) {
            Text(
                text = if (isSelected) "✓ مُفعّل حالياً" else "تطبيق الشكل",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isSelected) chipOnPrimary else spec.primary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun FluentThemeGallery(
    selectedStyle: FluentThemeStyle,
    onSelectStyle: (FluentThemeStyle) -> Unit,
    modifier: Modifier = Modifier,
    syncLiveIcon: Boolean = true
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        items(FluentThemeStyle.entries) { style ->
            FluentThemeGalleryCard(
                style = style,
                isSelected = style == selectedStyle,
                onSelectStyle = { chosen ->
                    if (syncLiveIcon) {
                        com.englishmastery.fluentpath.LiveIconManager.syncIconWithTheme(context, chosen)
                        runCatching {
                            android.widget.Toast.makeText(
                                context,
                                com.englishmastery.fluentpath.LiveIconManager.LIVE_ICON_TOAST_AR,
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                    onSelectStyle(chosen)
                }
            )
        }
    }
}

/**
 * Procedural 0MB Compose Canvas ambient background aligned with either the selected
 * FluentThemeStyle (24-theme engine) or fallback AppShapeTheme.
 */
@Composable
fun AppThemedBackground(
    shapeTheme: AppShapeTheme,
    fluentStyle: FluentThemeStyle? = LocalFluentThemeStyle.current,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    if (fluentStyle != null) {
        FluentThemeBackground(style = fluentStyle, modifier = modifier, content = content)
        return
    }

    val bgColor = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val transition = rememberInfiniteTransition(label = "theme_bg_anim")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_phase"
    )
    val sweep by transition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_sweep"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (shapeTheme) {
                AppShapeTheme.RIVER -> {
                    for (layer in 0..2) {
                        val path = Path()
                        val baseY = h * (0.76f + layer * 0.08f)
                        val amp = 18f + layer * 8f
                        path.moveTo(0f, h)
                        path.lineTo(0f, baseY)
                        var x = 0f
                        while (x <= w + 24f) {
                            val y = baseY + sin((x / w) * 2 * PI + phase + layer * 1.1).toFloat() * amp
                            path.lineTo(x, y)
                            x += 24f
                        }
                        path.lineTo(w, h)
                        path.close()
                        drawPath(
                            path = path,
                            color = primary.copy(alpha = 0.05f + layer * 0.03f)
                        )
                    }
                }
                AppShapeTheme.CRYSTAL -> {
                    val facet1 = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(w * 0.65f, 0f)
                        lineTo(w * 0.25f, h * 0.42f)
                        close()
                    }
                    drawPath(facet1, color = primary.copy(alpha = 0.06f))
                    val beamX = w * sweep
                    drawLine(
                        brush = Brush.linearGradient(
                            listOf(Color.Transparent, Color(0xFF38BDF8).copy(alpha = 0.14f), Color.Transparent),
                            start = Offset(beamX - 180f, 0f),
                            end = Offset(beamX + 180f, h)
                        ),
                        start = Offset(beamX - 140f, 0f),
                        end = Offset(beamX + 140f, h),
                        strokeWidth = 110f
                    )
                }
                AppShapeTheme.STONE -> {
                    val rockColor = primary.copy(alpha = 0.06f)
                    for (i in 1..4) {
                        val y = h * (0.18f * i)
                        val path = Path().apply {
                            moveTo(0f, y)
                            lineTo(w * 0.35f, y - 14f)
                            lineTo(w * 0.68f, y + 10f)
                            lineTo(w, y - 6f)
                        }
                        drawPath(path, color = rockColor, style = Stroke(width = 2.5f))
                    }
                }
                AppShapeTheme.NATURE -> {
                    drawCircle(
                        color = primary.copy(alpha = 0.07f),
                        radius = w * 0.36f,
                        center = Offset(w * 0.88f, h * (0.12f + 0.015f * sin(phase)))
                    )
                    drawCircle(
                        color = Color(0xFFA16207).copy(alpha = 0.05f),
                        radius = w * 0.42f,
                        center = Offset(w * 0.10f, h * (0.88f + 0.015f * cos(phase)))
                    )
                }
                AppShapeTheme.OBSIDIAN_GOLD -> {
                    val gold = Color(0xFFD4AF37)
                    val shineX = w * sweep
                    drawLine(
                        brush = Brush.linearGradient(
                            listOf(Color.Transparent, gold.copy(alpha = 0.10f), Color.Transparent),
                            start = Offset(shineX - 160f, 0f),
                            end = Offset(shineX + 160f, h)
                        ),
                        start = Offset(shineX - 120f, 0f),
                        end = Offset(shineX + 120f, h),
                        strokeWidth = 90f
                    )
                    drawCircle(
                        color = gold.copy(alpha = 0.16f + 0.08f * sin(phase)),
                        radius = 4f,
                        center = Offset(w * 0.82f, h * 0.16f)
                    )
                    drawCircle(
                        color = gold.copy(alpha = 0.14f + 0.08f * cos(phase)),
                        radius = 3f,
                        center = Offset(w * 0.22f, h * 0.72f)
                    )
                }
                AppShapeTheme.CLASSIC -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(primary.copy(alpha = 0.07f), Color.Transparent),
                            center = Offset(w * 0.85f, h * 0.08f),
                            radius = w * 0.55f
                        ),
                        radius = w * 0.55f,
                        center = Offset(w * 0.85f, h * 0.08f)
                    )
                }
            }
        }
        content()
    }
}

@Composable
fun AppThemedCard(
    shapeTheme: AppShapeTheme = LocalShapeTheme.current,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    tonalElevation: Dp = if (shapeTheme == AppShapeTheme.STONE || shapeTheme == AppShapeTheme.OBSIDIAN_GOLD) 4.dp else 1.dp,
    content: @Composable () -> Unit
) {
    val fluentStyle = LocalFluentThemeStyle.current
    if (fluentStyle != null) {
        val fSpec = remember(fluentStyle) { AppShapeThemeEngine.getSpec(fluentStyle) }
        val useThemeSurface = containerColor == MaterialTheme.colorScheme.surface
        val resolvedBg = if (useThemeSurface) fSpec.surfaceCard else containerColor
        val resolvedFg = if (useThemeSurface) fSpec.textPrimary else contentColor
        val resolvedShape = RoundedCornerShape(fSpec.cornerRadius)

        Surface(
            modifier = modifier
                .drawBehind {
                    when (fSpec.decorStyle) {
                        CardDecorStyle.NEO_BRUTALIST -> {
                            val offsetPx = 4.dp.toPx()
                            drawRoundRect(
                                color = fSpec.borderColor,
                                topLeft = Offset(offsetPx, offsetPx),
                                size = size,
                                cornerRadius = CornerRadius(fSpec.cornerRadius.toPx())
                            )
                        }
                        CardDecorStyle.NEON_GLOW -> {
                            drawRoundRect(
                                color = fSpec.primary.copy(alpha = 0.22f),
                                topLeft = Offset(-2.dp.toPx(), -2.dp.toPx()),
                                size = Size(size.width + 4.dp.toPx(), size.height + 4.dp.toPx()),
                                cornerRadius = CornerRadius((fSpec.cornerRadius + 2.dp).toPx())
                            )
                        }
                        CardDecorStyle.CLAYMORPHISM_3D -> {
                            drawRoundRect(
                                color = Color.Black.copy(alpha = 0.09f),
                                topLeft = Offset(0f, 4.dp.toPx()),
                                size = size,
                                cornerRadius = CornerRadius(fSpec.cornerRadius.toPx())
                            )
                        }
                        else -> Unit
                    }
                }
                .drawWithContent {
                    drawContent()
                    when (fSpec.decorStyle) {
                        CardDecorStyle.SCIFI_HUD -> {
                            val cLen = 12.dp.toPx()
                            val stroke = 2.dp.toPx()
                            val glow = fSpec.primary
                            drawLine(glow, Offset(0f, 0f), Offset(cLen, 0f), stroke)
                            drawLine(glow, Offset(0f, 0f), Offset(0f, cLen), stroke)
                            drawLine(glow, Offset(size.width - cLen, size.height), Offset(size.width, size.height), stroke)
                            drawLine(glow, Offset(size.width, size.height - cLen), Offset(size.width, size.height), stroke)
                        }
                        CardDecorStyle.ROYAL_DOUBLE_BORDER -> {
                            val inset = 4.dp.toPx()
                            drawRoundRect(
                                color = fSpec.borderColor.copy(alpha = 0.50f),
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - inset * 2, size.height - inset * 2),
                                cornerRadius = CornerRadius((fSpec.cornerRadius - 3.dp).coerceAtLeast(2.dp).toPx()),
                                style = Stroke(width = 0.8.dp.toPx())
                            )
                        }
                        CardDecorStyle.EDITORIAL_RULE -> {
                            drawLine(
                                color = fSpec.primary.copy(alpha = 0.50f),
                                start = Offset(12.dp.toPx(), 0f),
                                end = Offset(size.width - 12.dp.toPx(), 0f),
                                strokeWidth = 2.dp.toPx()
                            )
                        }
                        else -> Unit
                    }
                },
            shape = resolvedShape,
            color = resolvedBg,
            contentColor = resolvedFg,
            tonalElevation = 0.dp,
            shadowElevation = if (fSpec.decorStyle == CardDecorStyle.CLAYMORPHISM_3D) 4.dp else 0.dp,
            border = BorderStroke(fSpec.borderWidth, fSpec.borderColor),
            content = content
        )
        return
    }

    val spec = AppShapeThemeEngine.specFor(shapeTheme, MaterialTheme.colorScheme)
    Surface(
        modifier = modifier,
        shape = shape,
        color = if (shapeTheme == AppShapeTheme.CRYSTAL) containerColor.copy(alpha = 0.88f) else containerColor,
        contentColor = contentColor,
        tonalElevation = tonalElevation,
        shadowElevation = if (shapeTheme == AppShapeTheme.STONE) 4.dp else 1.dp,
        border = BorderStroke(spec.borderWidth, spec.borderColor),
        content = content
    )
}
