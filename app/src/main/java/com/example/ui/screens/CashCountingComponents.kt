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
    val PrimaryTint = Color(0xFFF5F2FF)
    val Background = Color(0xFFFFFFFF)
    val RowAlt = Color(0xFFFAFAFC)
    val SurfaceMuted = Color(0xFFF4F4F7)
    val Divider = Color(0xFFE5E7EB)
    val InputBorder = Color(0xFFD1D5DB)
    val TextPrimary = Color(0xFF141620)
    val TextSecondary = Color(0xFF5F6475)
    val Danger = Color(0xFFD93843)
}

internal fun sanitizeCountingDigits(raw: String, maxDigits: Int): String =
    raw.filter { it.isDigit() }
        .trimStart('0')
        .take(maxDigits)

// Consistent proportional column weights across header and rows for crisp alignment on every phone width.
private const val NOTE_COL_WEIGHT = 0.29f
private const val QTY_COL_WEIGHT = 0.31f
private const val AMOUNT_COL_WEIGHT = 0.40f

/**
 * Compact flat solid deep-purple (#6D28D9) app bar with back arrow, title,
 * step subtitle, Preview & Copy button, overflow menu, and a slim 2dp progress bar.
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
                .heightIn(min = 54.dp)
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
                    .padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    lineHeight = 23.sp,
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
                    color = Color.White.copy(alpha = 0.85f),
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
                .height(2.5.dp)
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
 * Slim single banking info strip below the header ("Main Branch · Dec 29, 2026"
 * plus " · 1 bundle = 1,000 notes" on Bundle Cash).
 */
@Composable
internal fun CountingInfoLine(
    text: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CountingTokens.SurfaceMuted)
    ) {
        Text(
            text = text,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.5.sp,
            lineHeight = 16.sp,
            color = CountingTokens.TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 9.dp)
        )
        HorizontalDivider(color = CountingTokens.Divider, thickness = 1.dp)
    }
}

/**
 * Full-width proportional table column headers: Note | Bundles (or Quantity) | Amount (ETB).
 */
@Composable
internal fun CountingColumnHeaderRow(
    quantityLabel: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CountingTokens.Background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 38.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Note",
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = CountingTokens.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(NOTE_COL_WEIGHT)
            )
            Text(
                text = quantityLabel,
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = CountingTokens.TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(QTY_COL_WEIGHT)
            )
            Text(
                text = "Amount (ETB)",
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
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
 * Subtle section header for Petty Cash ("BIRR" / "SANTIM") with live right-aligned subtotal.
 */
@Composable
internal fun PettyGroupInlineHeader(
    title: String,
    subtotalMinor: Long,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CountingTokens.SurfaceMuted)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 34.dp)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                letterSpacing = 0.8.sp,
                color = CountingTokens.TextSecondary,
                maxLines = 1
            )
            SmoothEtbText(
                minorUnits = subtotalMinor,
                fontSize = 13.sp,
                currencyColor = CountingTokens.TextSecondary,
                amountColor = CountingTokens.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                durationMillis = 200
            )
        }
        HorizontalDivider(color = CountingTokens.Divider, thickness = 1.dp)
    }
}

/**
 * Full-width banking-standard cash counting row shared across Bundle Cash and Petty Cash.
 * - Proportional columns fill the entire screen width with exact alignment.
 * - Crisp spaced label: "ETB 200" (small muted ETB + bold charcoal tabular numeral).
 * - Comfortable 48-52dp input box with 10dp corners; completely blank when zero.
 * - Subtle focused tint + 2dp purple border for unmistakable active-row clarity.
 * - Right-aligned tabular amount that auto-sizes slightly for very large totals and never wraps.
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
    rowMinHeight: Dp = 60.dp,
    inputMinHeight: Dp = 48.dp,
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

    val amountFontSize = when {
        rowTotalText.length >= 15 -> 12.5.sp
        rowTotalText.length >= 13 && fontScale > 1.15f -> 13.sp
        rowTotalText.length >= 13 -> 14.5.sp
        rowTotalText.length >= 11 && fontScale > 1.2f -> 14.sp
        else -> 16.sp
    }

    val rowBg = when {
        isFocused -> CountingTokens.PrimaryTint
        alternateBackground -> CountingTokens.RowAlt
        else -> CountingTokens.Background
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = rowMinHeight)
            .background(rowBg)
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = CountingTokens.Primary.copy(alpha = 0.08f))
            ) {
                focusRequester.requestFocus()
            }
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Left column: clean ETB + denomination label
        Text(
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.5.sp,
                        color = CountingTokens.TextSecondary
                    )
                ) {
                    append("ETB ")
                }
                withStyle(
                    SpanStyle(
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = CountingTokens.TextPrimary,
                        fontFeatureSettings = "tnum"
                    )
                ) {
                    append(denomNumber)
                }
            },
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(NOTE_COL_WEIGHT)
        )

        // Center column: large crisp numeric input filling column evenly (blank when zero)
        Box(
            modifier = Modifier
                .weight(QTY_COL_WEIGHT)
                .heightIn(min = inputMinHeight)
                .clip(RoundedCornerShape(10.dp))
                .background(CountingTokens.Background)
                .border(
                    width = if (isFocused) 2.dp else 1.dp,
                    color = when {
                        isFocused -> CountingTokens.Primary
                        count > 0L -> CountingTokens.Primary.copy(alpha = 0.35f)
                        else -> CountingTokens.InputBorder
                    },
                    shape = RoundedCornerShape(10.dp)
                )
                .padding(horizontal = 8.dp),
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
                        contentDescription = "${denomination.label} $unitLabel, whole number"
                    }
                    .testTag(inputTag),
                singleLine = true,
                interactionSource = interactionSource,
                cursorBrush = SolidColor(CountingTokens.Primary),
                textStyle = TextStyle(
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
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
                )
            )
        }

        // Right column: flexible right-aligned smooth tabular amount, never wraps
        SmoothEtbText(
            minorUnits = rowTotalMinor,
            fontSize = amountFontSize,
            amountColor = if (rowTotalMinor > 0L) CountingTokens.TextPrimary else CountingTokens.TextSecondary,
            fontWeight = if (rowTotalMinor > 0L) FontWeight.SemiBold else FontWeight.Medium,
            showCurrency = false,
            durationMillis = 180,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(AMOUNT_COL_WEIGHT)
        )
    }
}

/**
 * Keyboard-aware fixed flat banking bottom bar.
 * - Keyboard open: slim 40dp strip showing ONLY the live total.
 * - Keyboard closed: live total + fixed deep purple primary button.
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
                    fontSize = 12.5.sp,
                    color = CountingTokens.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 12.dp)
                )
                SmoothEtbText(
                    minorUnits = totalMinor,
                    fontSize = if (formattedNumber.length >= 13 && fontScale > 1.15f) 13.5.sp else 15.5.sp,
                    currencyColor = CountingTokens.TextSecondary,
                    amountColor = CountingTokens.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    durationMillis = 240,
                    modifier = Modifier.testTag(totalTestTag)
                )
            }
        } else {
            val totalFontSize = when {
                formattedNumber.length >= 14 -> 15.5.sp
                formattedNumber.length >= 12 && fontScale > 1.15f -> 15.5.sp
                formattedNumber.length >= 12 -> 17.5.sp
                fontScale > 1.2f -> 17.5.sp
                else -> 19.5.sp
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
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
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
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
                        durationMillis = 240,
                        modifier = Modifier.testTag(totalTestTag)
                    )
                }

                Box(
                    modifier = Modifier
                        .heightIn(min = 50.dp)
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
                        .padding(horizontal = 16.dp, vertical = 12.dp)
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
                            fontSize = 14.5.sp,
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
