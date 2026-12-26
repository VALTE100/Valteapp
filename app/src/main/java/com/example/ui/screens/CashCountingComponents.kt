package com.example.ui.screens

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CashDenomination
import com.example.domain.EtbFormatter
import com.example.ui.theme.ValteSansFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal object CountingTokens {
    val Purple700 = Color(0xFF4F25C8)
    val Purple600 = Color(0xFF6A35E0)
    val Purple500 = Color(0xFF7C3AED)
    val Purple400 = Color(0xFFA855F7)
    val Purple50 = Color(0xFFF4F0FF)

    val Background = Color(0xFFF7F5FC)
    val SurfaceSoft = Color(0xFFFAF8FF)
    val Border = Color(0xFFE6E1F4)
    val InputBorder = Color(0xFFE4DFF2)

    val TextPrimary = Color(0xFF1F2430)
    val TextSecondary = Color(0xFF5B6475)
    val Placeholder = Color(0xFF9AA3B5)

    val Green = Color(0xFF18B89A)
    val GreenLight = Color(0xFFE8F8F3)
    val Red = Color(0xFFE65B62)
    val RedLight = Color(0xFFFFF0F0)

    val StateEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
    val EntranceEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
}

@Composable
internal fun rememberCountingReducedMotion(): Boolean {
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
internal fun rememberAnimatedMinorValue(
    targetMinor: Long,
    reducedMotion: Boolean,
    durationMillis: Int = 300
): Long {
    if (reducedMotion) return targetMinor
    var fromMinor by remember { mutableStateOf(targetMinor) }
    var activeTarget by remember { mutableStateOf(targetMinor) }
    val progress = remember { Animatable(1f) }
    LaunchedEffect(targetMinor) {
        if (targetMinor != activeTarget) {
            fromMinor = (fromMinor + ((activeTarget - fromMinor) * progress.value.toDouble())).toLong()
            activeTarget = targetMinor
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMillis, easing = CountingTokens.StateEasing)
            )
        }
    }
    return if (progress.value >= 1f) {
        targetMinor
    } else {
        (fromMinor + ((targetMinor - fromMinor) * progress.value.toDouble())).toLong()
    }
}

@Composable
internal fun Modifier.countingRowEntrance(
    index: Int,
    stepKey: Int,
    reducedMotion: Boolean
): Modifier {
    if (reducedMotion) return this
    val progress = remember(stepKey) { Animatable(0f) }
    val offsetPx = with(LocalDensity.current) { 10.dp.toPx() }
    LaunchedEffect(stepKey) {
        delay((index * 30L).coerceAtMost(240L))
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 260, easing = CountingTokens.EntranceEasing)
        )
    }
    return this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * offsetPx
    }
}

/**
 * Compact purple gradient app bar (64dp content + status bar) with rounded modal top corners,
 * two translucent wave layers (8-12% opacity), smooth 3-segment progress bar, back arrow, and overflow menu.
 */
@Composable
internal fun CountingAppBar(
    title: String,
    stepIndex: Int, // 0, 1, 2
    onBack: () -> Unit,
    onLoadSample: () -> Unit,
    onClearCounts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var menuExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(CountingTokens.Background)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(statusTop + 106.dp)
        ) {
            val w = size.width
            val h = size.height

            // Back translucent wave (9% opacity)
            val backWave = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.90f)
                cubicTo(w * 0.68f, h * 1.04f, w * 0.30f, h * 0.80f, 0f, h * 0.94f)
                close()
            }
            drawPath(backWave, color = CountingTokens.Purple500.copy(alpha = 0.09f))

            // Second translucent wave (12% opacity)
            val midWave = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.87f)
                cubicTo(w * 0.72f, h * 0.99f, w * 0.28f, h * 0.77f, 0f, h * 0.90f)
                close()
            }
            drawPath(midWave, color = CountingTokens.Purple400.copy(alpha = 0.12f))

            // Main gradient purple header wave
            val mainWave = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.83f)
                cubicTo(w * 0.70f, h * 0.95f, w * 0.28f, h * 0.74f, 0f, h * 0.87f)
                close()
            }
            drawPath(
                path = mainWave,
                brush = Brush.linearGradient(
                    colors = listOf(
                        CountingTokens.Purple700,
                        CountingTokens.Purple600,
                        CountingTokens.Purple500,
                        CountingTokens.Purple400
                    ),
                    start = Offset.Zero,
                    end = Offset(w, h)
                )
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = w * 0.36f,
                center = Offset(w * 0.90f, h * 0.18f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = statusTop, bottom = 18.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("counting_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = "Step ${stepIndex + 1} of 2",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.84f)
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("counting_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More options",
                            tint = Color.White
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = Color.White
                    ) {
                        DropdownMenuItem(
                            text = { Text("Load sample values", color = CountingTokens.TextPrimary) },
                            onClick = {
                                menuExpanded = false
                                onLoadSample()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Clear all counts", color = CountingTokens.Red) },
                            onClick = {
                                menuExpanded = false
                                onClearCounts()
                            }
                        )
                    }
                }
            }

            // Smooth 2-segment progress bar inside header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(2) { segment ->
                    val targetFill = if (segment <= stepIndex) 1f else 0f
                    val fillFraction by animateFloatAsState(
                        targetValue = targetFill,
                        animationSpec = tween(durationMillis = 320, easing = CountingTokens.StateEasing),
                        label = "progress_segment_$segment"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(Color.White.copy(alpha = 0.28f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fillFraction)
                                .height(4.dp)
                                .clip(RoundedCornerShape(percent = 50))
                                .background(Color.White)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Keyboard-first cash denomination row (no tiny -/+ steppers).
 * Tapping anywhere on the row focuses the pill numeric input and selects all text.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CountingRowItem(
    denomination: CashDenomination,
    subtitle: String?,
    count: Long,
    rowTotalMinor: Long,
    unitCaption: String,
    maxDigits: Int,
    showDecimals: Boolean,
    isLastRow: Boolean,
    focusRequester: FocusRequester,
    onNextOrDone: () -> Unit,
    onValueChange: (String) -> Unit,
    onStepDelta: (Long) -> Unit,
    rowHeightDp: Int,
    inputTag: String,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val countText = if (count == 0L) "" else count.toString()
    var tfv by remember { mutableStateOf(TextFieldValue(countText, TextRange(countText.length))) }

    // Keep TextFieldValue synced when external state changes (e.g. Clear / Load sample).
    LaunchedEffect(countText) {
        if (tfv.text != countText) {
            tfv = TextFieldValue(
                text = countText,
                selection = if (isFocused) TextRange(0, countText.length) else TextRange(countText.length)
            )
        }
    }

    // Select all text on focus & smoothly scroll focused row into view above keyboard + sticky bar.
    LaunchedEffect(isFocused) {
        if (isFocused) {
            tfv = tfv.copy(selection = TextRange(0, tfv.text.length))
            delay(80)
            bringIntoViewRequester.bringIntoView()
        }
    }

    val isFilled = count > 0L
    val animatedRowTotal = rememberAnimatedMinorValue(rowTotalMinor, reducedMotion, 260)

    val rowBg by animateColorAsState(
        targetValue = if (isFocused) CountingTokens.Purple50 else CountingTokens.Background,
        animationSpec = tween(160, easing = CountingTokens.StateEasing),
        label = "row_bg"
    )
    val inputBg by animateColorAsState(
        targetValue = when {
            isFocused -> CountingTokens.Background
            isFilled -> CountingTokens.Purple50
            else -> CountingTokens.Background
        },
        animationSpec = tween(160, easing = CountingTokens.StateEasing),
        label = "input_bg"
    )
    val inputBorder by animateColorAsState(
        targetValue = when {
            isFocused -> CountingTokens.Purple500
            isFilled -> CountingTokens.Purple600.copy(alpha = 0.65f)
            else -> CountingTokens.InputBorder
        },
        animationSpec = tween(160, easing = CountingTokens.StateEasing),
        label = "input_border"
    )
    val focusRingColor = if (isFocused) CountingTokens.Purple500.copy(alpha = 0.20f) else Color.Transparent

    val denomNumber = denomination.label.removePrefix("ETB ").trim()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .background(rowBg)
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = CountingTokens.Purple500.copy(alpha = 0.14f))
            ) {
                focusRequester.requestFocus()
                scope.launch {
                    delay(80)
                    bringIntoViewRequester.bringIntoView()
                }
            }
            .height(rowHeightDp.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Denomination
        Column(modifier = Modifier.width(78.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "ETB",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    color = CountingTokens.TextSecondary,
                    modifier = Modifier.padding(bottom = 2.dp, end = 2.dp)
                )
                Text(
                    text = denomNumber,
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (denomNumber.length >= 4) 17.sp else 19.sp,
                    lineHeight = 22.sp,
                    color = CountingTokens.TextPrimary,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1
                )
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 10.sp,
                    color = CountingTokens.TextSecondary,
                    maxLines = 1
                )
            }
        }

        // Centre: Accessible - / numeric input pill / + controls (48dp touch targets)
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            IconButton(
                onClick = { onStepDelta(-1L) },
                enabled = count > 0L,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${inputTag}_minus")
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(if (count > 0L) CountingTokens.Purple50 else CountingTokens.SurfaceSoft)
                        .border(
                            width = 1.dp,
                            color = if (count > 0L) CountingTokens.InputBorder else CountingTokens.Border,
                            shape = RoundedCornerShape(percent = 50)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Decrease ${denomination.label} $unitCaption",
                        tint = if (count > 0L) CountingTokens.Purple600 else CountingTokens.Placeholder,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .border(width = 2.dp, color = focusRingColor, shape = RoundedCornerShape(16.dp))
                    .padding(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(70.dp)
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(inputBg)
                        .border(
                            width = if (isFocused) 1.5.dp else 1.dp,
                            color = inputBorder,
                            shape = RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicTextField(
                                value = tfv,
                                onValueChange = { incoming ->
                                    val digitsOnly = incoming.text.filter { it.isDigit() }
                                        .trimStart('0')
                                        .take(maxDigits)
                                    tfv = TextFieldValue(
                                        text = digitsOnly,
                                        selection = TextRange(digitsOnly.length)
                                    )
                                    onValueChange(digitsOnly)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp)
                                    .focusRequester(focusRequester)
                                    .semantics {
                                        contentDescription = "${denomination.label} $unitCaption"
                                    }
                                    .testTag(inputTag),
                                singleLine = true,
                                interactionSource = interactionSource,
                                cursorBrush = SolidColor(CountingTokens.Purple600),
                                textStyle = TextStyle(
                                    fontFamily = ValteSansFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = CountingTokens.TextPrimary,
                                    textAlign = TextAlign.Center,
                                    fontFeatureSettings = "tnum"
                                ),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = if (isLastRow) ImeAction.Done else ImeAction.Next,
                                    autoCorrectEnabled = false
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { onNextOrDone() },
                                    onDone = { onNextOrDone() }
                                ),
                                decorationBox = { inner ->
                                    Box(contentAlignment = Alignment.Center) {
                                        if (tfv.text.isEmpty()) {
                                            Text(
                                                text = "0",
                                                fontFamily = ValteSansFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 17.sp,
                                                color = CountingTokens.Placeholder,
                                                textAlign = TextAlign.Center,
                                                style = TextStyle(fontFeatureSettings = "tnum")
                                            )
                                        }
                                        inner()
                                    }
                                }
                            )
                        }
                        Text(
                            text = unitCaption,
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 9.sp,
                            color = CountingTokens.TextSecondary.copy(alpha = 0.85f),
                            lineHeight = 10.sp
                        )
                    }
                }
            }

            IconButton(
                onClick = { onStepDelta(1L) },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${inputTag}_plus")
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(CountingTokens.Purple50)
                        .border(
                            width = 1.dp,
                            color = CountingTokens.InputBorder,
                            shape = RoundedCornerShape(percent = 50)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Increase ${denomination.label} $unitCaption",
                        tint = CountingTokens.Purple600,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Right: Tabular row total ("-" when zero)
        val totalText = when {
            rowTotalMinor == 0L -> "-"
            showDecimals -> EtbFormatter.format(animatedRowTotal, includeCurrency = false)
            else -> EtbFormatter.format(animatedRowTotal, includeCurrency = false)
        }
        Text(
            text = totalText,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (totalText.length > 10) 12.sp else 13.5.sp,
            color = if (rowTotalMinor == 0L) CountingTokens.Placeholder else CountingTokens.TextPrimary,
            textAlign = TextAlign.End,
            maxLines = 1,
            style = TextStyle(fontFeatureSettings = "tnum"),
            modifier = Modifier
                .width(88.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (rowTotalMinor > 0L) CountingTokens.Purple50 else Color.Transparent)
                .padding(horizontal = 8.dp, vertical = 10.dp)
        )
    }
}

/**
 * Sticky white bottom summary bar (top radius 24dp, soft upward purple shadow).
 */
@Composable
internal fun CountingStickyBottomBar(
    totalLabel: String?,
    totalMinor: Long?,
    buttonText: String,
    isLoading: Boolean = false,
    reducedMotion: Boolean,
    buttonTestTag: String,
    totalTestTag: String? = null,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val barShape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .shadow(
                elevation = 8.dp,
                shape = barShape,
                ambientColor = CountingTokens.Purple700.copy(alpha = 0.08f),
                spotColor = CountingTokens.Purple700.copy(alpha = 0.10f)
            )
            .clip(barShape)
            .background(CountingTokens.Purple50)
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        if (totalLabel != null && totalMinor != null) {
            val animatedTotal = rememberAnimatedMinorValue(totalMinor, reducedMotion, 300)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = totalLabel,
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = CountingTokens.TextSecondary,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    AnimatedMoneyText(
                        minorUnits = animatedTotal,
                        fontSize = 23.sp,
                        color = CountingTokens.TextPrimary,
                        modifier = if (totalTestTag != null) Modifier.testTag(totalTestTag) else Modifier
                    )
                }

                CountingGradientButton(
                    text = buttonText,
                    isLoading = isLoading,
                    onClick = onButtonClick,
                    modifier = Modifier.width(164.dp),
                    testTag = buttonTestTag
                )
            }
        } else {
            CountingGradientButton(
                text = buttonText,
                isLoading = isLoading,
                onClick = onButtonClick,
                modifier = Modifier.fillMaxWidth(),
                testTag = buttonTestTag
            )
        }
    }
}

@Composable
internal fun AnimatedMoneyText(
    minorUnits: Long,
    fontSize: TextUnit,
    color: Color,
    modifier: Modifier = Modifier
) {
    Text(
        text = EtbFormatter.format(minorUnits),
        fontFamily = ValteSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = fontSize,
        color = color,
        maxLines = 1,
        style = TextStyle(fontFeatureSettings = "tnum"),
        modifier = modifier
    )
}

@Composable
internal fun CountingGradientButton(
    text: String,
    isLoading: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !isLoading) 0.97f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "counting_cta_scale"
    )
    val pillShape = RoundedCornerShape(percent = 50)

    Box(
        modifier = modifier
            .height(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 12.dp,
                shape = pillShape,
                ambientColor = CountingTokens.Purple500.copy(alpha = 0.26f),
                spotColor = CountingTokens.Purple500.copy(alpha = 0.28f)
            )
            .clip(pillShape)
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        CountingTokens.Purple700,
                        CountingTokens.Purple600,
                        CountingTokens.Purple500,
                        CountingTokens.Purple400
                    )
                )
            )
            .clickable(
                enabled = !isLoading,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isLoading) "Saving..." else text,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            color = Color.White,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp)
        )
    }
}
