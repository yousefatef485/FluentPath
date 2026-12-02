package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeAndIconStudioScreen(
    settings: AppSettings,
    onSelectShapeTheme: (AppShapeTheme) -> Unit,
    onSelectLauncherIcon: (LauncherIconOption) -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("استوديو الأشكال والأيقونات الحية", fontWeight = FontWeight.Bold)
                        Text(
                            "Live Icons & Multi-Shape Theme Engine (0MB)",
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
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
                                "الثيم الهندسي النشط: ${settings.shapeTheme.labelAr}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "يتغير شكل البطاقات والحدود والألوان والخلفيات المتحركة فورياً دون أي حجم إضافي.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    "1. اختر شكل وهوية التطبيق (6 أشكال تفاعلية)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(AppShapeTheme.entries) { themeOption ->
                val selected = settings.shapeTheme == themeOption
                val previewShapes = AppShapeThemeEngine.shapesFor(themeOption)
                val previewSwatch = when (themeOption) {
                    AppShapeTheme.STONE -> Triple(Color(0xFF7C5836), Color(0xFFEADBC8), "حواف مشطوفة ثلاثية الأبعاد وتدرجات صخرية دافئة")
                    AppShapeTheme.RIVER -> Triple(Color(0xFF0E7490), Color(0xFFCFFAFE), "أمواج مائية متحركة وزوايا عضوية انسيابية")
                    AppShapeTheme.CRYSTAL -> Triple(Color(0xFF4338CA), Color(0xFFE0E7FF), "بطاقات بلورية متعددة الأضلاع مع انعكاس ضوئي")
                    AppShapeTheme.NATURE -> Triple(Color(0xFF15803D), Color(0xFFDCFCE7), "أشكال أوراق الشجر والأخشاب الهادئة")
                    AppShapeTheme.OBSIDIAN_GOLD -> Triple(Color(0xFFD4AF37), Color(0xFF141417), "ثيم داكن فاخر بإطارات ذهبية لامعة")
                    AppShapeTheme.CLASSIC -> Triple(Color(0xFF0284C7), Color(0xFFE0F2FE), "التصميم العصري المتوازن والواضح")
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shape_theme_${themeOption.id}")
                        .clickable { onSelectShapeTheme(themeOption) },
                    shape = previewShapes.medium,
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (selected) 2.2.dp else 1.dp,
                        color = if (selected) previewSwatch.first else MaterialTheme.colorScheme.outlineVariant
                    ),
                    tonalElevation = if (selected) 4.dp else 1.dp
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(previewSwatch.second, previewShapes.small),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Palette,
                                contentDescription = themeOption.labelEn,
                                tint = previewSwatch.first
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${themeOption.labelAr} · ${themeOption.labelEn}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                previewSwatch.third,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selected) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    "2. أيقونة التطبيق على شاشة الهاتف (Dynamic Launcher Icon)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "يمكنك تغيير أيقونة FluentPath الخارجية لتتطابق مع ذوقك (قد يعيد النظام تحديث شاشة التطبيقات خلال لحظات).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(LauncherIconOption.entries) { iconOpt ->
                        val isSelected = settings.launcherIcon == iconOpt
                        val badgeColor = when (iconOpt) {
                            LauncherIconOption.DEFAULT -> Color(0xFF0284C7)
                            LauncherIconOption.STONE -> Color(0xFF8C7B65)
                            LauncherIconOption.RIVER -> Color(0xFF06B6D4)
                            LauncherIconOption.CRYSTAL -> Color(0xFF4F46E5)
                            LauncherIconOption.GOLD -> Color(0xFFD4AF37)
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
                                if (isSelected) badgeColor else MaterialTheme.colorScheme.outlineVariant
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
                                            LauncherIconOption.RIVER -> LiveIconKind.RIVER_DROP
                                            LauncherIconOption.CRYSTAL -> LiveIconKind.CRYSTAL_PRISM
                                            LauncherIconOption.STONE -> LiveIconKind.BOOK_FLIP
                                            LauncherIconOption.GOLD -> LiveIconKind.AI_COMPASS_STAR
                                            LauncherIconOption.DEFAULT -> LiveIconKind.STREAK_FLAME
                                        },
                                        size = 26.dp,
                                        tint = Color.White,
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
