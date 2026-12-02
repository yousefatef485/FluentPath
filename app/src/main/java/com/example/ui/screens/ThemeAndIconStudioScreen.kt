package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.data.AppShapeTheme
import com.example.data.LauncherIconOption
import com.example.ui.components.LiveIconKind
import com.example.ui.components.LiveThemeIcon
import com.example.ui.theme.AppShapeThemeEngine
import com.example.ui.theme.AppThemedCard
import com.example.ui.theme.FluentFontChoice
import com.example.ui.theme.FluentThemeGalleryCard
import com.example.ui.theme.FluentThemeStyle

private enum class ThemeGalleryFilter(val labelAr: String) {
    ALL("الكل (24)"),
    LIGHT("نهاري (16)"),
    DARK("ليلي (8)")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeAndIconStudioScreen(
    settings: AppSettings,
    onSelectShapeTheme: (AppShapeTheme) -> Unit,
    onSelectFluentStyle: (FluentThemeStyle) -> Unit = {},
    onSelectFontChoice: (FluentFontChoice) -> Unit = {},
    onSelectLauncherIcon: (LauncherIconOption) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val activeFluentStyle = remember(settings.fluentThemeStyleId) {
        FluentThemeStyle.fromKey(settings.fluentThemeStyleId)
    }
    val activeFontChoice = remember(settings.fluentFontChoiceId) {
        FluentFontChoice.fromKey(settings.fluentFontChoiceId)
    }
    var filter by remember { mutableStateOf(ThemeGalleryFilter.ALL) }
    val filteredStyles = remember(filter) {
        when (filter) {
            ThemeGalleryFilter.ALL -> FluentThemeStyle.entries
            ThemeGalleryFilter.LIGHT -> FluentThemeStyle.entries.filter { !it.isDark }
            ThemeGalleryFilter.DARK -> FluentThemeStyle.entries.filter { it.isDark }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("استوديو الثيمات والأيقونات الحية", fontWeight = FontWeight.Bold)
                        Text(
                            "24 Visual Themes · Offline Kufic/Times Fonts · Live Icons",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("theme_studio_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(2) }) {
                AppThemedCard(shapeTheme = settings.shapeTheme, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        LiveThemeIcon(
                            kind = when (settings.shapeTheme) {
                                AppShapeTheme.RIVER -> LiveIconKind.RIVER_DROP
                                AppShapeTheme.CRYSTAL -> LiveIconKind.CRYSTAL_PRISM
                                AppShapeTheme.STONE -> LiveIconKind.BOOK_FLIP
                                AppShapeTheme.OBSIDIAN_GOLD -> LiveIconKind.AI_COMPASS_STAR
                                else -> LiveIconKind.STREAK_FLAME
                            },
                            size = 42.dp,
                            contentDescription = "Active live theme icon"
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (activeFluentStyle != null) {
                                    "الثيم النشط: #${activeFluentStyle.id} ${activeFluentStyle.titleAr}"
                                } else {
                                    "الثيم الهندسي النشط: ${settings.shapeTheme.labelAr}"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "اختر من بين 24 تصميماً متكاملاً (خلفيات متدرجة، حواف نيو-بروتاليست، زجاجية، وHUD تقني) بدون أي حجم إضافي.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item(span = { GridItemSpan(2) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "1. معرض الثيمات الـ 24 الكامل (24 Complete Theme Styles)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeGalleryFilter.entries.forEach { f ->
                            FilterChip(
                                selected = filter == f,
                                onClick = { filter = f },
                                label = { Text(f.labelAr) },
                                modifier = Modifier.testTag("fluent_theme_filter_${f.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            items(filteredStyles, key = { it.id }) { style ->
                FluentThemeGalleryCard(
                    style = style,
                    isSelected = activeFluentStyle == style,
                    onSelectStyle = onSelectFluentStyle
                )
            }

            item(span = { GridItemSpan(2) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "2. حزم الخطوط الكلاسيكية والمزدوجة (Offline Typography)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "خطوط محلية مدمجة بالكامل (الكوفي العربي + تايمز نيو رومان Tinos) تعمل Offline 100%.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(FluentFontChoice.entries) { choice ->
                            val isSelected = activeFontChoice == choice
                            Surface(
                                modifier = Modifier
                                    .width(210.dp)
                                    .testTag("font_choice_${choice.name.lowercase()}")
                                    .clickable { onSelectFontChoice(choice) },
                                shape = MaterialTheme.shapes.medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    if (isSelected) 2.dp else 1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = choice.titleAr,
                                        fontFamily = choice.family,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = choice.titleEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (isSelected) "✓ مُفعّل الآن" else "تطبيق الخط",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(span = { GridItemSpan(2) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "3. الهندسة السريعة للإطارات (6 Shape Geometries)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(AppShapeTheme.entries) { themeOption ->
                            val selected = activeFluentStyle == null && settings.shapeTheme == themeOption
                            val previewShapes = AppShapeThemeEngine.shapesFor(themeOption)
                            val accent = when (themeOption) {
                                AppShapeTheme.STONE -> Color(0xFF7C5836)
                                AppShapeTheme.RIVER -> Color(0xFF0E7490)
                                AppShapeTheme.CRYSTAL -> Color(0xFF4338CA)
                                AppShapeTheme.NATURE -> Color(0xFF15803D)
                                AppShapeTheme.OBSIDIAN_GOLD -> Color(0xFFD4AF37)
                                AppShapeTheme.CLASSIC -> Color(0xFF0284C7)
                            }
                            Surface(
                                modifier = Modifier
                                    .width(154.dp)
                                    .testTag("shape_theme_${themeOption.id}")
                                    .clickable { onSelectShapeTheme(themeOption) },
                                shape = previewShapes.medium,
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (selected) 2.2.dp else 1.dp,
                                    color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Palette,
                                        contentDescription = themeOption.labelEn,
                                        tint = accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            themeOption.labelAr,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Text(
                                            themeOption.labelEn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(span = { GridItemSpan(2) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "4. الأيقونات الحية المتغيرة (8 Live Adaptive Icons)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "تتبدل الأيقونة تلقائياً مع النمط المختار، أو يمكنك تثبيت أي أيقونة يدوياً دون إغلاق التطبيق.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(LauncherIconOption.entries) { iconOpt ->
                            val isSelected = settings.launcherIcon == iconOpt
                            val (badgeColor, fgTint) = when (iconOpt) {
                                LauncherIconOption.DEFAULT -> Color(0xFF091326) to Color(0xFFF59E0B)
                                LauncherIconOption.SKY -> Color(0xFF0284C7) to Color.White
                                LauncherIconOption.EMERALD -> Color(0xFF0F3D2E) to Color(0xFFD4AF37)
                                LauncherIconOption.CYAN -> Color(0xFF060D14) to Color(0xFF06B6D4)
                                LauncherIconOption.PURPLE -> Color(0xFF24114A) to Color(0xFFC084FC)
                                LauncherIconOption.COPPER -> Color(0xFF1E1814) to Color(0xFFD97736)
                                LauncherIconOption.SAND -> Color(0xFFEDE2CE) to Color(0xFF291D12)
                                LauncherIconOption.MINIMAL -> Color(0xFFFAFAFA) to Color(0xFF09090B)
                            }
                            Surface(
                                modifier = Modifier
                                    .width(136.dp)
                                    .testTag("launcher_icon_${iconOpt.id}")
                                    .clickable { onSelectLauncherIcon(iconOpt) },
                                shape = MaterialTheme.shapes.medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    if (isSelected) 2.dp else 1.dp,
                                    if (isSelected) fgTint else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .background(badgeColor, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        LiveThemeIcon(
                                            kind = when (iconOpt) {
                                                LauncherIconOption.DEFAULT -> LiveIconKind.AI_COMPASS_STAR
                                                LauncherIconOption.SKY -> LiveIconKind.RIVER_DROP
                                                LauncherIconOption.EMERALD -> LiveIconKind.STREAK_FLAME
                                                LauncherIconOption.CYAN -> LiveIconKind.CRYSTAL_PRISM
                                                LauncherIconOption.PURPLE -> LiveIconKind.CRYSTAL_PRISM
                                                LauncherIconOption.COPPER -> LiveIconKind.BOOK_FLIP
                                                LauncherIconOption.SAND -> LiveIconKind.BOOK_FLIP
                                                LauncherIconOption.MINIMAL -> LiveIconKind.STREAK_FLAME
                                            },
                                            size = 26.dp,
                                            tint = fgTint,
                                            contentDescription = iconOpt.labelEn
                                        )
                                    }
                                    Text(
                                        iconOpt.labelAr,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        if (isSelected) "نشطة الآن ✓" else "تطبيق الأيقونة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
