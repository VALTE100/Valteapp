package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
                    colors = listOf(Color(0xFFDFCCFF), Color.White.copy(alpha = 0.88f))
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
    val shape = RoundedCornerShape(28.dp)
    val baseModifier = modifier
        .fillMaxWidth()
        .height(54.dp)
        .let { if (testTag != null) it.testTag(testTag) else it }
        .shadow(
            elevation = if (enabled) 10.dp else 0.dp,
            shape = shape,
            ambientColor = ValtePrimaryPurple.copy(alpha = 0.32f),
            spotColor = ValtePrimaryPurple.copy(alpha = 0.32f)
        )
        .clip(shape)
        .background(
            brush = if (enabled) ValteButtonGradient
            else Brush.horizontalGradient(listOf(ValteLavenderBorder, ValteLavenderBorder))
        )
        .clickable(
            enabled = enabled,
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(color = Color.White),
            onClick = onClick
        )

    Box(modifier = baseModifier, contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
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
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .clip(shape)
            .background(ValteLavenderSurface)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = ValtePrimaryPurple),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) ValtePrimaryPurple else ValtePrimaryText.copy(alpha = 0.4f)
        )
    }
}

/**
 * Curved deep purple gradient header matching VALTE screenshot 2.
 */
@Composable
fun ValteCurvedHeader(
    title: String,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(ValteHeaderGradient)
    ) {
        // Subtle diagonal glow layer
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.width * 0.45f,
                center = Offset(size.width * 0.92f, size.height * 0.15f)
            )
            val curvePath = Path().apply {
                moveTo(0f, size.height - 18f)
                quadraticTo(size.width * 0.5f, size.height + 10f, size.width, size.height - 18f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(curvePath, color = Color.White)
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
 * Auth header with sweeping curved purple-violet wave and centered VALTE lockup.
 */
@Composable
fun ValteAuthWaveHeader(modifier: Modifier = Modifier) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(statusTop + 148.dp)
            .background(Color.White)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val wave = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.80f)
                cubicTo(
                    w * 0.72f, h * 1.02f,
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
 * Soft decorative bottom wave used sparingly on minimalist screens (Home, Onboarding, Reconciliation).
 */
@Composable
fun ValteSoftBottomWave(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxWidth().height(110.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, h * 0.62f)
            cubicTo(w * 0.34f, h * 0.16f, w * 0.68f, h * 0.90f, w, h * 0.34f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(ValteWaveSoft.copy(alpha = 0.55f), ValteLavenderSurface)
            )
        )
    }
}

/**
 * Top-left accent wave for onboarding screens matching screenshot 2.
 */
@Composable
fun ValteOnboardingTopWave(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxWidth().height(190.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(w * 0.58f, 0f)
            cubicTo(
                w * 0.36f, h * 0.28f,
                w * 0.18f, h * 0.42f,
                0f, h * 0.92f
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
    }
}

/**
 * Subtle curved world-grid arcs on the Splash screen for refined banking depth.
 */
@Composable
fun ValteSplashAtmosphere(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawCircle(
            color = ValteGradientEnd.copy(alpha = 0.20f),
            radius = w * 0.72f,
            center = Offset(w * 0.85f, h * 0.78f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.05f),
            radius = w * 0.58f,
            center = Offset(w * 0.18f, h * 0.18f)
        )
        // Subtle meridian / latitude arcs suggesting global banking precision
        val stroke = Stroke(width = 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawArc(
            color = Color.White.copy(alpha = 0.07f),
            startAngle = 190f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = Offset(-w * 0.2f, h * 0.05f),
            size = androidx.compose.ui.geometry.Size(w * 1.4f, h * 0.36f),
            style = stroke
        )
        drawArc(
            color = Color.White.copy(alpha = 0.05f),
            startAngle = 185f,
            sweepAngle = 170f,
            useCenter = false,
            topLeft = Offset(-w * 0.3f, h * 0.14f),
            size = androidx.compose.ui.geometry.Size(w * 1.6f, h * 0.38f),
            style = stroke
        )
    }
}
