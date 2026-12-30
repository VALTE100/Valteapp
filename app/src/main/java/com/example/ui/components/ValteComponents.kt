package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.EtbFormatter
import com.example.ui.theme.ValteBackground
import com.example.ui.theme.ValteGradientEnd
import com.example.ui.theme.ValteGradientStart
import com.example.ui.theme.ValteLavenderBorder
import com.example.ui.theme.ValteLavenderSurface
import com.example.ui.theme.ValtePrimaryPurple
import com.example.ui.theme.ValtePrimaryText
import com.example.ui.theme.ValteSansFamily
import com.example.ui.theme.ValteSecondaryPurple
import com.example.ui.theme.ValteSecondaryText
import com.example.ui.theme.ValteSurface
import com.example.ui.theme.ValteWaveSoft
import com.example.ui.theme.ValteWordmarkFamily
import kotlin.math.abs

val ValteEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
fun rememberValteReducedMotion(): Boolean {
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

/**
 * Exact Long minor-unit counter that rolls smoothly between values with zero floating-point drift.
 * Honors the system reduced-motion setting.
 */
@Composable
fun rememberSmoothMinorValue(
    targetMinor: Long,
    durationMillis: Int = 260,
    reducedMotion: Boolean = rememberValteReducedMotion()
): Long {
    if (reducedMotion) return targetMinor
    var startMinor by remember { mutableLongStateOf(targetMinor) }
    var activeTarget by remember { mutableLongStateOf(targetMinor) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(targetMinor) {
        if (targetMinor != activeTarget) {
            val currentInterpolated = if (progress.value >= 1f) {
                activeTarget
            } else {
                startMinor + ((activeTarget - startMinor).toDouble() * progress.value).toLong()
            }
            startMinor = currentInterpolated
            activeTarget = targetMinor
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMillis, easing = ValteEaseOut)
            )
        }
    }

    return if (progress.value >= 1f) {
        targetMinor
    } else {
        startMinor + ((targetMinor - startMinor).toDouble() * progress.value).toLong()
    }
}

/**
 * Dual-scale tabular ETB amount display with optional smooth rolling animation.
 * Keeps large figures aligned and crisp without layout jitter.
 */
@Composable
fun SmoothEtbText(
    minorUnits: Long,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 20.sp,
    currencyColor: Color = ValteSecondaryText,
    amountColor: Color = ValtePrimaryText,
    centsColor: Color? = null,
    fontWeight: FontWeight = FontWeight.Bold,
    showCurrency: Boolean = true,
    signed: Boolean = false,
    animate: Boolean = true,
    durationMillis: Int = 260,
    textAlign: TextAlign = TextAlign.Start
) {
    val displayed = if (animate) {
        rememberSmoothMinorValue(minorUnits, durationMillis = durationMillis)
    } else {
        minorUnits
    }
    val absVal = abs(displayed)
    val signPrefix = when {
        displayed < 0L -> "-"
        signed && displayed > 0L -> "+"
        else -> ""
    }
    val fullNumber = EtbFormatter.format(absVal, includeCurrency = false)
    val dotIdx = fullNumber.lastIndexOf('.')
    val intPart = if (dotIdx >= 0) fullNumber.substring(0, dotIdx) else fullNumber
    val fracPart = if (dotIdx >= 0) fullNumber.substring(dotIdx) else ".00"

    val currencySp = (fontSize.value * 0.58f).coerceAtLeast(10.5f).sp
    val fracSp = if (centsColor != null) (fontSize.value * 0.72f).coerceAtLeast(11.5f).sp else fontSize

    Text(
        text = buildAnnotatedString {
            if (showCurrency) {
                withStyle(
                    SpanStyle(
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = currencySp,
                        color = currencyColor
                    )
                ) {
                    append("${signPrefix}ETB ")
                }
            } else if (signPrefix.isNotEmpty()) {
                withStyle(
                    SpanStyle(
                        fontFamily = ValteSansFamily,
                        fontWeight = fontWeight,
                        fontSize = fontSize,
                        color = amountColor,
                        fontFeatureSettings = "tnum"
                    )
                ) {
                    append(signPrefix)
                }
            }
            withStyle(
                SpanStyle(
                    fontFamily = ValteSansFamily,
                    fontWeight = fontWeight,
                    fontSize = fontSize,
                    color = amountColor,
                    fontFeatureSettings = "tnum"
                )
            ) {
                append(intPart)
            }
            withStyle(
                SpanStyle(
                    fontFamily = ValteSansFamily,
                    fontWeight = if (centsColor != null) FontWeight.Medium else fontWeight,
                    fontSize = fracSp,
                    color = centsColor ?: amountColor,
                    fontFeatureSettings = "tnum"
                )
            ) {
                append(fracPart)
            }
        },
        textAlign = textAlign,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

private fun DrawScope.drawDotMatrix(
    originX: Float,
    originY: Float,
    columns: Int,
    rows: Int,
    spacing: Float,
    radius: Float,
    color: Color
) {
    for (r in 0 until rows) {
        for (c in 0 until columns) {
            val fade = 1f - ((c.toFloat() / columns.coerceAtLeast(1)) * 0.45f) -
                ((r.toFloat() / rows.coerceAtLeast(1)) * 0.35f)
            drawCircle(
                color = color.copy(alpha = (color.alpha * fade).coerceAtLeast(0f)),
                radius = radius,
                center = Offset(originX + c * spacing, originY + r * spacing)
            )
        }
    }
}

/**
 * Crisp geometric VALTE "V" logo drawn natively with Canvas for razor-sharp rendering at any DPI.
 */
@Composable
fun ValteLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    lightMode: Boolean = true
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val leftRibbon = Path().apply {
            moveTo(w * 0.12f, h * 0.14f)
            lineTo(w * 0.34f, h * 0.14f)
            lineTo(w * 0.52f, h * 0.72f)
            lineTo(w * 0.44f, h * 0.88f)
            close()
        }
        val rightRibbon = Path().apply {
            moveTo(w * 0.88f, h * 0.14f)
            lineTo(w * 0.66f, h * 0.14f)
            lineTo(w * 0.44f, h * 0.88f)
            lineTo(w * 0.56f, h * 0.88f)
            close()
        }

        if (lightMode) {
            drawPath(leftRibbon, color = Color.White)
            drawPath(
                rightRibbon,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFE4D4FF), Color.White.copy(alpha = 0.90f))
                )
            )
        } else {
            drawPath(leftRibbon, color = ValtePrimaryPurple)
            drawPath(
                rightRibbon,
                brush = Brush.verticalGradient(
                    colors = listOf(ValteSecondaryPurple, ValteGradientEnd)
                )
            )
        }
    }
}

@Composable
fun ValteBrandLockup(
    modifier: Modifier = Modifier,
    iconSize: Dp = 28.dp,
    fontSizeSp: Float = 22f,
    lightMode: Boolean = true
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        ValteLogoMark(size = iconSize, lightMode = lightMode)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Valte",
            fontFamily = ValteWordmarkFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = fontSizeSp.sp,
            color = if (lightMode) Color.White else ValtePrimaryText
        )
    }
}

/**
 * Primary flat solid #6D28D9 button matching the cohesive modern VALTE design system.
 */
@Composable
fun ValteGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.98f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "valte_primary_btn_scale"
    )
    val shape = RoundedCornerShape(14.dp)
    val baseModifier = modifier
        .fillMaxWidth()
        .heightIn(min = 54.dp)
        .let { if (testTag != null) it.testTag(testTag) else it }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clip(shape)
        .background(
            color = if (enabled) ValtePrimaryPurple else ValtePrimaryPurple.copy(alpha = 0.36f)
        )
        .clickable(
            enabled = enabled,
            role = Role.Button,
            interactionSource = interactionSource,
            indication = ripple(color = Color.White),
            onClick = onClick
        )
        .padding(horizontal = 20.dp, vertical = 14.dp)

    Box(modifier = baseModifier, contentAlignment = Alignment.Center) {
        Text(
            text = text,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.5.sp,
            color = Color.White,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ValteOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.98f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "valte_outlined_btn_scale"
    )
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(color = ValtePrimaryPurple),
                onClick = onClick
            ),
        shape = shape,
        color = ValteSurface,
        border = BorderStroke(1.dp, if (enabled) ValteLavenderBorder else ValteLavenderBorder.copy(alpha = 0.6f))
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = if (enabled) ValtePrimaryPurple else ValtePrimaryText.copy(alpha = 0.4f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Clean, modern, compact solid #6D28D9 app bar shared across secondary screens.
 * Keeps status bar icons white and leaves maximum screen space for content.
 */
@Composable
fun ValteCurvedHeader(
    title: String,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    bottomColor: Color = ValteBackground,
    trailing: (@Composable () -> Unit)? = null
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(ValtePrimaryPurple)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = statusTop, start = 4.dp, end = 8.dp)
                .heightIn(min = 50.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("header_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(16.dp))
            }

            androidx.compose.foundation.layout.Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.5.sp,
                    lineHeight = 20.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        color = Color.White.copy(alpha = 0.84f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (trailing != null) {
                trailing()
            } else {
                Spacer(modifier = Modifier.width(8.dp))
            }
        }
    }
}

/**
 * Auth header with sweeping dual-layer curved purple-violet wave, geometric accents, and VALTE lockup.
 */
@Composable
fun ValteAuthWaveHeader(
    modifier: Modifier = Modifier,
    bottomColor: Color = Color.White
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(statusTop + 148.dp)
            .background(bottomColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val backWave = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.87f)
                cubicTo(
                    w * 0.70f, h * 1.07f,
                    w * 0.28f, h * 0.69f,
                    0f, h * 0.92f
                )
                close()
            }
            drawPath(backWave, color = ValteSecondaryPurple.copy(alpha = 0.14f))

            val wave = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.80f)
                cubicTo(
                    w * 0.72f, h * 1.01f,
                    w * 0.28f, h * 0.62f,
                    0f, h * 0.86f
                )
                close()
            }
            drawPath(
                path = wave,
                brush = Brush.linearGradient(
                    colors = listOf(ValteGradientStart, ValtePrimaryPurple, ValteGradientEnd),
                    start = Offset.Zero,
                    end = Offset(w, h)
                )
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = w * 0.34f,
                center = Offset(w * 0.90f, h * 0.18f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.10f),
                radius = w * 0.22f,
                center = Offset(w * 0.90f, h * 0.18f),
                style = Stroke(width = 1.5f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = w * 0.24f,
                center = Offset(w * 0.10f, h * 0.68f)
            )
            drawDotMatrix(
                originX = w * 0.08f,
                originY = h * 0.22f,
                columns = 5,
                rows = 3,
                spacing = 15.dp.toPx(),
                radius = 1.5.dp.toPx(),
                color = Color.White.copy(alpha = 0.22f)
            )
        }
        ValteBrandLockup(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = statusTop * 0.6f, bottom = 10.dp),
            iconSize = 36.dp,
            fontSizeSp = 28f,
            lightMode = true
        )
    }
}

/**
 * Subtle flat wave accent reserved for onboarding/auth screens.
 */
@Composable
fun ValteSoftBottomWave(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxWidth().height(92.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, h * 0.62f)
            cubicTo(w * 0.34f, h * 0.22f, w * 0.68f, h * 0.88f, w, h * 0.38f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(ValteWaveSoft.copy(alpha = 0.40f), ValteLavenderSurface.copy(alpha = 0.72f))
            )
        )
    }
}

/**
 * Layered geometric top-left accent wave for onboarding screens.
 */
@Composable
fun ValteOnboardingTopWave(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxWidth().height(180.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(w * 0.56f, 0f)
            cubicTo(
                w * 0.34f, h * 0.26f,
                w * 0.18f, h * 0.42f,
                0f, h * 0.88f
            )
            close()
        }
        drawPath(
            path = path,
            brush = Brush.linearGradient(
                colors = listOf(ValteGradientStart, ValtePrimaryPurple, ValteGradientEnd),
                start = Offset.Zero,
                end = Offset(w * 0.55f, h)
            )
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.10f),
            radius = w * 0.18f,
            center = Offset(w * 0.12f, h * 0.18f)
        )
        drawDotMatrix(
            originX = w * 0.72f,
            originY = h * 0.18f,
            columns = 4,
            rows = 4,
            spacing = 16.dp.toPx(),
            radius = 1.8.dp.toPx(),
            color = ValtePrimaryPurple.copy(alpha = 0.12f)
        )
    }
}

/**
 * Refined orbital rings, soft radial glows, and dot accents on Splash screen.
 */
@Composable
fun ValteSplashAtmosphere(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.48f

        drawCircle(
            color = ValteGradientEnd.copy(alpha = 0.24f),
            radius = w * 0.72f,
            center = Offset(w * 0.88f, h * 0.80f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.06f),
            radius = w * 0.56f,
            center = Offset(w * 0.14f, h * 0.16f)
        )

        val thinStroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(
            color = Color.White.copy(alpha = 0.08f),
            radius = w * 0.34f,
            center = Offset(cx, cy),
            style = thinStroke
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.055f),
            radius = w * 0.50f,
            center = Offset(cx, cy),
            style = thinStroke
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.035f),
            radius = w * 0.68f,
            center = Offset(cx, cy),
            style = thinStroke
        )

        drawArc(
            color = Color.White.copy(alpha = 0.08f),
            startAngle = 190f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = Offset(-w * 0.2f, h * 0.05f),
            size = Size(w * 1.4f, h * 0.36f),
            style = thinStroke
        )
        drawArc(
            color = Color.White.copy(alpha = 0.06f),
            startAngle = 12f,
            sweepAngle = 156f,
            useCenter = false,
            topLeft = Offset(-w * 0.28f, h * 0.62f),
            size = Size(w * 1.56f, h * 0.36f),
            style = thinStroke
        )

        drawDotMatrix(
            originX = w * 0.72f,
            originY = h * 0.10f,
            columns = 5,
            rows = 4,
            spacing = 16.dp.toPx(),
            radius = 1.6.dp.toPx(),
            color = Color.White.copy(alpha = 0.18f)
        )
        drawDotMatrix(
            originX = w * 0.08f,
            originY = h * 0.80f,
            columns = 5,
            rows = 4,
            spacing = 16.dp.toPx(),
            radius = 1.6.dp.toPx(),
            color = Color.White.copy(alpha = 0.16f)
        )
    }
}
