package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.BUNDLE_DENOMINATIONS
import com.example.domain.BUNDLE_NOTES_COUNT
import com.example.domain.CashCalculator
import com.example.domain.DateUtils
import com.example.domain.EtbFormatter
import com.example.domain.PETTY_DENOMINATIONS
import com.example.ui.ValteUiState
import com.example.ui.theme.ValteDivider
import com.example.ui.theme.ValteErrorContainer
import com.example.ui.theme.ValteErrorRed
import com.example.ui.theme.ValteLavenderBorder
import com.example.ui.theme.ValteLavenderSurface
import com.example.ui.theme.ValteMutedText
import com.example.ui.theme.ValtePrimaryPurple
import com.example.ui.theme.ValtePrimaryText
import com.example.ui.theme.ValteSansFamily
import com.example.ui.theme.ValteSecondaryText
import com.example.ui.theme.ValteSuccessContainer
import com.example.ui.theme.ValteSuccessGreen
import com.example.ui.theme.ValteSurface
import kotlinx.coroutines.delay
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

private val IntegerCommaFmt = DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US))

private fun formatWholeCount(value: Long): String = IntegerCommaFmt.format(value)

private fun compactDenomLabel(minorValue: Long): String {
    return when {
        minorValue >= 100L -> (minorValue / 100L).toString()
        else -> String.format(Locale.US, "%.2f", minorValue / 100.0)
    }
}

private fun compactAmountSize(formatted: String, baseSp: Float = 11f): TextUnit {
    return when {
        formatted.length >= 15 -> (baseSp - 2.2f).coerceAtLeast(8.5f).sp
        formatted.length >= 13 -> (baseSp - 1.5f).coerceAtLeast(9f).sp
        formatted.length >= 11 -> (baseSp - 0.8f).coerceAtLeast(9.5f).sp
        else -> baseSp.sp
    }
}

private val SheetHeaderTint = Color(0xFFFAFAFD)
private val SheetSubHeaderTint = Color(0xFFF3F4F8)
private val SheetRowAlt = Color(0xFFFAFAFC)
private val SheetAccentTint = Color(0xFFF4F0FD)
private val SheetAccentBorder = Color(0xFFDDD3F8)

// Balanced two-column split: Bundle amounts reach millions so the left column gets slightly more width.
private const val LEFT_COL_WEIGHT = 0.53f
private const val RIGHT_COL_WEIGHT = 0.47f

// Inner column weights for Note | Qty | Amount
private const val BUNDLE_W_NOTE = 0.19f
private const val BUNDLE_W_QTY = 0.19f
private const val BUNDLE_W_AMT = 0.62f

private const val PETTY_W_NOTE = 0.25f
private const val PETTY_W_QTY = 0.21f
private const val PETTY_W_AMT = 0.54f

/**
 * Generates a complete, cash-book-ready plain-text summary containing all 4 sections:
 * A. Bundle Cash (all 5 denominations with Bundles, Total Notes, and Amount + Subtotal)
 * B. Petty Cash (all 11 denominations grouped under BIRR and SANTIM + Subtotal)
 * C. Total Physical Cash
 * D. Cash Book Entry (Previous Ending Balance, DR, CR, Today Ending Balance, Difference)
 */
fun formatCashBookSlip(
    state: ValteUiState,
    includeDenominations: Boolean = true
): String {
    val dateLabel = DateUtils.formatDisplayDate(state.workingDate)
    val status = if (state.isBalanced) "BALANCED" else "UNBALANCED"
    val sb = StringBuilder()

    sb.appendLine("VALTE — Cash Book Preview")
    sb.appendLine("${state.branchName} · $dateLabel")
    sb.appendLine("Status: $status")

    if (includeDenominations) {
        sb.appendLine()
        sb.appendLine("A. BUNDLE CASH")
        sb.appendLine("Note | Bundles | Total Notes | Amount (ETB)")
        BUNDLE_DENOMINATIONS.forEach { denom ->
            val bundles = state.bundleCounts[denom.minorValue] ?: 0L
            val totalNotes = bundles * BUNDLE_NOTES_COUNT
            val amt = CashCalculator.bundleTotalMinor(denom.minorValue, bundles)
            sb.appendLine(
                "${denom.label} | ${formatWholeCount(bundles)} | ${formatWholeCount(totalNotes)} | ${
                    EtbFormatter.format(amt, includeCurrency = false)
                }"
            )
        }
        sb.appendLine(
            "Bundle Cash Subtotal: ETB ${EtbFormatter.format(state.totalBundleCashMinor, includeCurrency = false)}"
        )

        sb.appendLine()
        sb.appendLine("B. PETTY CASH")
        val birrDenoms = PETTY_DENOMINATIONS.filter { it.minorValue >= 1_00L }
        val santimDenoms = PETTY_DENOMINATIONS.filter { it.minorValue < 1_00L }
        sb.appendLine("BIRR (Note | Quantity | Amount ETB)")
        birrDenoms.forEach { denom ->
            val qty = state.pettyCounts[denom.minorValue] ?: 0L
            val amt = CashCalculator.pettyRowTotalMinor(denom.minorValue, qty)
            sb.appendLine(
                "${denom.label} | ${formatWholeCount(qty)} | ${EtbFormatter.format(amt, includeCurrency = false)}"
            )
        }
        sb.appendLine("SANTIM (Note | Quantity | Amount ETB)")
        santimDenoms.forEach { denom ->
            val qty = state.pettyCounts[denom.minorValue] ?: 0L
            val amt = CashCalculator.pettyRowTotalMinor(denom.minorValue, qty)
            sb.appendLine(
                "${denom.label} | ${formatWholeCount(qty)} | ${EtbFormatter.format(amt, includeCurrency = false)}"
            )
        }
        sb.appendLine(
            "Petty Cash Subtotal: ETB ${EtbFormatter.format(state.totalPettyCashMinor, includeCurrency = false)}"
        )
    }

    sb.appendLine()
    sb.appendLine("C. TOTAL PHYSICAL CASH")
    sb.appendLine("Bundle Cash Total:   ETB ${EtbFormatter.format(state.totalBundleCashMinor, includeCurrency = false)}")
    sb.appendLine("Petty Cash Total:    ETB ${EtbFormatter.format(state.totalPettyCashMinor, includeCurrency = false)}")
    sb.appendLine("Total Physical Cash: ETB ${EtbFormatter.format(state.physicalCashMinor, includeCurrency = false)}")

    sb.appendLine()
    sb.appendLine("D. CASH BOOK ENTRY")
    sb.appendLine(
        "Previous Ending Balance: ETB ${EtbFormatter.format(state.previousEndingBalanceMinor, includeCurrency = false)}"
    )
    sb.appendLine("DR (+ Debit):            ETB ${EtbFormatter.format(state.debitMinor, includeCurrency = false)}")
    sb.appendLine("CR (- Credit):           ETB ${EtbFormatter.format(state.creditMinor, includeCurrency = false)}")
    sb.appendLine(
        "Today Ending Balance:    ETB ${EtbFormatter.format(state.calculatedBalanceMinor, includeCurrency = false)}"
    )
    sb.appendLine("Difference:              ${EtbFormatter.formatSigned(state.differenceMinor, includeCurrency = true)}")

    return sb.toString().trimEnd()
}

internal fun copyCashBookSlip(
    context: Context,
    state: ValteUiState,
    onFeedback: (String) -> Unit
) {
    val slip = formatCashBookSlip(state, includeDenominations = true)
    copyToClipboard(context, "VALTE Cash Book Preview", slip)
    onFeedback("Copied full cash book summary")
}

internal fun shareCashBookSlip(
    context: Context,
    state: ValteUiState
) {
    val displayDate = DateUtils.formatDisplayDate(state.workingDate)
    val slip = formatCashBookSlip(state, includeDenominations = true)
    sharePlainText(
        context = context,
        text = slip,
        title = "VALTE Cash Book - $displayDate"
    )
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun sharePlainText(context: Context, text: String, title: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share Cash Book Summary"))
}

/**
 * Compact, single-window banking Cash Book Preview showing:
 * - Left: A. Bundle Cash (all 5 denominations + subtotal) and C. Cash Book (Prev, DR, CR, Ending)
 * - Right: B. Petty Cash (all 11 denominations: BIRR & SANTIM + subtotal)
 * - Bottom bar: Total Physical Cash (and optional Difference row)
 *
 * Every amount row can be tapped to copy its exact figure.
 * Falls back cleanly to a stacked layout only on ultra-narrow or heavily zoomed accessibility screens.
 */
@Composable
fun CashBookPreviewCard(
    state: ValteUiState,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
    showCardHeader: Boolean = true,
    showDifferenceRow: Boolean = true,
    showActionButtons: Boolean = true
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var justCopiedAll by remember { mutableStateOf(false) }

    LaunchedEffect(justCopiedAll) {
        if (justCopiedAll) {
            delay(1800L)
            justCopiedAll = false
        }
    }

    val copySingleRow: (String, Long, Boolean) -> Unit = { label, minor, signed ->
        val plainValue = if (signed) {
            EtbFormatter.formatSigned(minor, includeCurrency = false)
        } else {
            EtbFormatter.format(minor, includeCurrency = false)
        }
        copyToClipboard(context, label, plainValue)
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onFeedback("Copied $label: $plainValue")
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = ValteSurface,
        border = BorderStroke(1.dp, ValteLavenderBorder),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (showCardHeader) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SheetHeaderTint)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "CASH BOOK SUMMARY",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        letterSpacing = 0.7.sp,
                        color = ValtePrimaryPurple,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "Tap any row to copy",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.5.sp,
                        color = ValteMutedText,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                HorizontalDivider(color = ValteDivider, thickness = 1.dp)
            }

            CompactCashBookBody(
                state = state,
                showDifferenceRow = showDifferenceRow,
                onCopyAmount = copySingleRow
            )

            if (showActionButtons) {
                HorizontalDivider(color = ValteDivider, thickness = 1.dp)
                CashBookActionButtons(
                    justCopiedAll = justCopiedAll,
                    primaryCopy = true,
                    onCopyAll = {
                        copyCashBookSlip(context, state, onFeedback)
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        justCopiedAll = true
                    },
                    onShare = { shareCashBookSlip(context, state) },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactCashBookBody(
    state: ValteUiState,
    showDifferenceRow: Boolean,
    onCopyAmount: (label: String, minor: Long, signed: Boolean) -> Unit
) {
    val fontScale = LocalDensity.current.fontScale
    val balanced = state.isBalanced
    val statusColor = if (balanced) ValteSuccessGreen else ValteErrorRed
    val statusBg = if (balanced) ValteSuccessContainer else ValteErrorContainer

    Column(modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val useTwoColumn = maxWidth >= 312.dp && fontScale <= 1.3f

            if (useTwoColumn) {
                // Single-window balanced 2-column ledger:
                // Left = Bundle (5 rows + subtotal) + Cash Book (Prev / DR / CR / Ending) ≈ 333dp
                // Right = Petty (11 rows + subtotal) ≈ 333dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    Column(modifier = Modifier.weight(LEFT_COL_WEIGHT)) {
                        BundleCompactSection(
                            state = state,
                            onCopyAmount = onCopyAmount,
                            rowHeight = 26.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                        HorizontalDivider(color = SheetAccentBorder, thickness = 1.dp)
                        CashBookLedgerSection(
                            state = state,
                            onCopyAmount = onCopyAmount,
                            rowHeight = 28.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = true)
                        )
                    }

                    VerticalDivider(
                        color = ValteDivider,
                        thickness = 1.dp,
                        modifier = Modifier.fillMaxHeight()
                    )

                    PettyCompactSection(
                        state = state,
                        onCopyAmount = onCopyAmount,
                        rowHeight = 24.dp,
                        modifier = Modifier
                            .weight(RIGHT_COL_WEIGHT)
                            .fillMaxHeight()
                    )
                }
            } else {
                // Accessibility / ultra-narrow fallback stacked layout (still compact)
                Column(modifier = Modifier.fillMaxWidth()) {
                    BundleCompactSection(
                        state = state,
                        onCopyAmount = onCopyAmount,
                        rowHeight = 30.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    HorizontalDivider(color = SheetAccentBorder, thickness = 1.dp)
                    PettyCompactSection(
                        state = state,
                        onCopyAmount = onCopyAmount,
                        rowHeight = 28.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    HorizontalDivider(color = SheetAccentBorder, thickness = 1.dp)
                    CashBookLedgerSection(
                        state = state,
                        onCopyAmount = onCopyAmount,
                        rowHeight = 32.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Full-width Total Physical Cash footer band
        HorizontalDivider(color = SheetAccentBorder, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SheetAccentTint)
                .clickable(
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = ValtePrimaryPurple.copy(alpha = 0.12f))
                ) {
                    onCopyAmount("Total Physical Cash", state.physicalCashMinor, false)
                }
                .heightIn(min = 48.dp)
                .padding(horizontal = 12.dp, vertical = 7.dp)
                .testTag("preview_total_cash_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.padding(end = 8.dp)) {
                Text(
                    text = "TOTAL PHYSICAL CASH",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.5.sp,
                    color = ValtePrimaryPurple,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = "Bundle + Petty",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 10.sp,
                    color = ValteSecondaryText,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                val totalStr = EtbFormatter.format(state.physicalCashMinor, includeCurrency = false)
                SmoothEtbText(
                    minorUnits = state.physicalCashMinor,
                    fontSize = compactAmountSize(totalStr, baseSp = 17f),
                    amountColor = ValtePrimaryText,
                    currencyColor = ValteSecondaryText,
                    centsColor = ValteSecondaryText,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = "Copy Total Physical Cash",
                    tint = ValtePrimaryPurple.copy(alpha = 0.7f),
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        if (showDifferenceRow) {
            HorizontalDivider(color = statusColor.copy(alpha = 0.22f), thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(statusBg)
                    .clickable(
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = statusColor.copy(alpha = 0.14f))
                    ) {
                        onCopyAmount("Difference", state.differenceMinor, true)
                    }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .testTag("preview_difference_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Difference",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    color = statusColor,
                    maxLines = 1,
                    softWrap = false
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    SmoothEtbText(
                        minorUnits = state.differenceMinor,
                        fontSize = 14.5.sp,
                        amountColor = statusColor,
                        currencyColor = statusColor.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Bold,
                        signed = true,
                        modifier = Modifier.testTag("reconciliation_difference_text")
                    )
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy Difference",
                        tint = statusColor.copy(alpha = 0.75f),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BundleCompactSection(
    state: ValteUiState,
    onCopyAmount: (label: String, minor: Long, signed: Boolean) -> Unit,
    rowHeight: Dp,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        SectionMicroHeader(
            title = "BUNDLE CASH",
            trailing = "1 bdl = 1k",
            startPad = 9.dp,
            endPad = 7.dp
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .background(SheetSubHeaderTint)
                .padding(start = 9.dp, end = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MicroHeaderCell("Note", Modifier.weight(BUNDLE_W_NOTE), TextAlign.Start)
            MicroHeaderCell("Qty", Modifier.weight(BUNDLE_W_QTY), TextAlign.Center)
            MicroHeaderCell("ETB", Modifier.weight(BUNDLE_W_AMT), TextAlign.End)
        }
        HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)

        BUNDLE_DENOMINATIONS.forEachIndexed { idx, denom ->
            val bundles = state.bundleCounts[denom.minorValue] ?: 0L
            val amt = CashCalculator.bundleTotalMinor(denom.minorValue, bundles)
            CompactDenomRow(
                noteLabel = compactDenomLabel(denom.minorValue),
                quantity = bundles,
                amountMinor = amt,
                noteWeight = BUNDLE_W_NOTE,
                qtyWeight = BUNDLE_W_QTY,
                amtWeight = BUNDLE_W_AMT,
                alternate = idx % 2 == 1,
                rowHeight = rowHeight,
                startPad = 9.dp,
                endPad = 7.dp,
                onClick = { onCopyAmount("Bundle ${denom.label}", amt, false) }
            )
            if (idx < BUNDLE_DENOMINATIONS.lastIndex) {
                HorizontalDivider(color = ValteDivider.copy(alpha = 0.65f), thickness = 0.5.dp)
            }
        }

        HorizontalDivider(color = SheetAccentBorder, thickness = 0.75.dp)
        CompactSubtotalRow(
            label = "Subtotal",
            minorUnits = state.totalBundleCashMinor,
            startPad = 9.dp,
            endPad = 7.dp,
            testTag = "preview_bundle_subtotal_row",
            onClick = { onCopyAmount("Bundle Cash Subtotal", state.totalBundleCashMinor, false) }
        )
    }
}

@Composable
private fun PettyCompactSection(
    state: ValteUiState,
    onCopyAmount: (label: String, minor: Long, signed: Boolean) -> Unit,
    rowHeight: Dp,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        SectionMicroHeader(
            title = "PETTY CASH",
            trailing = "Birr · Santim",
            startPad = 7.dp,
            endPad = 9.dp
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .background(SheetSubHeaderTint)
                .padding(start = 7.dp, end = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MicroHeaderCell("Note", Modifier.weight(PETTY_W_NOTE), TextAlign.Start)
            MicroHeaderCell("Qty", Modifier.weight(PETTY_W_QTY), TextAlign.Center)
            MicroHeaderCell("ETB", Modifier.weight(PETTY_W_AMT), TextAlign.End)
        }
        HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)

        Column(modifier = Modifier.weight(1f, fill = false)) {
            PETTY_DENOMINATIONS.forEachIndexed { idx, denom ->
                val qty = state.pettyCounts[denom.minorValue] ?: 0L
                val amt = CashCalculator.pettyRowTotalMinor(denom.minorValue, qty)
                val isFirstSantim = denom.minorValue < 1_00L &&
                    (idx > 0 && PETTY_DENOMINATIONS[idx - 1].minorValue >= 1_00L)

                if (isFirstSantim) {
                    HorizontalDivider(color = SheetAccentBorder, thickness = 1.25.dp)
                }

                CompactDenomRow(
                    noteLabel = compactDenomLabel(denom.minorValue),
                    quantity = qty,
                    amountMinor = amt,
                    noteWeight = PETTY_W_NOTE,
                    qtyWeight = PETTY_W_QTY,
                    amtWeight = PETTY_W_AMT,
                    alternate = idx % 2 == 1,
                    rowHeight = rowHeight,
                    startPad = 7.dp,
                    endPad = 9.dp,
                    onClick = { onCopyAmount("Petty ${denom.label}", amt, false) }
                )

                val nextIsSantim = idx < PETTY_DENOMINATIONS.lastIndex &&
                    denom.minorValue >= 1_00L &&
                    PETTY_DENOMINATIONS[idx + 1].minorValue < 1_00L
                if (idx < PETTY_DENOMINATIONS.lastIndex && !nextIsSantim) {
                    HorizontalDivider(color = ValteDivider.copy(alpha = 0.65f), thickness = 0.5.dp)
                }
            }
        }

        HorizontalDivider(color = SheetAccentBorder, thickness = 0.75.dp)
        CompactSubtotalRow(
            label = "Subtotal",
            minorUnits = state.totalPettyCashMinor,
            startPad = 7.dp,
            endPad = 9.dp,
            testTag = "preview_petty_subtotal_row",
            onClick = { onCopyAmount("Petty Cash Subtotal", state.totalPettyCashMinor, false) }
        )
    }
}

@Composable
private fun CashBookLedgerSection(
    state: ValteUiState,
    onCopyAmount: (label: String, minor: Long, signed: Boolean) -> Unit,
    rowHeight: Dp,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            SectionMicroHeader(
                title = "CASH BOOK",
                trailing = "DR / CR",
                startPad = 9.dp,
                endPad = 7.dp
            )
            HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)

            CompactLedgerRow(
                label = "Prev.",
                minorUnits = state.previousEndingBalanceMinor,
                amountColor = ValtePrimaryText,
                rowHeight = rowHeight,
                testTag = "preview_opening_row",
                onClick = { onCopyAmount("Previous Ending Balance", state.previousEndingBalanceMinor, false) }
            )
            HorizontalDivider(color = ValteDivider.copy(alpha = 0.65f), thickness = 0.5.dp)

            CompactLedgerRow(
                label = "DR (+)",
                minorUnits = state.debitMinor,
                amountColor = if (state.debitMinor > 0L) ValteSuccessGreen else ValteMutedText,
                signed = state.debitMinor > 0L,
                rowHeight = rowHeight,
                testTag = "preview_dr_row",
                onClick = { onCopyAmount("DR", state.debitMinor, false) }
            )
            HorizontalDivider(color = ValteDivider.copy(alpha = 0.65f), thickness = 0.5.dp)

            CompactLedgerRow(
                label = "CR (-)",
                minorUnits = -state.creditMinor,
                amountColor = if (state.creditMinor > 0L) ValteErrorRed else ValteMutedText,
                signed = state.creditMinor > 0L,
                rowHeight = rowHeight,
                testTag = "preview_cr_row",
                onClick = { onCopyAmount("CR", state.creditMinor, false) }
            )
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = SheetAccentBorder, thickness = 0.75.dp)
            CompactLedgerRow(
                label = "Ending",
                minorUnits = state.calculatedBalanceMinor,
                amountColor = ValtePrimaryPurple,
                highlightBg = SheetAccentTint,
                bold = true,
                rowHeight = 28.dp,
                testTag = "preview_calculated_ending_row",
                onClick = { onCopyAmount("Today Ending Balance", state.calculatedBalanceMinor, false) }
            )
        }
    }
}

@Composable
private fun SectionMicroHeader(
    title: String,
    trailing: String,
    startPad: Dp,
    endPad: Dp
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
            .background(ValteSurface)
            .padding(start = startPad, end = endPad),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.5.sp,
            letterSpacing = 0.5.sp,
            color = ValtePrimaryPurple,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = trailing,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 9.sp,
            color = ValteMutedText,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun MicroHeaderCell(
    text: String,
    modifier: Modifier,
    textAlign: TextAlign
) {
    Text(
        text = text,
        fontFamily = ValteSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 9.5.sp,
        color = ValteSecondaryText,
        textAlign = textAlign,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
    )
}

@Composable
private fun CompactDenomRow(
    noteLabel: String,
    quantity: Long,
    amountMinor: Long,
    noteWeight: Float,
    qtyWeight: Float,
    amtWeight: Float,
    alternate: Boolean,
    rowHeight: Dp,
    startPad: Dp,
    endPad: Dp,
    onClick: () -> Unit
) {
    val active = amountMinor > 0L
    val formatted = EtbFormatter.format(amountMinor, includeCurrency = false)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(rowHeight)
            .background(if (alternate) SheetRowAlt else ValteSurface)
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = ValtePrimaryPurple.copy(alpha = 0.09f)),
                onClick = onClick
            )
            .padding(start = startPad, end = endPad),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = noteLabel,
            fontFamily = ValteSansFamily,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 11.sp,
            color = if (active) ValtePrimaryText else ValteSecondaryText,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(noteWeight)
        )
        Text(
            text = if (quantity > 0L) formatWholeCount(quantity) else "—",
            fontFamily = ValteSansFamily,
            fontWeight = if (quantity > 0L) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = 10.5.sp,
            color = if (quantity > 0L) ValtePrimaryText else ValteMutedText,
            textAlign = TextAlign.Center,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(qtyWeight)
        )
        Text(
            text = formatted,
            fontFamily = ValteSansFamily,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = compactAmountSize(formatted, baseSp = 10.8f),
            color = if (active) ValtePrimaryText else ValteMutedText,
            textAlign = TextAlign.End,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(amtWeight)
        )
    }
}

@Composable
private fun CompactSubtotalRow(
    label: String,
    minorUnits: Long,
    startPad: Dp,
    endPad: Dp,
    testTag: String,
    onClick: () -> Unit
) {
    val formatted = EtbFormatter.format(minorUnits, includeCurrency = false)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .background(SheetHeaderTint)
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = ValtePrimaryPurple.copy(alpha = 0.1f)),
                onClick = onClick
            )
            .padding(start = startPad, end = endPad)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.5.sp,
            color = ValtePrimaryText,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = formatted,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.Bold,
            fontSize = compactAmountSize(formatted, baseSp = 11.2f),
            color = ValtePrimaryText,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun CompactLedgerRow(
    label: String,
    minorUnits: Long,
    amountColor: Color,
    rowHeight: Dp,
    testTag: String,
    highlightBg: Color = ValteSurface,
    bold: Boolean = false,
    signed: Boolean = false,
    onClick: () -> Unit
) {
    val formatted = if (signed) {
        EtbFormatter.formatSigned(minorUnits, includeCurrency = false)
    } else {
        EtbFormatter.format(minorUnits, includeCurrency = false)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(rowHeight)
            .background(highlightBg)
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = ValtePrimaryPurple.copy(alpha = 0.1f)),
                onClick = onClick
            )
            .padding(start = 9.dp, end = 7.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = ValteSansFamily,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            fontSize = if (bold) 11.sp else 10.5.sp,
            color = if (bold) ValtePrimaryPurple else ValteSecondaryText,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(end = 4.dp)
        )
        Text(
            text = formatted,
            fontFamily = ValteSansFamily,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            fontSize = compactAmountSize(formatted, baseSp = if (bold) 11.5f else 10.8f),
            color = amountColor,
            style = TextStyle(fontFeatureSettings = "tnum"),
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
internal fun CashBookActionButtons(
    justCopiedAll: Boolean,
    onCopyAll: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    primaryCopy: Boolean = true
) {
    val copyContainer = when {
        justCopiedAll -> ValteSuccessGreen
        primaryCopy -> ValtePrimaryPurple
        else -> ValteLavenderSurface
    }
    val copyContent = when {
        justCopiedAll || primaryCopy -> Color.White
        else -> ValtePrimaryPurple
    }
    val copyBorder = when {
        justCopiedAll || primaryCopy -> null
        else -> BorderStroke(1.dp, SheetAccentBorder)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = if (primaryCopy) Color.White else ValtePrimaryPurple),
                    onClick = onCopyAll
                )
                .testTag("preview_copy_all_button"),
            shape = RoundedCornerShape(12.dp),
            color = copyContainer,
            border = copyBorder
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (justCopiedAll) Icons.Rounded.Check else Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    tint = copyContent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (justCopiedAll) "Copied!" else "Copy All",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                    color = copyContent,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Surface(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = ValtePrimaryPurple),
                    onClick = onShare
                )
                .testTag("preview_share_button"),
            shape = RoundedCornerShape(12.dp),
            color = ValteSurface,
            border = BorderStroke(1.dp, ValteLavenderBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = "Share cash book summary",
                    tint = ValtePrimaryText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Share",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                    color = ValtePrimaryText,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Single-window Cash Book Preview modal sheet opened from Daily Calculation or Cash Counting.
 * Displays Bundle Cash, Petty Cash, DR/CR Cash Book, Total Physical Cash, and Difference together
 * with Copy All & Share actions at the bottom.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CashBookPreviewSheet(
    state: ValteUiState,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val balanced = state.isBalanced
    val statusColor = if (balanced) ValteSuccessGreen else ValteErrorRed
    val statusBg = if (balanced) ValteSuccessContainer else ValteErrorContainer
    val displayDate = remember(state.workingDate) { DateUtils.formatDisplayDate(state.workingDate) }

    var justCopiedAll by remember { mutableStateOf(false) }
    LaunchedEffect(justCopiedAll) {
        if (justCopiedAll) {
            delay(1800L)
            justCopiedAll = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ValteSurface,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ValteSurface)
                .navigationBarsPadding()
        ) {
            // Subtle drag pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 4.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(ValteDivider)
                )
            }

            // Compact sticky header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cash Book Preview",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = ValtePrimaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${state.branchName} · $displayDate",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 11.5.sp,
                        color = ValteSecondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(percent = 50),
                    color = statusBg
                ) {
                    Text(
                        text = if (balanced) "BALANCED" else "UNBALANCED",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.4.sp,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("preview_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close preview",
                        tint = ValteSecondaryText
                    )
                }
            }

            HorizontalDivider(color = ValteDivider, thickness = 1.dp)

            // Scroll safety net only for ultra-small windows / large font scales
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                CashBookPreviewCard(
                    state = state,
                    onFeedback = onFeedback,
                    showCardHeader = true,
                    showDifferenceRow = true,
                    showActionButtons = false,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                )
            }

            HorizontalDivider(color = ValteDivider, thickness = 1.dp)
            CashBookActionButtons(
                justCopiedAll = justCopiedAll,
                primaryCopy = true,
                onCopyAll = {
                    copyCashBookSlip(context, state, onFeedback)
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    justCopiedAll = true
                },
                onShare = { shareCashBookSlip(context, state) },
                modifier = Modifier
                    .background(ValteSurface)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}
