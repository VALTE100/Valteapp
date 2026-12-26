package com.example.ui.components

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ValteButtonGradient
import com.example.ui.theme.ValteGradientEnd
import com.example.ui.theme.ValteGradientStart
import com.example.ui.theme.ValteHeaderGradient
import com.example.ui.theme.ValteLavenderBorder
import com.example.ui.theme.ValteLavenderSurface
import com.example.ui.theme.ValtePrimaryPurple
import com.example.ui.theme.ValtePrimaryText
import com.example.ui.theme.ValteSecondaryPurple
import com.example.ui.theme.ValteWaveSoft
import com.example.ui.theme.ValteWordmarkFamily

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
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "valte_gradient_btn_scale"
    )
    val shape = RoundedCornerShape(28.dp)
    val baseModifier = modifier
        .fillMaxWidth()
        .height(54.dp)
        .let { if (testTag != null) it.testTag(testTag) else it }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .shadow(
            elevation = if (enabled) 12.dp else 0.dp,
            shape = shape,
            ambientColor = ValtePrimaryPurple.copy(alpha = 0.28f),
            spotColor = ValtePrimaryPurple.copy(alpha = 0.32f)
        )
        .clip(shape)
        .background(
            brush = if (enabled) ValteButtonGradient
            else Brush.horizontalGradient(listOf(ValteLavenderBorder, ValteLavenderBorder))
        )
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = ripple(color = Color.White),
            onClick = onClick
        )

    Box(modifier = baseModifier, contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) Color.White else ValtePrimaryText.copy(alpha = 0.42f)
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
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "valte_outlined_btn_scale"
    )
    val shape = RoundedCornerShape(28.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = ValtePrimaryPurple),
                onClick = onClick
            ),
        shape = shape,
        color = ValteLavenderSurface,
        border = BorderStroke(1.dp, ValtePrimaryPurple.copy(alpha = if (enabled) 0.16f else 0.08f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) ValtePrimaryPurple else ValtePrimaryText.copy(alpha = 0.4f)
            )
        }
    }
}

/**
 * Curved deep purple gradient header with subtle layered geometric arcs and dot-matrix polish.
 */
@Composable
fun ValteCurvedHeader(
    title: String,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    bottomColor: Color = Color.White,
    trailing: (@Composable () -> Unit)? = null
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(ValteHeaderGradient)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height

            // Soft glowing geometric orb & precision orbital ring
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = w * 0.42f,
                center = Offset(w * 0.90f, h * 0.12f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.09f),
                radius = w * 0.28f,
                center = Offset(w * 0.90f, h * 0.12f),
                style = Stroke(width = 1.5f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = w * 0.20f,
                center = Offset(w * 0.12f, h * 0.85f)
            )
            // Subtle dot grid accent
            drawDotMatrix(
                originX = w * 0.72f,
                originY = h * 0.22f,
                columns = 6,
                rows = 3,
                spacing = 16.dp.toPx(),
                radius = 1.6.dp.toPx(),
                color = Color.White.copy(alpha = 0.20f)
            )

            // Secondary translucent ribbon behind curve
            val backCurve = Path().apply {
                moveTo(0f, h - 24f)
                quadraticTo(w * 0.5f, h + 4f, w, h - 24f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(backCurve, color = bottomColor.copy(alpha = 0.22f))

            val curvePath = Path().apply {
                moveTo(0f, h - 18f)
                quadraticTo(w * 0.5f, h + 12f, w, h - 18f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(curvePath, color = bottomColor)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = statusTop + 6.dp, bottom = 22.dp, start = 4.dp, end = 8.dp),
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

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )

            if (trailing != null) {
                trailing()
            } else {
                Spacer(modifier = Modifier.width(12.dp))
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
            // Subtle geometric rings & dot matrix inside auth header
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
 * Dual-layer soft decorative bottom wave for light minimalist screens.
 */
@Composable
fun ValteSoftBottomWave(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxWidth().height(112.dp)) {
        val w = size.width
        val h = size.height
        val backPath = Path().apply {
            moveTo(0f, h * 0.48f)
            cubicTo(w * 0.30f, h * 0.88f, w * 0.66f, h * 0.08f, w, h * 0.44f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = backPath,
            brush = Brush.verticalGradient(
                colors = listOf(ValteWaveSoft.copy(alpha = 0.28f), ValteLavenderSurface.copy(alpha = 0.45f))
            )
        )
        val path = Path().apply {
            moveTo(0f, h * 0.64f)
            cubicTo(w * 0.34f, h * 0.18f, w * 0.68f, h * 0.90f, w, h * 0.36f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(ValteWaveSoft.copy(alpha = 0.48f), ValteLavenderSurface.copy(alpha = 0.82f))
            )
        )
    }
}

/**
 * Layered geometric top-left accent wave for onboarding screens.
 */
@Composable
fun ValteOnboardingTopWave(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxWidth().height(200.dp)) {
        val w = size.width
        val h = size.height
        val backWave = Path().apply {
            moveTo(0f, 0f)
            lineTo(w * 0.66f, 0f)
            cubicTo(
                w * 0.42f, h * 0.34f,
                w * 0.22f, h * 0.50f,
                0f, h * 1.0f
            )
            close()
        }
        drawPath(
            path = backWave,
            color = ValteSecondaryPurple.copy(alpha = 0.12f)
        )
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
                colors = listOf(ValtePrimaryPurple, ValteSecondaryPurple, ValteGradientEnd),
                start = Offset.Zero,
                end = Offset(w * 0.55f, h)
            )
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.12f),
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
            color = ValtePrimaryPurple.copy(alpha = 0.14f)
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

        // Ambient soft glowing spheres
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

        // Concentric precision banking rings centered behind the VALTE mark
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

        // Subtle sweeping latitude arcs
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

        // Corner dot matrix texture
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
