package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.BuildConfig
import com.example.domain.DeveloperProfile
import com.example.ui.components.ValteLogoMark
import com.example.ui.theme.ValteSansFamily

/**
 * Smart, modern, compact Developer profile for VALTE.
 * Technical Support, Contact Developer, and long mission cards intentionally omitted.
 */
@Composable
fun DeveloperSupportScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    // Keep white status bar icons over the purple wave header.
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevLight = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            if (prevLight != null) {
                controller.isAppearanceLightStatusBars = prevLight
            }
        }
    }

    val context = LocalContext.current
    val reducedMotion = rememberDevReducedMotion()

    // One-time subtle ring pulse on entry.
    val ringPulse = remember { Animatable(1f) }
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            ringPulse.animateTo(1.05f, tween(340, easing = DevSupportTokens.EntranceEasing))
            ringPulse.animateTo(1f, tween(380, easing = DevSupportTokens.EntranceEasing))
        }
    }

    val photoResId = remember(context) {
        context.resources.getIdentifier("ambisa_girma", "drawable", context.packageName)
    }

    val primaryProject = DeveloperProfile.PROJECTS.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DevSupportTokens.Canvas)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Compact purple wave header with dot-matrix & orbital ring graphics
        DevSupportWaveHeader(
            title = "Developer",
            reducedMotion = reducedMotion,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .offset(y = (-42).dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 2. Hero Profile Card with crisp geometric arc motif, halo portrait, bio & icon skill pills
            DevInfoCard(
                modifier = Modifier.devSectionEntrance(0, reducedMotion)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Subtle modern arc & dot graphic inside the hero card header area
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    ) {
                        val w = size.width
                        drawCircle(
                            color = DevSupportTokens.Purple500.copy(alpha = 0.05f),
                            radius = w * 0.34f,
                            center = Offset(w * 0.50f, 36.dp.toPx())
                        )
                        drawCircle(
                            color = DevSupportTokens.Purple500.copy(alpha = 0.08f),
                            radius = 68.dp.toPx(),
                            center = Offset(w * 0.50f, 70.dp.toPx()),
                            style = Stroke(width = 1.dp.toPx())
                        )
                        drawCircle(
                            color = DevSupportTokens.Purple400.copy(alpha = 0.07f),
                            radius = 88.dp.toPx(),
                            center = Offset(w * 0.50f, 70.dp.toPx()),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }

                    // Crisp gradient top accent line
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        DevSupportTokens.Purple700,
                                        DevSupportTokens.Purple500,
                                        DevSupportTokens.Purple400
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Portrait with glowing dual ring + crisp creator badge dot
                        Box(
                            modifier = Modifier.size(108.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(104.dp)
                                    .graphicsLayer {
                                        scaleX = ringPulse.value
                                        scaleY = ringPulse.value
                                    }
                                    .shadow(
                                        elevation = 14.dp,
                                        shape = CircleShape,
                                        ambientColor = DevSupportTokens.Purple500.copy(alpha = 0.28f),
                                        spotColor = DevSupportTokens.Purple500.copy(alpha = 0.36f)
                                    )
                                    .clip(CircleShape)
                                    .background(
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                DevSupportTokens.Purple700,
                                                DevSupportTokens.Purple500,
                                                DevSupportTokens.Purple400
                                            )
                                        )
                                    )
                                    .padding(3.dp)
                                    .clip(CircleShape)
                                    .border(2.5.dp, Color.White, CircleShape)
                                    .background(DevSupportTokens.Purple50),
                                contentAlignment = Alignment.Center
                            ) {
                                if (photoResId != 0) {
                                    Image(
                                        painter = painterResource(id = photoResId),
                                        contentDescription = DeveloperProfile.PHOTO_ALT,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Text(
                                        text = DeveloperProfile.INITIALS,
                                        fontFamily = ValteSansFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 32.sp,
                                        color = DevSupportTokens.Purple600
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                DevSupportTokens.Purple700,
                                                DevSupportTokens.Purple400
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = "Verified creator",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = DeveloperProfile.NAME,
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 23.sp,
                            color = DevSupportTokens.TextPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.semantics { heading() }
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = DeveloperProfile.TITLE,
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = DevSupportTokens.Purple600,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            shape = RoundedCornerShape(percent = 50),
                            color = DevSupportTokens.Purple50,
                            border = BorderStroke(1.dp, DevSupportTokens.Purple500.copy(alpha = 0.14f))
                        ) {
                            Text(
                                text = DeveloperProfile.LABEL,
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 0.5.sp,
                                color = DevSupportTokens.Purple700,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "Ethiopian Full-Stack Developer crafting modern, reliable and user-friendly digital solutions.",
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = DevSupportTokens.TextSecondary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        SkillChipList(skills = DeveloperProfile.SKILLS)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Modern Vision 2030 banner with layered orbital rings & dot matrix graphics
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .devSectionEntrance(1, reducedMotion)
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = DevSupportTokens.Purple700.copy(alpha = 0.22f),
                        spotColor = DevSupportTokens.Purple500.copy(alpha = 0.30f)
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                DevSupportTokens.Purple700,
                                DevSupportTokens.Purple600,
                                DevSupportTokens.Purple400
                            ),
                            start = Offset.Zero,
                            end = Offset(920f, 500f)
                        )
                    )
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    val wave = Path().apply {
                        moveTo(0f, h * 0.72f)
                        cubicTo(w * 0.36f, h * 0.44f, w * 0.68f, h * 0.96f, w, h * 0.46f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(wave, color = Color.White.copy(alpha = 0.10f))
                    drawCircle(
                        color = Color.White.copy(alpha = 0.09f),
                        radius = w * 0.28f,
                        center = Offset(w * 0.94f, h * 0.14f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.16f),
                        radius = w * 0.19f,
                        center = Offset(w * 0.94f, h * 0.14f),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                    val spacing = 14.dp.toPx()
                    for (r in 0 until 3) {
                        for (c in 0 until 5) {
                            drawCircle(
                                color = Color.White.copy(alpha = (0.20f - c * 0.03f).coerceAtLeast(0.05f)),
                                radius = 1.4.dp.toPx(),
                                center = Offset(w * 0.74f + c * spacing, 18.dp.toPx() + r * spacing)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(percent = 50),
                        color = Color.White.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "MY VISION · 2030",
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 0.8.sp,
                                color = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "DREAM BIG. BUILD SMART.\nINSPIRE OTHERS.",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        lineHeight = 25.sp,
                        color = Color.White,
                        modifier = Modifier.semantics { heading() }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Building innovative software that drives Ethiopia's digital transformation and inspires the next generation.",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 13.5.sp,
                        lineHeight = 19.5.sp,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }

            if (primaryProject != null) {
                Spacer(modifier = Modifier.height(16.dp))

                // 4. Compact elevated VALTE App card with gradient badge mark
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .devSectionEntrance(2, reducedMotion)
                        .shadow(
                            elevation = 10.dp,
                            shape = RoundedCornerShape(20.dp),
                            ambientColor = DevSupportTokens.Purple700.copy(alpha = 0.06f),
                            spotColor = DevSupportTokens.Purple700.copy(alpha = 0.10f)
                        ),
                    shape = RoundedCornerShape(20.dp),
                    color = DevSupportTokens.SurfaceCard,
                    border = BorderStroke(1.dp, DevSupportTokens.Border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .shadow(
                                    elevation = 6.dp,
                                    shape = RoundedCornerShape(14.dp),
                                    ambientColor = DevSupportTokens.Purple700.copy(alpha = 0.25f),
                                    spotColor = DevSupportTokens.Purple700.copy(alpha = 0.25f)
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            DevSupportTokens.Purple700,
                                            DevSupportTokens.Purple500,
                                            DevSupportTokens.Purple400
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            ValteLogoMark(size = 26.dp, lightMode = true)
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = primaryProject.name,
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                color = DevSupportTokens.TextPrimary
                            )
                            Text(
                                text = primaryProject.description,
                                fontFamily = ValteSansFamily,
                                fontSize = 13.sp,
                                color = DevSupportTokens.TextSecondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(percent = 50),
                            color = DevSupportTokens.Purple50,
                            border = BorderStroke(1.dp, DevSupportTokens.Purple500.copy(alpha = 0.14f))
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = DevSupportTokens.Purple700,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 5. Minimal footer
            Text(
                text = "VALTE · Built by ${DeveloperProfile.NAME}",
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = DevSupportTokens.TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
