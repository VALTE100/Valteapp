package com.example.ui.screens

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ValteSansFamily
import kotlinx.coroutines.delay

internal object DevSupportTokens {
    val Purple700 = Color(0xFF5B21B6)
    val Purple600 = Color(0xFF6D28D9)
    val Purple500 = Color(0xFF6D28D9)
    val Purple400 = Color(0xFF8B5CF6)
    val Purple50 = Color(0xFFF3EEFD)

    val Canvas = Color(0xFFF7F7FA)
    val SurfaceCard = Color(0xFFFFFFFF)
    val Border = Color(0xFFE8E8EF)
    val TextPrimary = Color(0xFF161822)
    val TextSecondary = Color(0xFF5F6475)

    val EntranceEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
}

@Composable
internal fun rememberDevReducedMotion(): Boolean {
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
internal fun Modifier.devSectionEntrance(
    stepIndex: Int,
    reducedMotion: Boolean,
    staggerMs: Long = 55L
): Modifier {
    if (reducedMotion) return this
    val progress = remember { Animatable(0f) }
    val slideOffsetPx = with(LocalDensity.current) { 10.dp.toPx() }
    LaunchedEffect(Unit) {
        delay(stepIndex * staggerMs)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 320, easing = DevSupportTokens.EntranceEasing)
        )
    }
    return this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * slideOffsetPx
    }
}

/**
 * Compact drifting purple wave header with subtle geometric orbital rings & dot matrix.
 */
@Composable
internal fun DevSupportWaveHeader(
    title: String,
    reducedMotion: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val headerHeight = statusTop + 126.dp

    val waveDrift = if (reducedMotion) {
        0f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "dev_header_wave")
        val value by infiniteTransition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18_000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dev_wave_drift"
        )
        value
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(headerHeight)
            .background(DevSupportTokens.Canvas)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val dx = waveDrift * w * 0.03f

            val backWave = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.90f)
                cubicTo(
                    w * 0.68f + dx, h * 1.04f,
                    w * 0.30f - dx, h * 0.74f,
                    0f, h * 0.93f
                )
                close()
            }
            drawPath(backWave, color = DevSupportTokens.Purple500.copy(alpha = 0.12f))

            val mainWave = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.80f)
                cubicTo(
                    w * 0.70f - dx * 0.5f, h * 0.96f,
                    w * 0.28f + dx * 0.5f, h * 0.66f,
                    0f, h * 0.86f
                )
                close()
            }
            drawPath(
                path = mainWave,
                brush = Brush.linearGradient(
                    colors = listOf(
                        DevSupportTokens.Purple700,
                        DevSupportTokens.Purple600,
                        DevSupportTokens.Purple500,
                        DevSupportTokens.Purple400
                    ),
                    start = Offset.Zero,
                    end = Offset(w, h)
                )
            )
            // Soft geometric orbs & precision orbital rings
            drawCircle(
                color = Color.White.copy(alpha = 0.10f),
                radius = w * 0.30f,
                center = Offset(w * 0.90f, h * 0.18f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.14f),
                radius = w * 0.20f,
                center = Offset(w * 0.90f, h * 0.18f),
                style = Stroke(width = 1.4.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = w * 0.38f,
                center = Offset(w * 0.50f, h * 0.96f),
                style = Stroke(width = 1.2.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = w * 0.18f,
                center = Offset(w * 0.10f, h * 0.66f)
            )

            // Crisp modern dot matrix in top-right header
            val spacing = 14.dp.toPx()
            val startX = w * 0.68f
            val startY = statusTop.toPx() + 14.dp.toPx()
            for (r in 0 until 3) {
                for (c in 0 until 6) {
                    val fade = 1f - (c * 0.1f) - (r * 0.18f)
                    drawCircle(
                        color = Color.White.copy(alpha = (0.24f * fade).coerceAtLeast(0.04f)),
                        radius = 1.6.dp.toPx(),
                        center = Offset(startX + c * spacing, startY + r * spacing)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = statusTop + 6.dp, start = 4.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("developer_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
            Text(
                text = title,
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = Color.White,
                modifier = Modifier.semantics { heading() }
            )
        }
    }
}

@Composable
internal fun DevInfoCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = shape,
                ambientColor = DevSupportTokens.Purple700.copy(alpha = 0.08f),
                spotColor = DevSupportTokens.Purple700.copy(alpha = 0.13f)
            ),
        shape = shape,
        color = DevSupportTokens.SurfaceCard,
        border = BorderStroke(1.dp, DevSupportTokens.Border),
        content = content
    )
}

private fun iconForSkill(skill: String): ImageVector = when {
    skill.contains("Full-Stack", ignoreCase = true) -> Icons.Rounded.Code
    skill.contains("Engineering", ignoreCase = true) -> Icons.Rounded.Layers
    else -> Icons.Rounded.AutoAwesome
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SkillChipList(
    skills: List<String>,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        skills.forEach { skill ->
            Surface(
                modifier = Modifier.height(32.dp),
                shape = RoundedCornerShape(percent = 50),
                color = DevSupportTokens.Purple50,
                border = BorderStroke(1.dp, DevSupportTokens.Purple500.copy(alpha = 0.16f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = iconForSkill(skill),
                        contentDescription = null,
                        tint = DevSupportTokens.Purple600,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = skill,
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = DevSupportTokens.Purple700,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
