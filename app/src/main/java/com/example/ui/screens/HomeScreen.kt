package com.example.ui.screens

import android.app.Activity
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.R
import com.example.domain.DateUtils
import com.example.ui.theme.ValteSansFamily
import kotlinx.coroutines.delay
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

private object HomeTokens {
    val Purple700 = Color(0xFF4F25C8)
    val Purple600 = Color(0xFF6A35E0)
    val Purple500 = Color(0xFF7C3AED)
    val Purple400 = Color(0xFFA855F7)
    val Purple50 = Color(0xFFF4F0FF)

    val Canvas = Color(0xFFF7F5FC)
    val Background = Color(0xFFFFFFFF)
    val Border = Color(0xFFE6E1F4)
    val TextPrimary = Color(0xFF1F2430)
    val TextSecondary = Color(0xFF5B6475)

    val EntranceEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
}

@Composable
private fun rememberHomeReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }
}

@Composable
private fun Modifier.homeEntrance(
    stepIndex: Int,
    reducedMotion: Boolean
): Modifier {
    if (reducedMotion) return this
    val progress = remember { Animatable(0f) }
    val slideOffsetPx = with(LocalDensity.current) { 12.dp.toPx() }
    LaunchedEffect(Unit) {
        delay(stepIndex * 60L)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 350, easing = HomeTokens.EntranceEasing)
        )
    }
    return this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * slideOffsetPx
    }
}

@Composable
fun HomeScreen(
    greeting: String,
    branchName: String,
    workingDateIso: String,
    previousEndingBalanceMinor: Long,
    shouldAnimateCountUp: Boolean,
    onCountUpCompleted: () -> Unit,
    onStartCalculation: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Dark status bar icons on white Home background, restored on leave.
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevLight = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = true
        onDispose {
            if (prevLight != null) {
                controller.isAppearanceLightStatusBars = prevLight
            }
        }
    }

    val reducedMotion = rememberHomeReducedMotion()

    // One-time 600ms count-up animation from 0 on first Home load only.
    val countProgress = remember {
        Animatable(if (shouldAnimateCountUp && !reducedMotion) 0f else 1f)
    }
    LaunchedEffect(previousEndingBalanceMinor, shouldAnimateCountUp, reducedMotion) {
        if (shouldAnimateCountUp && !reducedMotion) {
            countProgress.snapTo(0f)
            countProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 600, easing = HomeTokens.EntranceEasing)
            )
            onCountUpCompleted()
        } else {
            countProgress.snapTo(1f)
            if (shouldAnimateCountUp) onCountUpCompleted()
        }
    }
    val displayedMinor = if (countProgress.value >= 1f) {
        previousEndingBalanceMinor
    } else {
        (previousEndingBalanceMinor * countProgress.value.toDouble()).toLong()
    }

    // Very subtle 24s drifting top-left wave (5-8% opacity).
    val waveDrift = if (reducedMotion) {
        0f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "home_bg_wave")
        val value by infiniteTransition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 24_000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "home_wave_drift"
        )
        value
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(HomeTokens.Canvas)
    ) {
        val screenHeight = maxHeight
        val screenWidth = maxWidth
        val topWaveHeight = (screenHeight * 0.20f).coerceIn(132.dp, 190.dp)

        // Subtle geometric drifting top-left purple wave + orbital dot texture
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(topWaveHeight)
                .align(Alignment.TopStart)
        ) {
            val w = size.width
            val h = size.height
            val dx = waveDrift * w * 0.04f
            val path = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.80f + dx, 0f)
                cubicTo(
                    w * 0.58f + dx, h * 0.54f,
                    w * 0.24f - dx * 0.6f, h * 0.68f,
                    0f, h * 0.98f
                )
                close()
            }
            drawPath(
                path = path,
                brush = Brush.linearGradient(
                    colors = listOf(
                        HomeTokens.Purple700.copy(alpha = 0.09f),
                        HomeTokens.Purple500.copy(alpha = 0.06f),
                        HomeTokens.Purple400.copy(alpha = 0.04f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w * 0.78f, h)
                )
            )
            drawCircle(
                color = HomeTokens.Purple500.copy(alpha = 0.08f),
                radius = w * 0.26f,
                center = Offset(w * 0.92f, h * 0.28f),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 500.dp)
                .align(Alignment.Center)
        ) {
            // 1. Top header landmark
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 16.dp)
                    .homeEntrance(stepIndex = 0, reducedMotion = reducedMotion)
                    .semantics { heading() },
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = greeting,
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        lineHeight = 30.sp,
                        color = HomeTokens.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = branchName,
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        color = HomeTokens.TextSecondary
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Surface(
                    modifier = Modifier.height(32.dp),
                    shape = RoundedCornerShape(percent = 50),
                    color = HomeTokens.Purple50
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = DateUtils.formatDisplayDate(workingDateIso),
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = HomeTokens.Purple600,
                            maxLines = 1
                        )
                    }
                }
            }

            // Main optical centering (card sits around ~38-42% from top)
            Spacer(modifier = Modifier.weight(0.75f))

            // 2. Main hero balance card + CTA
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HeroBalanceCard(
                    balanceMinor = displayedMinor,
                    announcedBalanceMinor = previousEndingBalanceMinor,
                    availableWidthDp = screenWidth.value,
                    modifier = Modifier.homeEntrance(stepIndex = 1, reducedMotion = reducedMotion)
                )

                Spacer(modifier = Modifier.height(20.dp))

                HomeStartCalculationButton(
                    text = stringResource(R.string.action_start_calculation),
                    onClick = onStartCalculation,
                    modifier = Modifier.homeEntrance(stepIndex = 2, reducedMotion = reducedMotion)
                )
            }

            Spacer(modifier = Modifier.weight(1.15f))

            // 3. Crisp floating white bottom action dock
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .homeEntrance(stepIndex = 3, reducedMotion = reducedMotion)
                    .shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(22.dp),
                        ambientColor = HomeTokens.Purple700.copy(alpha = 0.06f),
                        spotColor = HomeTokens.Purple700.copy(alpha = 0.10f)
                    ),
                shape = RoundedCornerShape(22.dp),
                color = HomeTokens.Background,
                border = BorderStroke(1.dp, HomeTokens.Border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HomeBottomAction(
                        label = stringResource(R.string.action_history),
                        icon = Icons.Outlined.Schedule,
                        contentDescription = "Open daily history",
                        tint = HomeTokens.Purple600,
                        onClick = onOpenHistory,
                        testTag = "home_history_button"
                    )
                    HomeBottomAction(
                        label = "Settings",
                        icon = Icons.Outlined.Settings,
                        contentDescription = "Open settings",
                        tint = HomeTokens.TextSecondary,
                        onClick = onOpenSettings,
                        testTag = "home_settings_button"
                    )
                    HomeBottomAction(
                        label = "Logout",
                        icon = Icons.AutoMirrored.Outlined.Logout,
                        contentDescription = "Log out of your account",
                        tint = HomeTokens.TextSecondary,
                        onClick = onSignOut,
                        testTag = "home_sign_out_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroBalanceCard(
    balanceMinor: Long,
    announcedBalanceMinor: Long,
    availableWidthDp: Float,
    modifier: Modifier = Modifier
) {
    val integerFormatter = remember {
        DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US))
    }
    val absDisplayed = abs(balanceMinor)
    val signPrefix = if (balanceMinor < 0L) "-" else ""
    val integerPart = integerFormatter.format(absDisplayed / 100L)
    val centsPart = String.format(Locale.US, ".%02d", absDisplayed % 100L)

    // Scale typography down smoothly if narrow (360dp) or huge numbers so amount stays on ONE line.
    val digitCount = integerPart.length + 3 // e.g., "1,250,000" + ".00"
    val widthFactor = ((availableWidthDp - 96f) / 280f).coerceIn(0.84f, 1.0f)
    val densityFactor = when {
        digitCount >= 14 -> 0.72f
        digitCount >= 12 -> 0.80f
        digitCount >= 10 -> 0.90f
        else -> 1.0f
    }
    val scale = (widthFactor * densityFactor).coerceIn(0.68f, 1.0f)

    val announcedAmount = remember(announcedBalanceMinor, integerFormatter) {
        val absAnn = abs(announcedBalanceMinor)
        val whole = integerFormatter.format(absAnn / 100L)
        val cents = absAnn % 100L
        val prefix = if (announcedBalanceMinor < 0L) "minus " else ""
        if (cents == 0L) {
            "Previous ending balance, $prefix$whole Ethiopian Birr"
        } else {
            "Previous ending balance, $prefix$whole point ${String.format(Locale.US, "%02d", cents)} Ethiopian Birr"
        }
    }

    val cardShape = RoundedCornerShape(24.dp)

    // Layered shadow wrapper (subtle ambient + soft purple spot)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = cardShape,
                ambientColor = HomeTokens.Purple700.copy(alpha = 0.06f),
                spotColor = HomeTokens.Purple700.copy(alpha = 0.12f)
            )
            .semantics(mergeDescendants = true) {
                contentDescription = announcedAmount
            },
        shape = cardShape,
        color = HomeTokens.Background,
        border = BorderStroke(1.dp, HomeTokens.Border)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
        ) {
            // Faint purple wave + precision orbital rings inside treasury balance card
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val cardWave = Path().apply {
                    moveTo(0f, h * 0.68f)
                    cubicTo(
                        w * 0.32f, h * 0.48f,
                        w * 0.68f, h * 0.92f,
                        w, h * 0.56f
                    )
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = cardWave,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            HomeTokens.Purple700.copy(alpha = 0.06f),
                            HomeTokens.Purple500.copy(alpha = 0.05f),
                            HomeTokens.Purple400.copy(alpha = 0.04f)
                        ),
                        start = Offset(0f, h * 0.5f),
                        end = Offset(w, h)
                    )
                )
                drawCircle(
                    color = HomeTokens.Purple500.copy(alpha = 0.07f),
                    radius = w * 0.28f,
                    center = Offset(w * 0.92f, h * 0.14f),
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = HomeTokens.Purple400.copy(alpha = 0.06f),
                    radius = w * 0.18f,
                    center = Offset(w * 0.92f, h * 0.14f),
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // Crisp full-width top gradient accent strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                HomeTokens.Purple700,
                                HomeTokens.Purple500,
                                HomeTokens.Purple400
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(percent = 50),
                    color = HomeTokens.Purple50
                ) {
                    Text(
                        text = "OPENING BALANCE",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                        color = HomeTokens.Purple700,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.label_previous_ending_balance),
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = HomeTokens.TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Single-line tabular hero figure with smaller ETB & decimals
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = (20f * scale).sp,
                                color = HomeTokens.TextSecondary
                            )
                        ) {
                            append("ETB ")
                        }
                        withStyle(
                            SpanStyle(
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = (40f * scale).sp,
                                letterSpacing = (-0.8f * scale).sp,
                                color = HomeTokens.TextPrimary,
                                fontFeatureSettings = "tnum"
                            )
                        ) {
                            append("$signPrefix$integerPart")
                        }
                        withStyle(
                            SpanStyle(
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = (24f * scale).sp,
                                color = HomeTokens.TextSecondary,
                                fontFeatureSettings = "tnum"
                            )
                        ) {
                            append(centsPart)
                        }
                    },
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("home_previous_balance_text")
                )
            }
        }
    }
}

@Composable
private fun HomeStartCalculationButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "home_cta_scale"
    )
    val pillShape = RoundedCornerShape(percent = 50)
    val focusRingColor = if (focused) HomeTokens.Purple500.copy(alpha = 0.28f) else Color.Transparent

    Box(
        modifier = modifier
            .fillMaxWidth()
            .border(width = 3.dp, color = focusRingColor, shape = pillShape)
            .padding(3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(
                    elevation = 14.dp,
                    shape = pillShape,
                    ambientColor = HomeTokens.Purple500.copy(alpha = 0.28f),
                    spotColor = HomeTokens.Purple500.copy(alpha = 0.30f)
                )
                .clip(pillShape)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            HomeTokens.Purple700,
                            HomeTokens.Purple500,
                            HomeTokens.Purple400
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(900f, 260f)
                    )
                )
                .focusable(interactionSource = interactionSource)
                .clickable(
                    role = Role.Button,
                    interactionSource = interactionSource,
                    indication = ripple(color = Color.White),
                    onClick = onClick
                )
                .testTag("home_start_calculation_button"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = text,
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    color = Color.White
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeBottomAction(
    label: String,
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val bgColor by animateColorAsState(
        targetValue = if (pressed || focused) HomeTokens.Purple50 else Color.Transparent,
        animationSpec = tween(120),
        label = "home_bottom_action_bg"
    )
    val pillShape = RoundedCornerShape(percent = 50)

    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(pillShape)
            .background(bgColor)
            .focusable(interactionSource = interactionSource)
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(color = HomeTokens.Purple500),
                onClick = onClick
            )
            .padding(horizontal = 14.dp)
            .semantics { this.contentDescription = contentDescription }
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            color = tint
        )
    }
}
