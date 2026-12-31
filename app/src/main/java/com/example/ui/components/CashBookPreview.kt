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

private fun statementAmountSize(formatted: String, baseSp: Float = 13f): TextUnit {
    return when {
        formatted.length >= 16 -> (baseSp - 2.0f).coerceAtLeast(10f).sp
        formatted.length >= 14 -> (baseSp - 1.2f).coerceAtLeast(10.5f).sp
        else -> baseSp.sp
    }
}

private val StatementSubHeaderBg = Color(0xFFF6F7FA)
private val StatementGroupTint = Color(0xFFF4F0FD)
private val StatementGroupBorder = Color(0xFFDDD3F8)

// Full-width readable statement column weights (no narrow squeezed two-column grids).
private const val COL_DENOM_WEIGHT = 0.34f
private const val COL_QTY_WEIGHT = 0.22f
private const val COL_AMOUNT_WEIGHT = 0.44f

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
 * Professional full-width banking reconciliation statement card.
 * Clearly separated sections prevent narrow squeezed columns on small phones:
 * 1. Cash Book Summary (Prev, DR, CR, Today Ending)
 * 2. Bundle Cash Summary (all 5 denominations + Subtotal)
 * 3. Petty Cash Summary (all 11 denominations grouped under BIRR & SANTIM + Subtotal)
 * 4. Total Physical Cash footer (and optional Difference row)
 *
 * Every amount row can be tapped to copy its exact figure.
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

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (showCardHeader) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "STATEMENT BREAKDOWN",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.7.sp,
                    color = ValteSecondaryText
                )
                Text(
                    text = "Tap any row to copy",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.5.sp,
                    color = ValteMutedText
                )
            }
        }

        // Section 1: Cash Book Summary
        StatementSectionCard(
            title = "Cash Book Summary",
            subtitle = "DR / CR",
            testTag = "preview_cashbook_card"
        ) {
            StatementLedgerRow(
                label = "Previous Ending Balance",
                minorUnits = state.previousEndingBalanceMinor,
                amountColor = ValtePrimaryText,
                testTag = "preview_opening_row",
                onClick = { copySingleRow("Previous Ending Balance", state.previousEndingBalanceMinor, false) }
            )
            HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)
            StatementLedgerRow(
                label = "DR (+ Debit)",
                minorUnits = state.debitMinor,
                amountColor = if (state.debitMinor > 0L) ValteSuccessGreen else ValteMutedText,
                signed = state.debitMinor > 0L,
                testTag = "preview_dr_row",
                onClick = { copySingleRow("DR", state.debitMinor, false) }
            )
            HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)
            StatementLedgerRow(
                label = "CR (− Credit)",
                minorUnits = -state.creditMinor,
                amountColor = if (state.creditMinor > 0L) ValteErrorRed else ValteMutedText,
                signed = state.creditMinor > 0L,
                testTag = "preview_cr_row",
                onClick = { copySingleRow("CR", state.creditMinor, false) }
            )
            HorizontalDivider(color = StatementGroupBorder, thickness = 0.75.dp)
            StatementLedgerRow(
                label = "Expected Cash Balance",
                minorUnits = state.calculatedBalanceMinor,
                amountColor = ValtePrimaryPurple,
                backgroundColor = StatementGroupTint,
                bold = true,
                testTag = "preview_calculated_ending_row",
                onClick = { copySingleRow("Expected Cash Balance", state.calculatedBalanceMinor, false) }
            )
        }

        // Section 2: Bundle Cash Summary
        StatementSectionCard(
            title = "Bundle Cash",
            subtitle = "1 bundle = 1,000 notes",
            testTag = "preview_bundle_card"
        ) {
            StatementTableColumnHeader(
                col1 = "Denomination",
                col2 = "Bundles",
                col3 = "Amount (ETB)"
            )
            BUNDLE_DENOMINATIONS.forEachIndexed { idx, denom ->
                val bundles = state.bundleCounts[denom.minorValue] ?: 0L
                val amt = CashCalculator.bundleTotalMinor(denom.minorValue, bundles)
                StatementDenomRow(
                    label = denom.label,
                    quantity = bundles,
                    amountMinor = amt,
                    onClick = { copySingleRow("Bundle ${denom.label}", amt, false) }
                )
                if (idx < BUNDLE_DENOMINATIONS.lastIndex) {
                    HorizontalDivider(color = ValteDivider.copy(alpha = 0.8f), thickness = 0.5.dp)
                }
            }
            HorizontalDivider(color = StatementGroupBorder, thickness = 0.75.dp)
            StatementSubtotalRow(
                label = "Bundle Subtotal",
                minorUnits = state.totalBundleCashMinor,
                testTag = "preview_bundle_subtotal_row",
                onClick = { copySingleRow("Bundle Cash Subtotal", state.totalBundleCashMinor, false) }
            )
        }

        // Section 3: Petty Cash Summary
        val birrDenoms = remember { PETTY_DENOMINATIONS.filter { it.minorValue >= 1_00L } }
        val santimDenoms = remember { PETTY_DENOMINATIONS.filter { it.minorValue < 1_00L } }
        val birrSubtotal = remember(state.pettyCounts) {
            birrDenoms.sumOf { CashCalculator.pettyRowTotalMinor(it.minorValue, state.pettyCounts[it.minorValue] ?: 0L) }
        }
        val santimSubtotal = remember(state.pettyCounts) {
            santimDenoms.sumOf { CashCalculator.pettyRowTotalMinor(it.minorValue, state.pettyCounts[it.minorValue] ?: 0L) }
        }

        StatementSectionCard(
            title = "Petty Cash",
            subtitle = "Notes & coins",
            testTag = "preview_petty_card"
        ) {
            StatementTableColumnHeader(
                col1 = "Denomination",
                col2 = "Qty",
                col3 = "Amount (ETB)"
            )
            StatementGroupDividerRow(label = "BIRR", subtotalMinor = birrSubtotal)
            birrDenoms.forEachIndexed { idx, denom ->
                val qty = state.pettyCounts[denom.minorValue] ?: 0L
                val amt = CashCalculator.pettyRowTotalMinor(denom.minorValue, qty)
                StatementDenomRow(
                    label = denom.label,
                    quantity = qty,
                    amountMinor = amt,
                    onClick = { copySingleRow("Petty ${denom.label}", amt, false) }
                )
                if (idx < birrDenoms.lastIndex) {
                    HorizontalDivider(color = ValteDivider.copy(alpha = 0.8f), thickness = 0.5.dp)
                }
            }
            StatementGroupDividerRow(label = "SANTIM", subtotalMinor = santimSubtotal)
            santimDenoms.forEachIndexed { idx, denom ->
                val qty = state.pettyCounts[denom.minorValue] ?: 0L
                val amt = CashCalculator.pettyRowTotalMinor(denom.minorValue, qty)
                StatementDenomRow(
                    label = denom.label,
                    quantity = qty,
                    amountMinor = amt,
                    onClick = { copySingleRow("Petty ${denom.label}", amt, false) }
                )
                if (idx < santimDenoms.lastIndex) {
                    HorizontalDivider(color = ValteDivider.copy(alpha = 0.8f), thickness = 0.5.dp)
                }
            }
            HorizontalDivider(color = StatementGroupBorder, thickness = 0.75.dp)
            StatementSubtotalRow(
                label = "Petty Subtotal",
                minorUnits = state.totalPettyCashMinor,
                testTag = "preview_petty_subtotal_row",
                onClick = { copySingleRow("Petty Cash Subtotal", state.totalPettyCashMinor, false) }
            )
        }

        // Section 4: Total Physical Cash (& optional Difference row for preview modal)
        val balanced = state.isBalanced
        val statusColor = if (balanced) ValteSuccessGreen else ValteErrorRed
        val statusBg = if (balanced) ValteSuccessContainer else ValteErrorContainer

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = StatementGroupTint,
            border = BorderStroke(1.dp, StatementGroupBorder),
            shadowElevation = 0.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            role = Role.Button,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = ValtePrimaryPurple.copy(alpha = 0.12f))
                        ) {
                            copySingleRow("Total Physical Cash", state.physicalCashMinor, false)
                        }
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("preview_total_cash_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.padding(end = 10.dp)) {
                        Text(
                            text = "TOTAL PHYSICAL CASH",
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 0.5.sp,
                            color = ValtePrimaryPurple,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = "Bundle + Petty",
                            fontFamily = ValteSansFamily,
                            fontSize = 10.5.sp,
                            color = ValteSecondaryText
                        )
                    }
                    SmoothEtbText(
                        minorUnits = state.physicalCashMinor,
                        fontSize = statementAmountSize(
                            EtbFormatter.format(state.physicalCashMinor, includeCurrency = false),
                            baseSp = 17f
                        ),
                        amountColor = ValtePrimaryText,
                        currencyColor = ValteSecondaryText,
                        centsColor = ValteSecondaryText,
                        fontWeight = FontWeight.Bold,
                        animate = false
                    )
                }

                if (showDifferenceRow) {
                    HorizontalDivider(color = statusColor.copy(alpha = 0.25f), thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(statusBg)
                            .clickable(
                                role = Role.Button,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = statusColor.copy(alpha = 0.14f))
                            ) {
                                copySingleRow("Difference", state.differenceMinor, true)
                            }
                            .heightIn(min = 46.dp)
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                            .testTag("preview_difference_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Difference",
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = statusColor
                        )
                        SmoothEtbText(
                            minorUnits = state.differenceMinor,
                            fontSize = 15.sp,
                            amountColor = statusColor,
                            currencyColor = statusColor.copy(alpha = 0.8f),
                            fontWeight = FontWeight.Bold,
                            signed = true,
                            animate = false,
                            modifier = Modifier.testTag("reconciliation_difference_text")
                        )
                    }
                }
            }
        }

        if (showActionButtons) {
            CashBookActionButtons(
                justCopiedAll = justCopiedAll,
                primaryCopy = true,
                onCopyAll = {
                    copyCashBookSlip(context, state, onFeedback)
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    justCopiedAll = true
                },
                onShare = { shareCashBookSlip(context, state) }
            )
        }
    }
}

@Composable
private fun StatementSectionCard(
    title: String,
    subtitle: String,
    testTag: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = ValteSurface,
        border = BorderStroke(1.dp, ValteLavenderBorder),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ValteSurface)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = ValtePrimaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    color = ValteMutedText,
                    maxLines = 1,
                    softWrap = false
                )
            }
            HorizontalDivider(color = ValteDivider, thickness = 1.dp)
            content()
        }
    }
}

@Composable
private fun StatementTableColumnHeader(
    col1: String,
    col2: String,
    col3: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .background(StatementSubHeaderBg)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = col1,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.5.sp,
            color = ValteSecondaryText,
            modifier = Modifier.weight(COL_DENOM_WEIGHT),
            maxLines = 1
        )
        Text(
            text = col2,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.5.sp,
            color = ValteSecondaryText,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(COL_QTY_WEIGHT),
            maxLines = 1
        )
        Text(
            text = col3,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.5.sp,
            color = ValteSecondaryText,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(COL_AMOUNT_WEIGHT),
            maxLines = 1
        )
    }
    HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)
}

@Composable
private fun StatementGroupDividerRow(
    label: String,
    subtotalMinor: Long
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
            .background(StatementGroupTint)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.5.sp,
            letterSpacing = 0.7.sp,
            color = ValtePrimaryPurple,
            maxLines = 1
        )
        Text(
            text = "ETB ${EtbFormatter.format(subtotalMinor, includeCurrency = false)}",
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            color = ValtePrimaryPurple.copy(alpha = 0.85f),
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1
        )
    }
    HorizontalDivider(color = StatementGroupBorder, thickness = 0.75.dp)
}

@Composable
private fun StatementDenomRow(
    label: String,
    quantity: Long,
    amountMinor: Long,
    onClick: () -> Unit
) {
    val active = amountMinor > 0L
    val formattedAmt = EtbFormatter.format(amountMinor, includeCurrency = false)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 32.dp)
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = ValtePrimaryPurple.copy(alpha = 0.08f)),
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = ValteSansFamily,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = 12.5.sp,
            color = if (active) ValtePrimaryText else ValteSecondaryText,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            modifier = Modifier.weight(COL_DENOM_WEIGHT)
        )
        Text(
            text = if (quantity > 0L) formatWholeCount(quantity) else "—",
            fontFamily = ValteSansFamily,
            fontWeight = if (quantity > 0L) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = 12.5.sp,
            color = if (quantity > 0L) ValtePrimaryText else ValteMutedText,
            textAlign = TextAlign.Center,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            modifier = Modifier.weight(COL_QTY_WEIGHT)
        )
        Text(
            text = formattedAmt,
            fontFamily = ValteSansFamily,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = statementAmountSize(formattedAmt, baseSp = 12.5f),
            color = if (active) ValtePrimaryText else ValteMutedText,
            textAlign = TextAlign.End,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(COL_AMOUNT_WEIGHT)
        )
    }
}

@Composable
private fun StatementSubtotalRow(
    label: String,
    minorUnits: Long,
    testTag: String,
    onClick: () -> Unit
) {
    val formatted = EtbFormatter.format(minorUnits, includeCurrency = false)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 36.dp)
            .background(StatementSubHeaderBg)
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = ValtePrimaryPurple.copy(alpha = 0.09f)),
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 7.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
            color = ValtePrimaryText,
            maxLines = 1
        )
        Text(
            text = "ETB $formatted",
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.Bold,
            fontSize = statementAmountSize(formatted, baseSp = 13f),
            color = ValtePrimaryText,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun StatementLedgerRow(
    label: String,
    minorUnits: Long,
    amountColor: Color,
    testTag: String,
    backgroundColor: Color = ValteSurface,
    bold: Boolean = false,
    signed: Boolean = false,
    onClick: () -> Unit
) {
    val formatted = if (signed) {
        EtbFormatter.formatSigned(minorUnits, includeCurrency = true)
    } else {
        EtbFormatter.format(minorUnits, includeCurrency = true)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 38.dp)
            .background(backgroundColor)
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = ValtePrimaryPurple.copy(alpha = 0.09f)),
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = ValteSansFamily,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            fontSize = 12.5.sp,
            color = if (bold) ValtePrimaryPurple else ValteSecondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false).padding(end = 10.dp)
        )
        Text(
            text = formatted,
            fontFamily = ValteSansFamily,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            fontSize = statementAmountSize(formatted, baseSp = if (bold) 13.5f else 13f),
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
        else -> BorderStroke(1.dp, StatementGroupBorder)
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
 * Cash Book Preview modal sheet opened from Daily Calculation or Cash Counting.
 * Reuses the clean full-width banking statement layout with sticky header and action bar.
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
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ValteSurface)
                .navigationBarsPadding()
        ) {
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 6.dp),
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

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                CashBookPreviewCard(
                    state = state,
                    onFeedback = onFeedback,
                    showCardHeader = false,
                    showDifferenceRow = true,
                    showActionButtons = false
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
