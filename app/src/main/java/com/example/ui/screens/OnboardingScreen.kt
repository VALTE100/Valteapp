package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.ValteGradientButton
import com.example.ui.components.ValteOnboardingTopWave
import com.example.ui.components.ValteSoftBottomWave
import com.example.ui.theme.ValteGradientEnd
import com.example.ui.theme.ValteLavenderMuted
import com.example.ui.theme.ValteLavenderSurface
import com.example.ui.theme.ValtePrimaryPurple
import com.example.ui.theme.ValtePrimaryText
import com.example.ui.theme.ValteSecondaryPurple
import com.example.ui.theme.ValteSecondaryText
import kotlinx.coroutines.launch

private val OnboardingCanvas = Color(0xFFF7F5FC)
private val OnboardingCardBorder = Color(0xFFE6E1F4)

private data class OnboardingPageData(
    val titleRes: Int,
    val descRes: Int,
    val icon: ImageVector,
    val iconContentDesc: String,
    val accent: Color
)

private val onboardingPages = listOf(
    OnboardingPageData(
        titleRes = R.string.onboarding_title_1,
        descRes = R.string.onboarding_desc_1,
        icon = Icons.Rounded.Calculate,
        iconContentDesc = "Calculator icon",
        accent = Color(0xFF6A35E0)
    ),
    OnboardingPageData(
        titleRes = R.string.onboarding_title_2,
        descRes = R.string.onboarding_desc_2,
        icon = Icons.Rounded.Payments,
        iconContentDesc = "Banknotes icon",
        accent = Color(0xFF7C3AED)
    ),
    OnboardingPageData(
        titleRes = R.string.onboarding_title_3,
        descRes = R.string.onboarding_desc_3,
        icon = Icons.Rounded.CheckCircle,
        iconContentDesc = "Verification check icon",
        accent = Color(0xFF18B89A)
    )
)

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(pageCount = { onboardingPages.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == onboardingPages.lastIndex

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OnboardingCanvas)
    ) {
        ValteOnboardingTopWave(modifier = Modifier.align(Alignment.TopStart))
        ValteSoftBottomWave(modifier = Modifier.align(Alignment.BottomCenter))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(0.55f))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(2.2f)
            ) { pageIndex ->
                val item = onboardingPages[pageIndex]
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Smart geometric orbital medallion surrounding the crisp M3 icon
                    Box(
                        modifier = Modifier.size(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            drawCircle(
                                color = item.accent.copy(alpha = 0.06f),
                                radius = size.minDimension * 0.46f,
                                center = Offset(cx, cy)
                            )
                            drawCircle(
                                color = item.accent.copy(alpha = 0.14f),
                                radius = size.minDimension * 0.45f,
                                center = Offset(cx, cy),
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                            drawCircle(
                                color = item.accent.copy(alpha = 0.10f),
                                radius = size.minDimension * 0.36f,
                                center = Offset(cx, cy),
                                style = Stroke(width = 1.dp.toPx())
                            )
                            // Floating precision dots on outer ring
                            drawCircle(
                                color = item.accent.copy(alpha = 0.70f),
                                radius = 5.dp.toPx(),
                                center = Offset(cx + size.minDimension * 0.32f, cy - size.minDimension * 0.32f)
                            )
                            drawCircle(
                                color = ValteGradientEnd.copy(alpha = 0.45f),
                                radius = 4.dp.toPx(),
                                center = Offset(cx - size.minDimension * 0.38f, cy + size.minDimension * 0.22f)
                            )
                            drawCircle(
                                color = item.accent.copy(alpha = 0.30f),
                                radius = 3.dp.toPx(),
                                center = Offset(cx + size.minDimension * 0.42f, cy + size.minDimension * 0.16f)
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .size(128.dp)
                                .shadow(
                                    elevation = 20.dp,
                                    shape = RoundedCornerShape(32.dp),
                                    ambientColor = item.accent.copy(alpha = 0.22f),
                                    spotColor = item.accent.copy(alpha = 0.24f)
                                ),
                            shape = RoundedCornerShape(32.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, OnboardingCardBorder)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = if (item.accent == Color(0xFF18B89A)) {
                                                listOf(Color(0xFF18B89A), Color(0xFF28C7A8))
                                            } else {
                                                listOf(
                                                    ValtePrimaryPurple,
                                                    ValteSecondaryPurple,
                                                    ValteGradientEnd
                                                )
                                            }
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.iconContentDesc,
                                    tint = Color.White,
                                    modifier = Modifier.size(54.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(34.dp))

                    Text(
                        text = stringResource(item.titleRes),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = ValtePrimaryText,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = stringResource(item.descRes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = ValteSecondaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            // Three-page dot indicator
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(onboardingPages.size) { idx ->
                    val selected = pagerState.currentPage == idx
                    val width by animateDpAsState(
                        targetValue = if (selected) 26.dp else 8.dp,
                        animationSpec = tween(220),
                        label = "indicator_width"
                    )
                    val color by animateColorAsState(
                        targetValue = if (selected) ValtePrimaryPurple else ValteLavenderMuted,
                        animationSpec = tween(220),
                        label = "indicator_color"
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            ValteGradientButton(
                text = stringResource(
                    if (isLastPage) R.string.action_get_started else R.string.action_next
                ),
                onClick = {
                    if (isLastPage) {
                        onComplete()
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
                testTag = if (isLastPage) "onboarding_get_started_button" else "onboarding_next_button"
            )

            Box(
                modifier = Modifier
                    .height(52.dp)
                    .padding(top = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!isLastPage) {
                    TextButton(
                        onClick = onComplete,
                        modifier = Modifier.testTag("onboarding_skip_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_skip),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            color = ValtePrimaryPurple
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
