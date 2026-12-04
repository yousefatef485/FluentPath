package com.example.ui.screens

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.R
import com.example.data.AppSettings
import com.example.ui.theme.AppShapeTheme
import com.example.ui.components.LiveIconKind
import com.example.ui.components.LiveThemeIcon
import com.example.ui.theme.AppShapeThemeEngine
import com.example.ui.theme.FluentPathTheme
import com.example.ui.theme.LocalFluentTypographyConfig
import com.example.ui.theme.LocalShapeTheme
import com.example.ui.theme.PlusJakartaFamily
import com.example.ui.theme.ReadexProFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class WelcomeFeatureSlide(
    val badge: String,
    val titleAr: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val iconKind: LiveIconKind,
    val accentTint: Color
)

private val WarmGoldHalo = Color(0xFFF5B041)
private val SoftGoldHighlight = Color(0xFFFCE4A6)
private val NightNavyTop = Color(0xFF0B1220)
private val NightEmeraldMid = Color(0xFF0E182A)
private val NightSlateBottom = Color(0xFF111C30)

@Composable
fun WelcomeScreen(
    onGuestContinue: () -> Unit,
    onGoogleSignInClick: () -> Unit,
    onToggleLanguage: () -> Unit = {},
    isGoogleLoading: Boolean = false,
    isCheckingSession: Boolean = false,
    errorMessage: String? = null
) {
    val isPreview = LocalInspectionMode.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val shapeTheme = LocalShapeTheme.current
    val typoConfig = LocalFluentTypographyConfig.current

    // Staggered entrance visibility (pre-expanded in Compose Preview)
    var showTopBar by remember { mutableStateOf(isPreview) }
    var showHero by remember { mutableStateOf(isPreview) }
    var showCarousel by remember { mutableStateOf(isPreview) }
    var showActions by remember { mutableStateOf(isPreview) }

    LaunchedEffect(isPreview) {
        if (!isPreview) {
            showTopBar = true
            delay(70)
            showHero = true
            delay(90)
            showCarousel = true
            delay(90)
            showActions = true
        }
    }

    // Ensure status/nav bars remain crisp white on the dark editorial welcome background
    val view = LocalView.current
    if (!isPreview && !view.isInEditMode) {
        DisposableEffect(view) {
            val window = (view.context as? Activity)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            val prevLightStatus = controller?.isAppearanceLightStatusBars
            val prevLightNav = controller?.isAppearanceLightNavigationBars
            controller?.isAppearanceLightStatusBars = false
            controller?.isAppearanceLightNavigationBars = false
            onDispose {
                if (prevLightStatus != null) controller.isAppearanceLightStatusBars = prevLightStatus
                if (prevLightNav != null) controller.isAppearanceLightNavigationBars = prevLightNav
            }
        }
    }

    // Adapt palette softly to active AppShapeTheme while keeping Flagship Night Luxury aesthetic
    val themePalette = remember(shapeTheme) {
        when (shapeTheme) {
            AppShapeTheme.RIVER -> Triple(Color(0xFF061522), Color(0xFF0B2235), Color(0xFF22D3EE))
            AppShapeTheme.CRYSTAL -> Triple(Color(0xFF090D1F), Color(0xFF131B38), Color(0xFF818CF8))
            AppShapeTheme.NATURE -> Triple(Color(0xFF0B1612), Color(0xFF12231B), Color(0xFF4ADE80))
            AppShapeTheme.STONE -> Triple(Color(0xFF14110F), Color(0xFF221C17), Color(0xFFD6A87C))
            AppShapeTheme.OBSIDIAN_GOLD -> Triple(Color(0xFF08080A), Color(0xFF15130E), Color(0xFFD4AF37))
            AppShapeTheme.CLASSIC -> Triple(NightNavyTop, NightSlateBottom, WarmGoldHalo)
        }
    }
    val (bgStart, bgEnd, themeAccent) = themePalette
    val cardShape: Shape = remember(shapeTheme) {
        AppShapeThemeEngine.shapesFor(shapeTheme).large
    }

    val infiniteTransition = rememberInfiniteTransition(label = "welcome_ambient")
    val haloBreath by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_breath"
    )
    val orbitalSpin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbital_spin"
    )

    val slides = remember(themeAccent) {
        listOf(
            WelcomeFeatureSlide(
                badge = "01 / 03 • CURRICULUM",
                titleAr = "منهج شامل A1–C2 ومكتبة الكتب الذكية",
                subtitleAr = "دروس تفاعلية، كتب بنظام الصفحات، وتكرار متباعد SM-2 بدون إنترنت.",
                subtitleEn = "Paged bilingual reader & SM-2 spaced repetition",
                iconKind = LiveIconKind.BOOK_FLIP,
                accentTint = WarmGoldHalo
            ),
            WelcomeFeatureSlide(
                badge = "02 / 03 • AUDIO & VISION",
                titleAr = "قارئ صوتي ومترجم فوري بالكاميرا والملفات",
                subtitleAr = "نطق متصل للجمل كاملة بلكنة US/UK، وترجمة فورية للنصوص دون اتصال.",
                subtitleEn = "Full-sentence TTS narration & offline OCR translator",
                iconKind = LiveIconKind.AUDIO_EQUALIZER,
                accentTint = Color(0xFF38BDF8)
            ),
            WelcomeFeatureSlide(
                badge = "03 / 03 • AI & THEMES",
                titleAr = "استوديو الذكاء الاصطناعي والأيقونات الحية",
                subtitleAr = "اطلب أي تدريب أو قصة بصوتك، وخصص شكل التطبيق من 6 ثيمات فاخرة.",
                subtitleEn = "Smart AI action builder & 6 live shape themes",
                iconKind = LiveIconKind.AI_COMPASS_STAR,
                accentTint = themeAccent
            )
        )
    }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { slides.size })

    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(bgStart, NightEmeraldMid, bgEnd)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Atmospheric Canvas: Warm Gold 15% radial halo behind the logo + subtle secondary glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val haloCenter = Offset(w * 0.5f, h * 0.23f)
            val haloRadius = (w * 0.46f) * haloBreath

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        WarmGoldHalo.copy(alpha = 0.15f),
                        WarmGoldHalo.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = haloCenter,
                    radius = haloRadius
                ),
                radius = haloRadius,
                center = haloCenter
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        themeAccent.copy(alpha = 0.09f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.15f, h * 0.85f),
                    radius = w * 0.50f
                ),
                radius = w * 0.50f,
                center = Offset(w * 0.15f, h * 0.85f)
            )

            drawCircle(
                color = WarmGoldHalo.copy(alpha = 0.10f),
                radius = w * 0.24f,
                center = haloCenter,
                style = Stroke(width = 1.dp.toPx())
            )
            val rad = Math.toRadians(orbitalSpin.toDouble())
            val starDot = Offset(
                x = haloCenter.x + (w * 0.24f) * kotlin.math.cos(rad).toFloat(),
                y = haloCenter.y + (w * 0.24f) * kotlin.math.sin(rad).toFloat()
            )
            drawCircle(
                color = SoftGoldHighlight.copy(alpha = 0.55f),
                radius = 2.5.dp.toPx(),
                center = starDot
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Minimalist Top Bar: "AI & Offline Ready" (Left) + Language Switcher (Right)
            AnimatedVisibility(
                visible = showTopBar,
                enter = fadeIn(tween(380)) + slideInVertically(tween(380)) { -it / 2 }
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.06f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.testTag("welcome_ready_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF34D399))
                                )
                                Text(
                                    text = "AI & Offline Ready",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = PlusJakartaFamily,
                                        letterSpacing = 0.4.sp
                                    ),
                                    color = Color(0xFFE2E8F0)
                                )
                            }
                        }

                        val langInteraction = remember { MutableInteractionSource() }
                        val langPressed by langInteraction.collectIsPressedAsState()
                        val langScale by animateFloatAsState(
                            targetValue = if (langPressed) 0.94f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "lang_scale"
                        )
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleLanguage()
                            },
                            interactionSource = langInteraction,
                            shape = CircleShape,
                            color = WarmGoldHalo.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, WarmGoldHalo.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .graphicsLayer {
                                    scaleX = langScale
                                    scaleY = langScale
                                }
                                .testTag("welcome_language_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = stringResource(R.string.cd_language_switch),
                                    tint = SoftGoldHighlight,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "عربي | EN",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = ReadexProFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = SoftGoldHighlight
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Hero Header (Glassmorphic Icon Frame + Gradient Title + Capsule + Readex Pro Arabic Subtitle)
            AnimatedVisibility(
                visible = showHero,
                enter = fadeIn(tween(460, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(460, easing = FastOutSlowInEasing)) { it / 4 }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        shadowElevation = 14.dp,
                        border = BorderStroke(
                            width = 1.2.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.42f),
                                    WarmGoldHalo.copy(alpha = 0.48f),
                                    Color.White.copy(alpha = 0.12f)
                                )
                            )
                        ),
                        modifier = Modifier.size(100.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_fluentpath_icon),
                                contentDescription = stringResource(R.string.cd_app_logo),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(22.dp))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "FluentPath",
                        style = TextStyle(
                            fontFamily = PlusJakartaFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 36.sp,
                            letterSpacing = (-0.6).sp,
                            brush = Brush.linearGradient(
                                colors = listOf(Color.White, SoftGoldHighlight, WarmGoldHalo)
                            )
                        ),
                        textAlign = TextAlign.Center
                    )

                    Surface(
                        shape = CircleShape,
                        color = WarmGoldHalo.copy(alpha = 0.11f),
                        border = BorderStroke(1.dp, WarmGoldHalo.copy(alpha = 0.36f))
                    ) {
                        Text(
                            text = "A1 → C2 • SMART MASTERY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = PlusJakartaFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp
                            ),
                            color = SoftGoldHighlight,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = "رحلتك المتكاملة لإتقان اللغة الإنجليزية\nبالصوتيات التفاعلية والذكاء الاصطناعي",
                            style = TextStyle(
                                fontFamily = ReadexProFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.5.sp,
                                lineHeight = 26.sp,
                                color = Color(0xFFD6E1F0)
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Glassmorphic Feature Carousel (HorizontalPager + Animated Pill Dots)
            AnimatedVisibility(
                visible = showCarousel,
                enter = fadeIn(tween(480, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(480, easing = FastOutSlowInEasing)) { it / 4 }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        pageSpacing = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("welcome_feature_carousel")
                    ) { pageIndex ->
                        val slide = slides[pageIndex]
                        GlassFeatureSlideCard(
                            slide = slide,
                            shape = cardShape,
                            preferEnglishSubtitle = !typoConfig.isArabicUi
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.testTag("welcome_carousel_indicator")
                    ) {
                        repeat(slides.size) { index ->
                            val selected = pagerState.currentPage == index
                            val dotWidth by animateDpAsState(
                                targetValue = if (selected) 28.dp else 8.dp,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                label = "pill_width_$index"
                            )
                            val dotColor by animateColorAsState(
                                targetValue = if (selected) WarmGoldHalo else Color.White.copy(alpha = 0.26f),
                                animationSpec = tween(250),
                                label = "pill_color_$index"
                            )
                            Box(
                                modifier = Modifier
                                    .height(7.dp)
                                    .width(dotWidth)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        scope.launch { pagerState.animateScrollToPage(index) }
                                    }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 4. Refined CTAs + Error Banner + Privacy Footer
            AnimatedVisibility(
                visible = showActions,
                enter = fadeIn(tween(520, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(520, easing = FastOutSlowInEasing)) { it / 3 }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF7F1D1D).copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, Color(0xFFFCA5A5).copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_error_banner")
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = errorMessage,
                                    style = TextStyle(
                                        fontFamily = ReadexProFamily,
                                        fontSize = 12.5.sp,
                                        lineHeight = 19.sp,
                                        color = Color(0xFFFEE2E2)
                                    ),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    val googleInteraction = remember { MutableInteractionSource() }
                    val googlePressed by googleInteraction.collectIsPressedAsState()
                    val googleScale by animateFloatAsState(
                        targetValue = if (googlePressed) 0.965f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "google_btn_scale"
                    )

                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onGoogleSignInClick()
                        },
                        enabled = !isGoogleLoading && !isCheckingSession,
                        interactionSource = googleInteraction,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF0F172A),
                            disabledContainerColor = Color.White.copy(alpha = 0.72f),
                            disabledContentColor = Color(0xFF334155)
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 8.dp,
                            pressedElevation = 2.dp
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .graphicsLayer {
                                scaleX = googleScale
                                scaleY = googleScale
                            }
                            .testTag("google_sign_in_button")
                    ) {
                        if (isGoogleLoading || isCheckingSession) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color(0xFF0F172A),
                                strokeWidth = 2.4.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (isCheckingSession) "Checking session..." else "Signing in...",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = PlusJakartaFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        } else {
                            GoogleFourColorLogo(modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.sign_in_with_google),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = if (typoConfig.isArabicUi) ReadexProFamily else PlusJakartaFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            )
                        }
                    }

                    val guestInteraction = remember { MutableInteractionSource() }
                    val guestPressed by guestInteraction.collectIsPressedAsState()
                    val guestScale by animateFloatAsState(
                        targetValue = if (guestPressed) 0.965f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "guest_btn_scale"
                    )

                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onGuestContinue()
                        },
                        enabled = !isGoogleLoading,
                        interactionSource = guestInteraction,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White.copy(alpha = 0.07f),
                            contentColor = Color(0xFFF8FAFC)
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.28f),
                                    WarmGoldHalo.copy(alpha = 0.28f)
                                )
                            )
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .graphicsLayer {
                                scaleX = guestScale
                                scaleY = guestScale
                            }
                            .testTag("continue_as_guest_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonOutline,
                            contentDescription = null,
                            tint = SoftGoldHighlight,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.continue_as_guest),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = if (typoConfig.isArabicUi) ReadexProFamily else PlusJakartaFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp
                            )
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (typoConfig.isArabicUi) {
                                "تقدمك محفوظ ومشفر سحابياً — أو 100% أوفلاين كضيف"
                            } else {
                                "Encrypted cloud sync via Google — or 100% offline as Guest"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = if (typoConfig.isArabicUi) ReadexProFamily else PlusJakartaFamily,
                                fontSize = 11.5.sp
                            ),
                            color = Color(0xFF94A3B8),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassFeatureSlideCard(
    slide: WelcomeFeatureSlide,
    shape: Shape,
    preferEnglishSubtitle: Boolean
) {
    Surface(
        shape = shape,
        color = Color(0xFF152136).copy(alpha = 0.72f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.24f),
                    slide.accentTint.copy(alpha = 0.38f),
                    Color.White.copy(alpha = 0.08f)
                )
            )
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(142.dp)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = slide.accentTint.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, slide.accentTint.copy(alpha = 0.36f)),
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        LiveThemeIcon(
                            kind = slide.iconKind,
                            size = 28.dp,
                            tint = slide.accentTint,
                            active = true,
                            contentDescription = slide.titleAr
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = slide.badge,
                            style = TextStyle(
                                fontFamily = PlusJakartaFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 1.1.sp,
                                color = slide.accentTint
                            )
                        )
                    }
                    Text(
                        text = slide.titleAr,
                        style = TextStyle(
                            fontFamily = ReadexProFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            lineHeight = 21.sp,
                            color = Color.White
                        ),
                        maxLines = 2
                    )
                    Text(
                        text = if (preferEnglishSubtitle) slide.subtitleEn else slide.subtitleAr,
                        style = TextStyle(
                            fontFamily = ReadexProFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = Color(0xFFB8C7DC)
                        ),
                        maxLines = 2
                    )
                }
            }
        }
    }
}

/**
 * Pure Compose Canvas official 4-color Google "G" vector emblem (0MB asset cost).
 */
@Composable
private fun GoogleFourColorLogo(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier.semantics { contentDescription = "Google logo" }
    ) {
        val s = size.minDimension
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = s * 0.36f
        val strokeW = s * 0.19f
        val arcTopLeft = Offset(cx - radius, cy - radius)
        val arcSize = Size(radius * 2f, radius * 2f)

        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 205f,
            sweepAngle = 115f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 142f,
            sweepAngle = 66f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 38f,
            sweepAngle = 108f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -5f,
            sweepAngle = 47f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(cx - strokeW * 0.12f, cy),
            end = Offset(cx + radius + strokeW * 0.48f, cy),
            strokeWidth = strokeW,
            cap = StrokeCap.Butt
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "WelcomeScreen - Luxury")
@Composable
private fun WelcomeScreenPreview() {
    FluentPathTheme(settings = AppSettings()) {
        WelcomeScreen(
            onGuestContinue = {},
            onGoogleSignInClick = {}
        )
    }
}
