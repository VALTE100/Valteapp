package com.example.ui.screens

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CashDenomination
import com.example.domain.EtbFormatter
import com.example.ui.theme.ValteSansFamily
import kotlinx.coroutines.delay

internal object CountingTokens {
    val Purple700 = Color(0xFF4F25C8)
    val Purple600 = Color(0xFF6A35E0)
    val Purple500 = Color(0xFF7C3AED)
    val Purple400 = Color(0xFFA855F7)
    val Purple50 = Color(0xFFF4F0FF)
    val Purple100 = Color(0xFFEAE2FF)

    val Canvas = Color(0xFFF7F5FC)
    val Background = Color(0xFFFFFFFF)
    val RowAlt = Color(0xFFFCFBFF)
    val TableHeaderBg = Color(0xFFF1EDFA)
    val GroupHeaderBg = Color(0xFFF5F2FC)
    val FieldEmptyBg = Color(0xFFFAF9FD)

    val Border = Color(0xFFECE8F6)
    val TableBorder = Color(0xFFE2DCF2)
    val InputBorder = Color(0xFFDED7EE)

    val TextPrimary = Color(0xFF1F2430)
    val TextSecondary = Color(0xFF5B6475)
    val ZeroAmount = Color(0xFF6B7385)
    val Placeholder = Color(0xFF9AA3B5)

    val Green = Color(0xFF18B89A)
    val GreenTint = Color(0xFFE8F8F3)
    val Red = Color(0xFFE65B62)

    val StateEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
    val EntranceEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
}

internal fun sanitizeCountingDigits(raw: String, maxDigits: Int): String =
    raw.filter { it.isDigit() }
        .trimStart('0')
        .take(maxDigits)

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
    durationMillis: Int = 250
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

/**
 * Staggered fade-in (opacity only, 25 ms stagger) respecting reduced motion.
 */
@Composable
internal fun Modifier.countingRowEntrance(
    index: Int,
    stepKey: Int,
    reducedMotion: Boolean
): Modifier {
    if (reducedMotion) return this
    val progress = remember(stepKey) { Animatable(0f) }
    LaunchedEffect(stepKey) {
        delay((index * 25L).coerceAtMost(250L))
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 220, easing = CountingTokens.EntranceEasing)
        )
    }
    return this.graphicsLayer {
        alpha = progress.value
    }
}

/**
 * Compact M3 small top app bar (56dp content + status bar) with flat purple gradient,
 * two-line title + step subtitle, overflow menu, and a 3dp animated bottom progress line.
 */
@Composable
internal fun CountingAppBar(
    title: String,
    stepIndex: Int, // 0 = Bundle (50%), 1 = Petty (100%)
    reducedMotion: Boolean,
    onBack: () -> Unit,
    onLoadSample: () -> Unit,
    onClearCounts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var menuExpanded by remember { mutableStateOf(false) }

    val targetProgress = if (stepIndex == 0) 0.5f else 1f
    val progressAnim = remember { Animatable(if (reducedMotion) targetProgress else 0f) }
    LaunchedEffect(targetProgress, reducedMotion) {
        if (reducedMotion) {
            progressAnim.snapTo(targetProgress)
        } else {
            progressAnim.animateTo(
                targetValue = targetProgress,
                animationSpec = tween(durationMillis = 300, easing = CountingTokens.EntranceEasing)
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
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
            .padding(top = statusTop)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 53.dp) // 53dp + 3dp bottom progress bar = 56dp total app bar height
                .padding(horizontal = 4.dp, vertical = 2.dp),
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

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    lineHeight = 24.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Step ${stepIndex + 1} of 2",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1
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
                    containerColor = Color.White,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Load sample values",
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.Medium,
                                color = CountingTokens.TextPrimary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onLoadSample()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Clear all counts",
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.Medium,
                                color = CountingTokens.Red
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onClearCounts()
                        }
                    )
                }
            }
        }

        // 3dp linear progress line at the bottom edge of the app bar (0 -> 50% -> 100%)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(Color.White.copy(alpha = 0.24f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progressAnim.value.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(Color.White)
            )
        }
    }
}

/**
 * Refined scrolling context bar with branch/date, helper note, and live "X / Y counted" status pill.
 */
@Composable
internal fun CountingContextBlock(
    branchName: String,
    formattedDate: String,
    helperText: String,
    filledCount: Int,
    totalRows: Int,
    modifier: Modifier = Modifier
) {
    val allFilled = filledCount == totalRows && totalRows > 0
    val hasAny = filledCount > 0
    val chipBg by animateColorAsState(
        targetValue = when {
            allFilled -> CountingTokens.GreenTint
            hasAny -> CountingTokens.Purple50
            else -> CountingTokens.Background
        },
        animationSpec = tween(180),
        label = "counted_chip_bg"
    )
    val chipText by animateColorAsState(
        targetValue = when {
            allFilled -> CountingTokens.Green
            hasAny -> CountingTokens.Purple600
            else -> CountingTokens.TextSecondary
        },
        animationSpec = tween(180),
        label = "counted_chip_text"
    )
    val chipBorder by animateColorAsState(
        targetValue = when {
            allFilled -> CountingTokens.Green.copy(alpha = 0.30f)
            hasAny -> CountingTokens.Purple500.copy(alpha = 0.22f)
            else -> CountingTokens.TableBorder
        },
        animationSpec = tween(180),
        label = "counted_chip_border"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "$branchName · $formattedDate",
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                color = CountingTokens.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = helperText,
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = CountingTokens.TextSecondary,
                maxLines = 2
            )
        }

        Surface(
            shape = RoundedCornerShape(percent = 50),
            color = chipBg,
            border = BorderStroke(1.dp, chipBorder)
        ) {
            Text(
                text = "$filledCount / $totalRows",
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = chipText,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}

/**
 * Crisp banking-ledger column header band (34dp min, scrolls with list).
 */
@Composable
internal fun CountingColumnHeaderRow(
    quantityLabel: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CountingTokens.TableHeaderBg)
    ) {
        HorizontalDivider(color = CountingTokens.TableBorder, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 32.dp)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "DENOMINATION",
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 0.55.sp,
                color = CountingTokens.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = quantityLabel.uppercase(),
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 0.55.sp,
                color = CountingTokens.TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.width(104.dp)
            )
            Text(
                text = "AMOUNT",
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 0.55.sp,
                color = CountingTokens.TextSecondary,
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier.width(96.dp)
            )
        }
        HorizontalDivider(color = CountingTokens.TableBorder, thickness = 1.dp)
    }
}

/**
 * Inline (non-sticky) 28dp ledger group header for Petty Cash ("BIRR" / "SANTIM")
 * with a clean live group subtotal on the right.
 */
@Composable
internal fun PettyGroupInlineHeader(
    title: String,
    subtotalMinor: Long,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val animatedSubtotal = rememberAnimatedMinorValue(subtotalMinor, reducedMotion, 250)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CountingTokens.GroupHeaderBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 28.dp)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                letterSpacing = 0.8.sp,
                color = CountingTokens.Purple700,
                maxLines = 1
            )
            Text(
                text = EtbFormatter.format(animatedSubtotal),
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
                color = if (subtotalMinor > 0L) CountingTokens.Purple600 else CountingTokens.TextSecondary,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1
            )
        }
        HorizontalDivider(color = CountingTokens.TableBorder, thickness = 1.dp)
    }
}

/**
 * High-craft banking ledger cash denomination row.
 * Alternating subtle striping, micro ETB pill, tactile recessed/purple-tinted numeric input,
 * crisp tabular right-aligned amounts, and 3.5dp active focus rail.
 */
@Composable
internal fun CountingRowItem(
    denomination: CashDenomination,
    subtitle: String?,
    count: Long,
    rowTotalMinor: Long,
    unitLabel: String, // "bundles" or "quantity"
    maxDigits: Int,
    isLastRow: Boolean,
    isAlternateRow: Boolean,
    focusRequester: FocusRequester,
    onFocused: () -> Unit,
    onNextOrDone: () -> Unit,
    onValueChange: (String) -> Unit,
    rowMinHeightDp: Int,
    inputTag: String,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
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

    // Select all on focus (wait one frame so tap cursor placement doesn't clear selection),
    // and ask parent list to smoothly scroll this row to the 2nd visible position.
    LaunchedEffect(isFocused) {
        if (isFocused) {
            withFrameNanos { }
            tfv = tfv.copy(selection = TextRange(0, tfv.text.length))
            onFocused()
        }
    }

    val isFilled = count > 0L
    val animatedRowTotal = rememberAnimatedMinorValue(rowTotalMinor, reducedMotion, 250)
    val animDuration = if (reducedMotion) 0 else 150

    val baseRowColor = if (isAlternateRow) CountingTokens.RowAlt else CountingTokens.Background
    val rowBg by animateColorAsState(
        targetValue = if (isFocused) CountingTokens.Purple50 else baseRowColor,
        animationSpec = tween(animDuration, easing = CountingTokens.StateEasing),
        label = "row_bg"
    )
    val accentBarColor by animateColorAsState(
        targetValue = if (isFocused) CountingTokens.Purple500 else Color.Transparent,
        animationSpec = tween(animDuration, easing = CountingTokens.StateEasing),
        label = "row_accent_bar"
    )
    val fieldBg by animateColorAsState(
        targetValue = when {
            isFocused -> CountingTokens.Background
            isFilled -> CountingTokens.Purple50
            else -> CountingTokens.FieldEmptyBg
        },
        animationSpec = tween(animDuration, easing = CountingTokens.StateEasing),
        label = "field_bg"
    )
    val fieldBorderColor by animateColorAsState(
        targetValue = when {
            isFocused -> CountingTokens.Purple500
            isFilled -> CountingTokens.Purple500.copy(alpha = 0.48f)
            else -> CountingTokens.InputBorder
        },
        animationSpec = tween(animDuration, easing = CountingTokens.StateEasing),
        label = "field_border"
    )
    val focusRingColor by animateColorAsState(
        targetValue = if (isFocused) CountingTokens.Purple500.copy(alpha = 0.22f) else Color.Transparent,
        animationSpec = tween(animDuration, easing = CountingTokens.StateEasing),
        label = "focus_ring"
    )

    val denomNumber = denomination.label.removePrefix("ETB ").trim()
    val fontScale = LocalDensity.current.fontScale
    val rowTotalText = if (rowTotalMinor == 0L) {
        "0.00"
    } else {
        EtbFormatter.format(animatedRowTotal, includeCurrency = false)
    }
    val amountFontSize = when {
        rowTotalText.length >= 13 -> 11.5.sp
        rowTotalText.length >= 11 -> 13.sp
        rowTotalText.length >= 9 && fontScale > 1.15f -> 13.5.sp
        rowTotalText.length >= 10 -> 14.5.sp
        else -> 16.sp
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .heightIn(min = rowMinHeightDp.dp)
            .background(rowBg)
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = CountingTokens.Purple500.copy(alpha = 0.14f))
            ) {
                focusRequester.requestFocus()
            }
    ) {
        // 3.5dp purple left-edge indicator rail when focused
        Box(
            modifier = Modifier
                .width(3.5.dp)
                .fillMaxHeight()
                .align(Alignment.CenterStart)
                .background(accentBarColor)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = rowMinHeightDp.dp)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Left (flex): crisp ETB micro pill + bold tabular denomination (+ bundle helper)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (isFilled || isFocused) CountingTokens.Purple100 else CountingTokens.Purple50)
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "ETB",
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.3.sp,
                            color = CountingTokens.Purple600,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = denomNumber,
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (denomNumber.length >= 4 && fontScale > 1.15f) 19.sp else 21.sp,
                        lineHeight = 24.sp,
                        color = CountingTokens.TextPrimary,
                        maxLines = 1,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = subtitle,
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        color = CountingTokens.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Centre: 104dp x 44dp fintech outlined numeric cell with soft focus halo
            Box(
                modifier = Modifier
                    .width(104.dp)
                    .heightIn(min = 44.dp)
                    .border(
                        width = 2.5.dp,
                        color = focusRingColor,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(2.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(fieldBg)
                        .border(
                            width = if (isFocused) 1.5.dp else 1.dp,
                            color = fieldBorderColor,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicTextField(
                        value = tfv,
                        onValueChange = { incoming ->
                            if (incoming.text == tfv.text) {
                                tfv = incoming
                                return@BasicTextField
                            }
                            val digitsOnly = sanitizeCountingDigits(incoming.text, maxDigits)
                            val newCursor = if (incoming.text == digitsOnly) {
                                incoming.selection.end.coerceIn(0, digitsOnly.length)
                            } else {
                                digitsOnly.length
                            }
                            tfv = TextFieldValue(
                                text = digitsOnly,
                                selection = TextRange(newCursor)
                            )
                            onValueChange(digitsOnly)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .semantics {
                                contentDescription = "${denomination.label} $unitLabel, number"
                            }
                            .testTag(inputTag),
                        singleLine = true,
                        interactionSource = interactionSource,
                        cursorBrush = SolidColor(CountingTokens.Purple600),
                        textStyle = TextStyle(
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = if (isFilled) CountingTokens.Purple700 else CountingTokens.TextPrimary,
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
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (tfv.text.isEmpty()) {
                                    Text(
                                        text = "0",
                                        fontFamily = ValteSansFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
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
            }

            // Right: 96dp wide, right-aligned, tabular numerals, "0.00" when zero
            Text(
                text = rowTotalText,
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = amountFontSize,
                color = when {
                    rowTotalMinor > 0L -> CountingTokens.TextPrimary
                    isFocused -> CountingTokens.TextSecondary
                    else -> CountingTokens.ZeroAmount
                },
                textAlign = TextAlign.End,
                maxLines = 1,
                softWrap = false,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier.width(96.dp)
            )
        }
    }
}

/**
 * Compact 72dp elevated white bottom bar (top radius 22dp) with crisp top hairline,
 * dual-scale ETB total readout, and gradient action pill with directional/confirm icon.
 */
@Composable
internal fun CountingStickyBottomBar(
    totalLabel: String,
    totalMinor: Long,
    buttonText: String,
    buttonIcon: ImageVector = Icons.AutoMirrored.Rounded.ArrowForward,
    isLoading: Boolean = false,
    reducedMotion: Boolean,
    buttonTestTag: String,
    totalTestTag: String,
    buttonFocusRequester: FocusRequester? = null,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val barShape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    val animatedTotal = rememberAnimatedMinorValue(totalMinor, reducedMotion, 250)
    val fontScale = LocalDensity.current.fontScale
    val formattedNumber = EtbFormatter.format(animatedTotal, includeCurrency = false)
    val totalFontSize = when {
        formattedNumber.length >= 13 -> 15.sp
        formattedNumber.length >= 11 && fontScale > 1.15f -> 15.sp
        formattedNumber.length >= 11 -> 18.sp
        fontScale > 1.15f -> 17.sp
        else -> 21.sp
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = barShape,
                ambientColor = CountingTokens.Purple700.copy(alpha = 0.08f),
                spotColor = CountingTokens.Purple700.copy(alpha = 0.12f)
            ),
        shape = barShape,
        color = CountingTokens.Background,
        border = BorderStroke(1.dp, CountingTokens.Border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics {
                        liveRegion = LiveRegionMode.Polite
                    },
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = totalLabel,
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    color = CountingTokens.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                AnimatedMoneyText(
                    minorUnits = animatedTotal,
                    fontSize = totalFontSize,
                    color = if (totalMinor > 0L) CountingTokens.TextPrimary else CountingTokens.ZeroAmount,
                    modifier = Modifier.testTag(totalTestTag)
                )
            }

            CountingGradientButton(
                text = buttonText,
                trailingIcon = buttonIcon,
                isLoading = isLoading,
                onClick = onButtonClick,
                focusRequester = buttonFocusRequester,
                reducedMotion = reducedMotion,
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
    val numberPart = EtbFormatter.format(minorUnits, includeCurrency = false)
    val currencySize = (fontSize.value * 0.62f).sp
    Text(
        text = buildAnnotatedString {
            withStyle(
                SpanStyle(
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = currencySize,
                    color = CountingTokens.TextSecondary
                )
            ) {
                append("ETB ")
            }
            withStyle(
                SpanStyle(
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = fontSize,
                    color = color,
                    fontFeatureSettings = "tnum"
                )
            ) {
                append(numberPart)
            }
        },
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
internal fun CountingGradientButton(
    text: String,
    trailingIcon: ImageVector? = null,
    isLoading: Boolean = false,
    onClick: () -> Unit,
    focusRequester: FocusRequester? = null,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !isLoading && !reducedMotion) 0.97f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "counting_cta_scale"
    )
    val pillShape = RoundedCornerShape(percent = 50)
    val focusRingModifier = if (focused) {
        Modifier
            .border(
                width = 2.dp,
                color = CountingTokens.Purple500,
                shape = pillShape
            )
            .padding(2.dp)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(focusRingModifier)
            .heightIn(min = 48.dp)
            .widthIn(min = 126.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (isLoading) 0.dp else 8.dp,
                shape = pillShape,
                ambientColor = CountingTokens.Purple500.copy(alpha = 0.25f),
                spotColor = CountingTokens.Purple500.copy(alpha = 0.30f)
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
            .let { base ->
                if (focusRequester != null) base.focusRequester(focusRequester) else base
            }
            .clickable(
                enabled = !isLoading,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = if (isLoading) "Saving..." else text,
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.5.sp,
                color = Color.White,
                maxLines = 1,
                softWrap = false
            )
            if (trailingIcon != null && !isLoading) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
