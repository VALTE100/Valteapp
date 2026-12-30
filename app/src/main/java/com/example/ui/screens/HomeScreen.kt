package com.example.ui.screens

import android.app.Activity
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.R
import com.example.domain.DateUtils
import com.example.ui.components.EditPreviousBalanceDialog
import com.example.ui.theme.ValteSansFamily
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

private object HomeTokens {
    val Background = Color(0xFFF7F7FA)
    val CardSurface = Color(0xFFFFFFFF)
    val CardBorder = Color(0xFFE6E6EE)
    val Primary = Color(0xFF6D28D9)
    val TextPrimary = Color(0xFF161822)
    val TextSecondary = Color(0xFF5F6475)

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
    modifier: Modifier = Modifier,
    onUpdatePreviousBalance: ((String) -> Unit)? = null
) {
    // Crisp dark status bar icons over the light #F7F7FA background, restored on leave.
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

    // One-time subtle count-up from 0 on first Home load only.
    val countProgress = remember {
        Animatable(if (shouldAnimateCountUp && !reducedMotion) 0f else 1f)
    }
    LaunchedEffect(previousEndingBalanceMinor, shouldAnimateCountUp, reducedMotion) {
        if (shouldAnimateCountUp && !reducedMotion) {
            countProgress.snapTo(0f)
            countProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = HomeTokens.EntranceEasing)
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

    val displayDate = remember(workingDateIso) { DateUtils.formatDisplayDate(workingDateIso) }
    var showEditBalanceDialog by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(HomeTokens.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val minContentHeight = maxHeight
        val availableWidthDp = maxWidth.value

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = minContentHeight),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .heightIn(min = minContentHeight)
                    .padding(horizontal = 24.dp)
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                // 1. Minimal header: greeting + "Branch · Date" on left, single Settings icon on right
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { heading() },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = greeting,
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 24.sp,
                            lineHeight = 32.sp,
                            color = HomeTokens.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$branchName · $displayDate",
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = HomeTokens.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Open settings",
                            tint = HomeTokens.TextSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // 2. Clean flat Opening Balance card grouped directly under the header
                OpeningBalanceCard(
                    balanceMinor = displayedMinor,
                    announcedBalanceMinor = previousEndingBalanceMinor,
                    availableWidthDp = availableWidthDp,
                    onEditClick = if (onUpdatePreviousBalance != null) {
                        { showEditBalanceDialog = true }
                    } else {
                        null
                    }
                )

                // Push primary CTA and quiet secondary link to the lower thumb-reach area
                Spacer(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 32.dp)
                )

                // 3. Single solid purple primary button (56dp high, 14dp corner radius)
                StartCalculationButton(
                    text = stringResource(R.string.action_start_calculation),
                    onClick = onStartCalculation
                )

                Spacer(modifier = Modifier.height(8.dp))

                // 4. Quiet secondary text link below the button
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TextButton(
                        onClick = onOpenHistory,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_history_button")
                    ) {
                        Text(
                            text = stringResource(R.string.home_view_history),
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = HomeTokens.Primary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showEditBalanceDialog && onUpdatePreviousBalance != null) {
        EditPreviousBalanceDialog(
            currentBalanceMinor = previousEndingBalanceMinor,
            onSave = onUpdatePreviousBalance,
            onDismiss = { showEditBalanceDialog = false }
        )
    }
}

@Composable
private fun OpeningBalanceCard(
    balanceMinor: Long,
    announcedBalanceMinor: Long,
    availableWidthDp: Float,
    modifier: Modifier = Modifier,
    onEditClick: (() -> Unit)? = null
) {
    val integerFormatter = remember {
        DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US))
    }
    val absDisplayed = abs(balanceMinor)
    val signPrefix = if (balanceMinor < 0L) "-" else ""
    val integerPart = integerFormatter.format(absDisplayed / 100L)
    val centsPart = String.format(Locale.US, ".%02d", absDisplayed % 100L)

    // Keep the balance crisp on a single line across narrow phones, large amounts, and larger system font scales.
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val digitCount = integerPart.length + 3 // e.g., "25,080" + ".00"
    val widthFactor = ((availableWidthDp - 96f) / 264f).coerceIn(0.80f, 1.0f)
    val lengthFactor = when {
        digitCount >= 14 -> 0.64f
        digitCount >= 12 -> 0.72f
        digitCount >= 10 -> 0.82f
        digitCount >= 8 -> 0.92f
        else -> 1.0f
    }
    val fontScaleCompensation = if (fontScale > 1.15f) (1.15f / fontScale).coerceIn(0.68f, 1f) else 1f
    val scale = (widthFactor * lengthFactor * fontScaleCompensation).coerceIn(0.56f, 1.0f)

    val announcedAmount = remember(announcedBalanceMinor, integerFormatter) {
        val absAnn = abs(announcedBalanceMinor)
        val whole = integerFormatter.format(absAnn / 100L)
        val cents = absAnn % 100L
        val prefix = if (announcedBalanceMinor < 0L) "minus " else ""
        if (cents == 0L) {
            "Opening balance, $prefix$whole Ethiopian Birr"
        } else {
            "Opening balance, $prefix$whole point ${String.format(Locale.US, "%02d", cents)} Ethiopian Birr"
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = announcedAmount
            },
        shape = RoundedCornerShape(14.dp),
        color = HomeTokens.CardSurface,
        border = BorderStroke(1.dp, HomeTokens.CardBorder),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.home_opening_balance_label),
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.5.sp,
                    lineHeight = 18.sp,
                    color = HomeTokens.TextSecondary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (onEditClick != null) {
                    TextButton(
                        onClick = onEditClick,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_edit_balance_button")
                    ) {
                        Text(
                            text = "Edit",
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = HomeTokens.Primary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (onEditClick != null) 2.dp else 8.dp))

            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = (20f * scale).sp,
                            color = HomeTokens.TextSecondary
                        )
                    ) {
                        append("ETB ")
                    }
                    withStyle(
                        SpanStyle(
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (44f * scale).sp,
                            letterSpacing = (-1.0f * scale).sp,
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
                            fontSize = (22f * scale).sp,
                            color = HomeTokens.TextSecondary,
                            fontFeatureSettings = "tnum"
                        )
                    ) {
                        append(centsPart)
                    }
                },
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.testTag("home_previous_balance_text")
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.home_carried_caption),
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = HomeTokens.TextSecondary
            )
        }
    }
}

@Composable
private fun StartCalculationButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "home_primary_cta_scale"
    )
    val buttonShape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(buttonShape)
            .background(HomeTokens.Primary)
            .then(
                if (focused) {
                    Modifier.background(Color.White.copy(alpha = 0.08f))
                } else {
                    Modifier
                }
            )
            .focusable(interactionSource = interactionSource)
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 16.dp)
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
                fontSize = 16.sp,
                color = Color.White,
                maxLines = 1,
                softWrap = false
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
