package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CashDenomination
import com.example.domain.EtbFormatter
import com.example.ui.components.SmoothEtbText
import com.example.ui.theme.ValteSansFamily

internal object CountingTokens {
    val Primary = Color(0xFF6D28D9)
    val PrimaryTint = Color(0xFFF6F2FF)
    val Canvas = Color(0xFFF7F7FA)
    val Background = Color(0xFFFFFFFF)
    val RowAlt = Color(0xFFFAFAFC)
    val SurfaceMuted = Color(0xFFF5F5F8)
    val Divider = Color(0xFFE8E8EF)
    val GroupDivider = Color(0xFFD7D0EA)
    val InputBorder = Color(0xFFD4D6E0)
    val TextPrimary = Color(0xFF161822)
    val TextSecondary = Color(0xFF5F6475)
    val TextMuted = Color(0xFF8C91A1)
    val Danger = Color(0xFFD93843)
}

internal fun sanitizeCountingDigits(raw: String, maxDigits: Int): String =
    raw.filter { it.isDigit() }
        .trimStart('0')
        .take(maxDigits)

// Consistent proportional column weights shared across Bundle Cash and Petty Cash.
private const val NOTE_COL_WEIGHT = 0.28f
private const val QTY_COL_WEIGHT = 0.30f
private const val AMOUNT_COL_WEIGHT = 0.42f

/**
 * Compact flat banking app bar (#6D28D9) with back arrow, title, step indicator,
 * Preview & Copy icon, overflow menu, and a 2dp progress track.
 */
@Composable
internal fun CountingAppBar(
    title: String,
    stepIndex: Int,
    onBack: () -> Unit,
    onOpenPreview: () -> Unit,
    onClearCounts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var menuExpanded by remember { mutableStateOf(false) }
    val progress = if (stepIndex == 0) 0.5f else 1f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CountingTokens.Primary)
            .padding(top = statusTop)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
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

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp),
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
                Text(
                    text = "Step ${stepIndex + 1} of 2",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    color = Color.White.copy(alpha = 0.84f),
                    maxLines = 1
                )
            }

            IconButton(
                onClick = onOpenPreview,
                modifier = Modifier.testTag("counting_preview_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                    contentDescription = "Preview & Copy",
                    tint = Color.White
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
                    containerColor = CountingTokens.Background,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Preview & Copy",
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.Medium,
                                color = CountingTokens.TextPrimary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenPreview()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Clear all counts",
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.Medium,
                                color = CountingTokens.Danger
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

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(Color.White.copy(alpha = 0.24f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .fillMaxHeight()
                    .background(Color.White)
            )
        }
    }
}

/**
 * Slim banking context strip directly under the app bar.
 * Displays branch/date on the left and optional compact summary metric on the right
 * (e.g., inline Birr/Santim subtotals on Petty Cash so no vertical space is wasted).
 */
@Composable
internal fun CountingInfoLine(
    leftText: String,
    modifier: Modifier = Modifier,
    rightText: String? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CountingTokens.SurfaceMuted)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 28.dp)
                .padding(horizontal = 16.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = leftText,
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                color = CountingTokens.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (!rightText.isNullOrBlank()) {
                Text(
                    text = rightText,
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.5.sp,
                    lineHeight = 13.sp,
                    color = CountingTokens.TextSecondary,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
        HorizontalDivider(color = CountingTokens.Divider, thickness = 1.dp)
    }
}

/**
 * Compact proportional column header shared across Bundle Cash and Petty Cash.
 */
@Composable
internal fun CountingColumnHeaderRow(
    denominationLabel: String,
    quantityLabel: String,
    amountLabel: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CountingTokens.RowAlt)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = denominationLabel,
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 0.2.sp,
                color = CountingTokens.TextSecondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(NOTE_COL_WEIGHT)
            )
            Text(
                text = quantityLabel,
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 0.2.sp,
                color = CountingTokens.TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(QTY_COL_WEIGHT)
            )
            Text(
                text = amountLabel,
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 0.2.sp,
                color = CountingTokens.TextSecondary,
                textAlign = TextAlign.End,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(AMOUNT_COL_WEIGHT)
            )
        }
        HorizontalDivider(color = CountingTokens.Divider, thickness = 1.dp)
    }
}

/**
 * Slim 20dp micro-section label row separating BIRR and SANTIM groups in Petty Cash
 * with an inline right-aligned group subtotal so tellers immediately distinguish notes vs coins.
 */
@Composable
internal fun CountingGroupHeaderRow(
    groupLabel: String,
    subtotalMinor: Long,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CountingTokens.PrimaryTint)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = groupLabel,
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp,
                letterSpacing = 0.8.sp,
                color = CountingTokens.Primary,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = "ETB ${EtbFormatter.format(subtotalMinor, includeCurrency = false)}",
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                color = CountingTokens.Primary.copy(alpha = 0.85f),
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                softWrap = false
            )
        }
        HorizontalDivider(color = CountingTokens.GroupDivider, thickness = 0.75.dp)
    }
}

/**
 * Compact, high-precision banking denomination row shared across Bundle Cash and Petty Cash.
 * - Left:   "200 ETB" / "0.50 ETB" (crisp tabular numeral + muted ETB suffix).
 * - Middle: Centered whole-number input, blank when zero, neutral border when unfocused,
 *           subtle purple border + row tint strictly when focused.
 * - Right:  Right-aligned tabular auto-calculated amount that never wraps.
 */
@Composable
internal fun CountingRowItem(
    denomination: CashDenomination,
    count: Long,
    rowTotalMinor: Long,
    unitLabel: String,
    maxDigits: Int,
    isLastRow: Boolean,
    focusRequester: FocusRequester,
    onFocused: () -> Unit,
    onNextOrDone: () -> Unit,
    onValueChange: (String) -> Unit,
    inputTag: String,
    modifier: Modifier = Modifier,
    inputHeight: Dp = 36.dp,
    compactMode: Boolean = false,
    alternateBackground: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val countText = if (count == 0L) "" else count.toString()
    var tfv by remember { mutableStateOf(TextFieldValue(countText, TextRange(countText.length))) }

    LaunchedEffect(countText) {
        if (tfv.text != countText) {
            tfv = TextFieldValue(
                text = countText,
                selection = if (isFocused) TextRange(0, countText.length) else TextRange(countText.length)
            )
        }
    }

    LaunchedEffect(isFocused) {
        if (isFocused) {
            withFrameNanos { }
            tfv = tfv.copy(selection = TextRange(0, tfv.text.length))
            onFocused()
        }
    }

    val denomNumber = denomination.label.removePrefix("ETB ").trim()
    val fontScale = LocalDensity.current.fontScale
    val rowTotalText = EtbFormatter.format(rowTotalMinor, includeCurrency = false)

    val denomSp = if (compactMode) 14.sp else 15.sp
    val etbSp = if (compactMode) 9.5.sp else 10.5.sp
    val inputSp = if (compactMode) 14.5.sp else 16.sp

    val amountFontSize = when {
        rowTotalText.length >= 15 -> 11.sp
        rowTotalText.length >= 13 && fontScale > 1.15f -> 11.5.sp
        rowTotalText.length >= 13 -> 12.5.sp
        rowTotalText.length >= 11 && fontScale > 1.15f -> 12.5.sp
        compactMode -> 13.5.sp
        else -> 14.5.sp
    }

    val rowBg = when {
        isFocused -> CountingTokens.PrimaryTint
        alternateBackground -> CountingTokens.RowAlt
        else -> CountingTokens.Background
    }
    val keyboardController = LocalSoftwareKeyboardController.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(rowBg)
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = CountingTokens.Primary.copy(alpha = 0.08f))
            ) {
                focusRequester.requestFocus()
                keyboardController?.show()
            }
            .padding(horizontal = 16.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Left: Denomination ("200 ETB", "0.50 ETB")
        Text(
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = denomSp,
                        color = CountingTokens.TextPrimary,
                        fontFeatureSettings = "tnum"
                    )
                ) {
                    append(denomNumber)
                }
                withStyle(
                    SpanStyle(
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = etbSp,
                        color = CountingTokens.TextMuted
                    )
                ) {
                    append(" ETB")
                }
            },
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(NOTE_COL_WEIGHT)
        )

        // Middle: Entire bordered box is the native BasicTextField touch target so every tap opens the keypad.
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
                .weight(QTY_COL_WEIGHT)
                .height(inputHeight)
                .focusRequester(focusRequester)
                .semantics {
                    contentDescription = "${denomination.label} $unitLabel, whole number"
                }
                .testTag(inputTag),
            singleLine = true,
            interactionSource = interactionSource,
            cursorBrush = SolidColor(CountingTokens.Primary),
            textStyle = TextStyle(
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = inputSp,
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
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(CountingTokens.Background)
                        .border(
                            width = if (isFocused) 1.5.dp else 1.dp,
                            color = if (isFocused) CountingTokens.Primary else CountingTokens.InputBorder,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    innerTextField()
                }
            }
        )

        // Right: Auto-calculated amount aligned flush right
        SmoothEtbText(
            minorUnits = rowTotalMinor,
            fontSize = amountFontSize,
            amountColor = if (rowTotalMinor > 0L) CountingTokens.TextPrimary else CountingTokens.TextMuted,
            fontWeight = if (rowTotalMinor > 0L) FontWeight.SemiBold else FontWeight.Normal,
            showCurrency = false,
            durationMillis = 160,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(AMOUNT_COL_WEIGHT)
        )
    }
}

/**
 * Keyboard-aware fixed flat banking bottom summary bar.
 * - Keyboard open: slim 40dp strip showing only the live total so rows stay unobstructed.
 * - Keyboard closed: live total + primary action button.
 */
@Composable
internal fun CountingBottomBar(
    totalLabel: String,
    totalMinor: Long,
    isKeyboardOpen: Boolean,
    buttonText: String,
    buttonIcon: ImageVector? = null,
    isLoading: Boolean = false,
    buttonTestTag: String,
    totalTestTag: String,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fontScale = LocalDensity.current.fontScale
    val formattedNumber = EtbFormatter.format(totalMinor, includeCurrency = false)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CountingTokens.Background)
    ) {
        HorizontalDivider(color = CountingTokens.Divider, thickness = 1.dp)

        if (isKeyboardOpen) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 40.dp)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = totalLabel,
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = CountingTokens.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 12.dp)
                )
                SmoothEtbText(
                    minorUnits = totalMinor,
                    fontSize = if (formattedNumber.length >= 13 && fontScale > 1.15f) 13.sp else 15.sp,
                    currencyColor = CountingTokens.TextSecondary,
                    amountColor = CountingTokens.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    durationMillis = 220,
                    modifier = Modifier.testTag(totalTestTag)
                )
            }
        } else {
            val totalFontSize = when {
                formattedNumber.length >= 14 -> 14.5.sp
                formattedNumber.length >= 12 && fontScale > 1.15f -> 14.5.sp
                formattedNumber.length >= 12 -> 16.5.sp
                fontScale > 1.2f -> 16.5.sp
                else -> 18.5.sp
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = totalLabel,
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        color = CountingTokens.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    SmoothEtbText(
                        minorUnits = totalMinor,
                        fontSize = totalFontSize,
                        currencyColor = CountingTokens.TextSecondary,
                        amountColor = CountingTokens.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        durationMillis = 220,
                        modifier = Modifier.testTag(totalTestTag)
                    )
                }

                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .widthIn(min = 132.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isLoading) CountingTokens.Primary.copy(alpha = 0.72f)
                            else CountingTokens.Primary
                        )
                        .clickable(
                            enabled = !isLoading,
                            role = Role.Button,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = Color.White),
                            onClick = onButtonClick
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag(buttonTestTag),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isLoading) "Saving..." else buttonText,
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (buttonIcon != null && !isLoading) {
                            Icon(
                                imageVector = buttonIcon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
