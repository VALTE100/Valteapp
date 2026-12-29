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
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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

// Bundle Cash table proportional column weights: Note | Bundles | Total Notes | Amount
private const val BUNDLE_COL_NOTE = 0.23f
private const val BUNDLE_COL_QTY = 0.16f
private const val BUNDLE_COL_NOTES = 0.24f
private const val BUNDLE_COL_AMT = 0.37f

// Petty Cash table proportional column weights: Note | Quantity | Amount
private const val PETTY_COL_NOTE = 0.30f
private const val PETTY_COL_QTY = 0.24f
private const val PETTY_COL_AMT = 0.46f

private val PreviewRowAlt = Color(0xFFFAFAFC)
private val PreviewHeaderBg = Color(0xFFF4F4F7)
private val PreviewSubtotalBg = Color(0xFFF1EFF9)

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
 * Full banking Cash Book Preview showing all 4 sections expanded:
 * A. Bundle Cash (all 5 denominations with Bundles, Total Notes, Amount, Subtotal)
 * B. Petty Cash (all 11 denominations grouped by BIRR and SANTIM, Subtotal)
 * C. Total Physical Cash
 * D. Cash Book Entry (Previous Ending Balance, DR, CR, Today Ending Balance, Difference)
 *
 * Every denomination row and summary amount is tappable to copy its exact number.
 */
@Composable
fun CashBookPreviewCard(
    state: ValteUiState,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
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
        shape = RoundedCornerShape(16.dp),
        color = ValteSurface,
        border = BorderStroke(1.dp, ValteLavenderBorder),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Card Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFAFAFD))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ValteLavenderSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                            contentDescription = null,
                            tint = ValtePrimaryPurple,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Cash Book Preview",
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = ValtePrimaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.branchName} · $displayDate",
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.sp,
                            color = ValteSecondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(percent = 50),
                    color = statusBg
                ) {
                    Text(
                        text = if (balanced) "BALANCED" else "DIFF",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.5.sp,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            HorizontalDivider(color = ValteDivider, thickness = 1.dp)

            CashBookBreakdownSections(
                state = state,
                onCopyAmount = copySingleRow
            )

            HorizontalDivider(color = ValteDivider, thickness = 1.dp)

            CashBookActionButtons(
                justCopiedAll = justCopiedAll,
                onCopyAll = {
                    val slip = formatCashBookSlip(state, includeDenominations = true)
                    copyToClipboard(context, "VALTE Cash Book Preview", slip)
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    justCopiedAll = true
                    onFeedback("Copied full cash book preview")
                },
                onShare = {
                    val slip = formatCashBookSlip(state, includeDenominations = true)
                    sharePlainText(
                        context = context,
                        text = slip,
                        title = "VALTE Cash Book - $displayDate"
                    )
                },
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
    }
}

/**
 * Shared 4-section full denomination breakdown used inside both the inline card
 * and the near-full-screen Preview & Copy modal sheet.
 */
@Composable
private fun CashBookBreakdownSections(
    state: ValteUiState,
    onCopyAmount: (label: String, minor: Long, signed: Boolean) -> Unit
) {
    val birrDenoms = remember { PETTY_DENOMINATIONS.filter { it.minorValue >= 1_00L } }
    val santimDenoms = remember { PETTY_DENOMINATIONS.filter { it.minorValue < 1_00L } }
    val balanced = state.isBalanced
    val statusColor = if (balanced) ValteSuccessGreen else ValteErrorRed
    val statusBg = if (balanced) ValteSuccessContainer else ValteErrorContainer

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Tap any row to copy its exact amount.",
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            color = ValteSecondaryText,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )

        // ============================================================
        // A. BUNDLE CASH (all 5 denominations)
        // ============================================================
        PreviewSectionHeader("A. BUNDLE CASH")

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PreviewHeaderBg)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TableHeaderCell("Note", Modifier.weight(BUNDLE_COL_NOTE), TextAlign.Start)
            TableHeaderCell("Bundles", Modifier.weight(BUNDLE_COL_QTY), TextAlign.Center)
            TableHeaderCell("Total Notes", Modifier.weight(BUNDLE_COL_NOTES), TextAlign.End)
            TableHeaderCell("Amount", Modifier.weight(BUNDLE_COL_AMT), TextAlign.End)
        }
        HorizontalDivider(color = ValteDivider, thickness = 1.dp)

        BUNDLE_DENOMINATIONS.forEachIndexed { idx, denom ->
            val bundles = state.bundleCounts[denom.minorValue] ?: 0L
            val totalNotes = bundles * BUNDLE_NOTES_COUNT
            val amt = CashCalculator.bundleTotalMinor(denom.minorValue, bundles)
            val amtColor = if (amt > 0L) ValtePrimaryText else ValteSecondaryText

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (idx % 2 == 1) PreviewRowAlt else ValteSurface)
                    .clickable(
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = ValtePrimaryPurple.copy(alpha = 0.08f))
                    ) {
                        onCopyAmount("Bundle ${denom.label}", amt, false)
                    }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = denom.label,
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = ValtePrimaryText,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(BUNDLE_COL_NOTE)
                )
                Text(
                    text = formatWholeCount(bundles),
                    fontFamily = ValteSansFamily,
                    fontWeight = if (bundles > 0L) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = 13.sp,
                    color = if (bundles > 0L) ValtePrimaryText else ValteSecondaryText,
                    textAlign = TextAlign.Center,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(BUNDLE_COL_QTY)
                )
                Text(
                    text = formatWholeCount(totalNotes),
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.5.sp,
                    color = if (totalNotes > 0L) ValtePrimaryText else ValteSecondaryText,
                    textAlign = TextAlign.End,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .weight(BUNDLE_COL_NOTES)
                        .padding(end = 4.dp)
                )
                Text(
                    text = EtbFormatter.format(amt, includeCurrency = false),
                    fontFamily = ValteSansFamily,
                    fontWeight = if (amt > 0L) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 13.sp,
                    color = amtColor,
                    textAlign = TextAlign.End,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(BUNDLE_COL_AMT)
                )
            }
            HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)
        }

        PreviewCopyRow(
            label = "Bundle Cash Subtotal",
            minorUnits = state.totalBundleCashMinor,
            amountColor = ValtePrimaryText,
            highlightBg = PreviewSubtotalBg,
            bold = true,
            onClick = { onCopyAmount("Bundle Cash Subtotal", state.totalBundleCashMinor, false) },
            testTag = "preview_bundle_subtotal_row"
        )

        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = ValteDivider, thickness = 1.dp)

        // ============================================================
        // B. PETTY CASH (all 11 denominations: BIRR & SANTIM)
        // ============================================================
        PreviewSectionHeader("B. PETTY CASH")

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PreviewHeaderBg)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TableHeaderCell("Note", Modifier.weight(PETTY_COL_NOTE), TextAlign.Start)
            TableHeaderCell("Quantity", Modifier.weight(PETTY_COL_QTY), TextAlign.Center)
            TableHeaderCell("Amount (ETB)", Modifier.weight(PETTY_COL_AMT), TextAlign.End)
        }
        HorizontalDivider(color = ValteDivider, thickness = 1.dp)

        SubgroupBand("BIRR")
        birrDenoms.forEachIndexed { idx, denom ->
            val qty = state.pettyCounts[denom.minorValue] ?: 0L
            val amt = CashCalculator.pettyRowTotalMinor(denom.minorValue, qty)
            PettyBreakdownRow(
                label = denom.label,
                quantity = qty,
                amountMinor = amt,
                alternate = idx % 2 == 1,
                onClick = { onCopyAmount("Petty ${denom.label}", amt, false) }
            )
            HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)
        }

        SubgroupBand("SANTIM")
        santimDenoms.forEachIndexed { idx, denom ->
            val qty = state.pettyCounts[denom.minorValue] ?: 0L
            val amt = CashCalculator.pettyRowTotalMinor(denom.minorValue, qty)
            PettyBreakdownRow(
                label = denom.label,
                quantity = qty,
                amountMinor = amt,
                alternate = idx % 2 == 1,
                onClick = { onCopyAmount("Petty ${denom.label}", amt, false) }
            )
            HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)
        }

        PreviewCopyRow(
            label = "Petty Cash Subtotal",
            minorUnits = state.totalPettyCashMinor,
            amountColor = ValtePrimaryText,
            highlightBg = PreviewSubtotalBg,
            bold = true,
            onClick = { onCopyAmount("Petty Cash Subtotal", state.totalPettyCashMinor, false) },
            testTag = "preview_petty_subtotal_row"
        )

        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = ValteDivider, thickness = 1.dp)

        // ============================================================
        // C. TOTAL PHYSICAL CASH
        // ============================================================
        PreviewSectionHeader("C. TOTAL PHYSICAL CASH")

        PreviewCopyRow(
            label = "Bundle Cash Total",
            minorUnits = state.totalBundleCashMinor,
            amountColor = ValtePrimaryText,
            onClick = { onCopyAmount("Bundle Cash", state.totalBundleCashMinor, false) },
            testTag = "preview_bundle_cash_row"
        )
        HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)
        PreviewCopyRow(
            label = "Petty Cash Total",
            minorUnits = state.totalPettyCashMinor,
            amountColor = ValtePrimaryText,
            onClick = { onCopyAmount("Petty Cash", state.totalPettyCashMinor, false) },
            testTag = "preview_petty_cash_row"
        )
        HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)
        PreviewCopyRow(
            label = "Total Physical Cash",
            minorUnits = state.physicalCashMinor,
            amountColor = ValtePrimaryText,
            highlightBg = PreviewSubtotalBg,
            bold = true,
            onClick = { onCopyAmount("Total Physical Cash", state.physicalCashMinor, false) },
            testTag = "preview_total_cash_row"
        )

        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = ValteDivider, thickness = 1.dp)

        // ============================================================
        // D. CASH BOOK ENTRY
        // ============================================================
        PreviewSectionHeader("D. CASH BOOK ENTRY")

        PreviewCopyRow(
            label = "Previous Ending Balance",
            minorUnits = state.previousEndingBalanceMinor,
            amountColor = ValtePrimaryText,
            onClick = { onCopyAmount("Previous Ending Balance", state.previousEndingBalanceMinor, false) },
            testTag = "preview_opening_row"
        )
        HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)
        PreviewCopyRow(
            label = "DR (+ Debit)",
            minorUnits = state.debitMinor,
            amountColor = if (state.debitMinor > 0L) ValteSuccessGreen else ValteSecondaryText,
            signed = state.debitMinor > 0L,
            onClick = { onCopyAmount("DR", state.debitMinor, false) },
            testTag = "preview_dr_row"
        )
        HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)
        PreviewCopyRow(
            label = "CR (- Credit)",
            minorUnits = -state.creditMinor,
            amountColor = if (state.creditMinor > 0L) ValteErrorRed else ValteSecondaryText,
            signed = state.creditMinor > 0L,
            onClick = { onCopyAmount("CR", state.creditMinor, false) },
            testTag = "preview_cr_row"
        )
        HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)
        PreviewCopyRow(
            label = "Today Ending Balance",
            minorUnits = state.calculatedBalanceMinor,
            amountColor = ValtePrimaryPurple,
            highlightBg = ValteLavenderSurface,
            bold = true,
            onClick = { onCopyAmount("Today Ending Balance", state.calculatedBalanceMinor, false) },
            testTag = "preview_calculated_ending_row"
        )

        // Difference band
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
                .heightIn(min = 50.dp)
                .padding(horizontal = 16.dp, vertical = 11.dp)
                .testTag("preview_difference_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Difference",
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
                color = statusColor
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SmoothEtbText(
                    minorUnits = state.differenceMinor,
                    fontSize = 16.sp,
                    amountColor = statusColor,
                    currencyColor = statusColor.copy(alpha = 0.8f),
                    fontWeight = FontWeight.Bold,
                    signed = true,
                    modifier = Modifier.testTag("reconciliation_difference_text")
                )
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = "Copy difference",
                    tint = statusColor.copy(alpha = 0.75f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun PreviewSectionHeader(text: String) {
    Text(
        text = text,
        fontFamily = ValteSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.5.sp,
        letterSpacing = 0.8.sp,
        color = ValtePrimaryPurple,
        modifier = Modifier
            .fillMaxWidth()
            .background(ValteSurface)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp)
    )
}

@Composable
private fun SubgroupBand(label: String) {
    Text(
        text = label,
        fontFamily = ValteSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 10.5.sp,
        letterSpacing = 0.8.sp,
        color = ValteSecondaryText,
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF8F8FB))
            .padding(horizontal = 14.dp, vertical = 5.dp)
    )
    HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)
}

@Composable
private fun TableHeaderCell(
    text: String,
    modifier: Modifier,
    textAlign: TextAlign
) {
    Text(
        text = text,
        fontFamily = ValteSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        color = ValteSecondaryText,
        textAlign = textAlign,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
private fun PettyBreakdownRow(
    label: String,
    quantity: Long,
    amountMinor: Long,
    alternate: Boolean,
    onClick: () -> Unit
) {
    val amtColor = if (amountMinor > 0L) ValtePrimaryText else ValteSecondaryText
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (alternate) PreviewRowAlt else ValteSurface)
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = ValtePrimaryPurple.copy(alpha = 0.08f)),
                onClick = onClick
            )
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            color = ValtePrimaryText,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(PETTY_COL_NOTE)
        )
        Text(
            text = formatWholeCount(quantity),
            fontFamily = ValteSansFamily,
            fontWeight = if (quantity > 0L) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = 13.5.sp,
            color = if (quantity > 0L) ValtePrimaryText else ValteSecondaryText,
            textAlign = TextAlign.Center,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(PETTY_COL_QTY)
        )
        Text(
            text = EtbFormatter.format(amountMinor, includeCurrency = false),
            fontFamily = ValteSansFamily,
            fontWeight = if (amountMinor > 0L) FontWeight.Bold else FontWeight.Medium,
            fontSize = 13.5.sp,
            color = amtColor,
            textAlign = TextAlign.End,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(PETTY_COL_AMT)
        )
    }
}

@Composable
private fun PreviewCopyRow(
    label: String,
    minorUnits: Long,
    amountColor: Color,
    onClick: () -> Unit,
    testTag: String,
    highlightBg: Color = Color.Transparent,
    bold: Boolean = false,
    signed: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(highlightBg)
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = ValtePrimaryPurple.copy(alpha = 0.10f)),
                onClick = onClick
            )
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = ValteSansFamily,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            fontSize = if (bold) 14.sp else 13.5.sp,
            color = if (bold) ValtePrimaryText else ValteSecondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SmoothEtbText(
                minorUnits = minorUnits,
                fontSize = if (bold) 15.5.sp else 14.5.sp,
                amountColor = amountColor,
                currencyColor = amountColor.copy(alpha = 0.65f),
                fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
                signed = signed
            )
            Icon(
                imageVector = Icons.Outlined.ContentCopy,
                contentDescription = "Copy $label",
                tint = ValteSecondaryText.copy(alpha = 0.55f),
                modifier = Modifier.size(13.5.dp)
            )
        }
    }
}

@Composable
private fun CashBookActionButtons(
    justCopiedAll: Boolean,
    onCopyAll: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 50.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = Color.White),
                    onClick = onCopyAll
                )
                .testTag("preview_copy_all_button"),
            shape = RoundedCornerShape(12.dp),
            color = if (justCopiedAll) ValteSuccessGreen else ValtePrimaryPurple
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (justCopiedAll) Icons.Rounded.Check else Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (justCopiedAll) "Copied!" else "Copy All",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Surface(
            modifier = Modifier
                .heightIn(min = 50.dp)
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
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = "Share cash book summary",
                    tint = ValtePrimaryText,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Share",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                    color = ValtePrimaryText,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Large near-full-screen Cash Book Preview modal displaying a sticky header,
 * complete scrollable 4-section denomination breakdown (A, B, C, D), and
 * sticky Copy All + Share buttons at the bottom.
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ValteSurface,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.94f)
                .background(ValteSurface)
                .navigationBarsPadding()
        ) {
            // Subtle centered drag bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 4.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(ValteDivider)
                )
            }

            // Sticky Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ValteLavenderSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                        contentDescription = null,
                        tint = ValtePrimaryPurple,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cash Book Preview",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = ValtePrimaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${state.branchName} · $displayDate",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.5.sp,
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
                        text = if (balanced) "BALANCED" else "DIFF",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.5.sp,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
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

            // Scrollable complete breakdown (A. Bundle, B. Petty, C. Total Physical, D. Cash Book Entry)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                CashBookBreakdownSections(
                    state = state,
                    onCopyAmount = copySingleRow
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Fixed sticky bottom Copy All & Share bar
            HorizontalDivider(color = ValteDivider, thickness = 1.dp)
            CashBookActionButtons(
                justCopiedAll = justCopiedAll,
                onCopyAll = {
                    val slip = formatCashBookSlip(state, includeDenominations = true)
                    copyToClipboard(context, "VALTE Cash Book Preview", slip)
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    justCopiedAll = true
                    onFeedback("Copied full cash book preview")
                },
                onShare = {
                    val slip = formatCashBookSlip(state, includeDenominations = true)
                    sharePlainText(
                        context = context,
                        text = slip,
                        title = "VALTE Cash Book - $displayDate"
                    )
                },
                modifier = Modifier
                    .background(ValteSurface)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }
}
