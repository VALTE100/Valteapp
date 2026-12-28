package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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

/**
 * Generates a clean, cash-book-ready plain-text summary containing
 * Bundle Cash, Petty Cash, Total Physical Cash, Opening, DR, CR,
 * Calculated Ending Balance, Difference, and optional non-zero denominations.
 */
fun formatCashBookSlip(
    state: ValteUiState,
    includeDenominations: Boolean = true
): String {
    val dateLabel = DateUtils.formatDisplayDate(state.workingDate)
    val status = if (state.isBalanced) "BALANCED" else "UNBALANCED"
    val sb = StringBuilder()

    sb.appendLine("VALTE — Cash Book Summary")
    sb.appendLine("${state.branchName} · $dateLabel")
    sb.appendLine("Status: $status")
    sb.appendLine("--------------------------------")
    sb.appendLine("Bundle Cash:        ETB ${EtbFormatter.format(state.totalBundleCashMinor, includeCurrency = false)}")
    sb.appendLine("Petty Cash:         ETB ${EtbFormatter.format(state.totalPettyCashMinor, includeCurrency = false)}")
    sb.appendLine("Total Cash:         ETB ${EtbFormatter.format(state.physicalCashMinor, includeCurrency = false)}")
    sb.appendLine("--------------------------------")
    sb.appendLine("Opening Balance:    ETB ${EtbFormatter.format(state.previousEndingBalanceMinor, includeCurrency = false)}")
    sb.appendLine("DR (+ Debit):       ETB ${EtbFormatter.format(state.debitMinor, includeCurrency = false)}")
    sb.appendLine("CR (- Credit):      ETB ${EtbFormatter.format(state.creditMinor, includeCurrency = false)}")
    sb.appendLine("Calculated Ending:  ETB ${EtbFormatter.format(state.calculatedBalanceMinor, includeCurrency = false)}")
    sb.appendLine("--------------------------------")
    sb.appendLine("Difference:         ETB ${EtbFormatter.formatSigned(state.differenceMinor, includeCurrency = false)}")

    if (includeDenominations) {
        val nonZeroBundles = BUNDLE_DENOMINATIONS.filter { (state.bundleCounts[it.minorValue] ?: 0L) > 0L }
        val nonZeroPetty = PETTY_DENOMINATIONS.filter { (state.pettyCounts[it.minorValue] ?: 0L) > 0L }
        if (nonZeroBundles.isNotEmpty() || nonZeroPetty.isNotEmpty()) {
            sb.appendLine()
            if (nonZeroBundles.isNotEmpty()) {
                sb.appendLine("BUNDLE BREAKDOWN")
                nonZeroBundles.forEach { denom ->
                    val qty = state.bundleCounts[denom.minorValue] ?: 0L
                    val amt = CashCalculator.bundleTotalMinor(denom.minorValue, qty)
                    sb.appendLine("  ${denom.label} x $qty = ${EtbFormatter.format(amt, includeCurrency = false)}")
                }
            }
            if (nonZeroPetty.isNotEmpty()) {
                sb.appendLine("PETTY BREAKDOWN")
                nonZeroPetty.forEach { denom ->
                    val qty = state.pettyCounts[denom.minorValue] ?: 0L
                    val amt = CashCalculator.pettyRowTotalMinor(denom.minorValue, qty)
                    sb.appendLine("  ${denom.label} x $qty = ${EtbFormatter.format(amt, includeCurrency = false)}")
                }
            }
        }
    }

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
 * High-clarity Cash Book Preview card tailored for fast copying into a branch cash book.
 * Displays Bundle, Petty, Total Cash, Opening Balance, DR, CR, Calculated Ending, and Difference.
 * Tapping any row copies that exact numeric figure; bottom buttons copy or share the full slip.
 */
@Composable
fun CashBookPreviewCard(
    state: ValteUiState,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
    initialExpanded: Boolean = false
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val balanced = state.isBalanced
    val statusColor = if (balanced) ValteSuccessGreen else ValteErrorRed
    val statusBg = if (balanced) ValteSuccessContainer else ValteErrorContainer
    val displayDate = remember(state.workingDate) { DateUtils.formatDisplayDate(state.workingDate) }

    var showDenominations by remember { mutableStateOf(initialExpanded) }
    var justCopiedAll by remember { mutableStateOf(false) }

    LaunchedEffect(justCopiedAll) {
        if (justCopiedAll) {
            delay(1800L)
            justCopiedAll = false
        }
    }

    val nonZeroBundles = remember(state.bundleCounts) {
        BUNDLE_DENOMINATIONS.filter { (state.bundleCounts[it.minorValue] ?: 0L) > 0L }
    }
    val nonZeroPetty = remember(state.pettyCounts) {
        PETTY_DENOMINATIONS.filter { (state.pettyCounts[it.minorValue] ?: 0L) > 0L }
    }
    val hasDenominations = nonZeroBundles.isNotEmpty() || nonZeroPetty.isNotEmpty()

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
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(220, easing = ValteEaseOut)),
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
                            imageVector = Icons.Outlined.ReceiptLong,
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

            // Tip strip for fast copying
            Text(
                text = "Tap any row to copy its number into your cash book.",
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 11.5.sp,
                color = ValteSecondaryText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 4.dp)
            )

            // Section 1: Physical Cash Breakdown (Bundle + Petty = Total)
            PreviewSectionLabel("PHYSICAL CASH")

            PreviewCopyRow(
                label = "Bundle Cash",
                minorUnits = state.totalBundleCashMinor,
                amountColor = ValtePrimaryText,
                onClick = { copySingleRow("Bundle Cash", state.totalBundleCashMinor, false) },
                testTag = "preview_bundle_cash_row"
            )
            PreviewCopyRow(
                label = "Petty Cash",
                minorUnits = state.totalPettyCashMinor,
                amountColor = ValtePrimaryText,
                onClick = { copySingleRow("Petty Cash", state.totalPettyCashMinor, false) },
                testTag = "preview_petty_cash_row"
            )
            PreviewCopyRow(
                label = "Total Cash",
                minorUnits = state.physicalCashMinor,
                amountColor = ValtePrimaryText,
                highlightBg = Color(0xFFF4F3FA),
                bold = true,
                onClick = { copySingleRow("Total Cash", state.physicalCashMinor, false) },
                testTag = "preview_total_cash_row"
            )

            HorizontalDivider(color = ValteDivider, thickness = 1.dp)

            // Section 2: Cash Book Ledger (Opening + DR - CR = Calculated Ending)
            PreviewSectionLabel("CASH BOOK ENTRY")

            PreviewCopyRow(
                label = "Opening Balance",
                minorUnits = state.previousEndingBalanceMinor,
                amountColor = ValtePrimaryText,
                onClick = { copySingleRow("Opening Balance", state.previousEndingBalanceMinor, false) },
                testTag = "preview_opening_row"
            )
            PreviewCopyRow(
                label = "DR  (+ Debit)",
                minorUnits = state.debitMinor,
                amountColor = if (state.debitMinor > 0L) ValteSuccessGreen else ValteSecondaryText,
                signed = state.debitMinor > 0L,
                onClick = { copySingleRow("DR", state.debitMinor, false) },
                testTag = "preview_dr_row"
            )
            PreviewCopyRow(
                label = "CR  (- Credit)",
                minorUnits = -state.creditMinor,
                amountColor = if (state.creditMinor > 0L) ValteErrorRed else ValteSecondaryText,
                signed = state.creditMinor > 0L,
                onClick = { copySingleRow("CR", state.creditMinor, false) },
                testTag = "preview_cr_row"
            )
            PreviewCopyRow(
                label = "Calculated Ending",
                minorUnits = state.calculatedBalanceMinor,
                amountColor = ValtePrimaryPurple,
                highlightBg = ValteLavenderSurface,
                bold = true,
                onClick = { copySingleRow("Calculated Ending", state.calculatedBalanceMinor, false) },
                testTag = "preview_calculated_ending_row"
            )

            // Section 3: Difference Band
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
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("preview_difference_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Difference",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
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
                        tint = statusColor.copy(alpha = 0.72f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            // Expandable Denomination Breakdown
            if (hasDenominations) {
                HorizontalDivider(color = ValteDivider, thickness = 1.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(
                            role = Role.Button,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = ValtePrimaryPurple.copy(alpha = 0.10f))
                        ) { showDenominations = !showDenominations }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("preview_toggle_denominations"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (showDenominations) "Hide denomination counts" else "Show denomination counts",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = ValtePrimaryPurple
                    )
                    Icon(
                        imageVector = if (showDenominations) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = ValtePrimaryPurple,
                        modifier = Modifier.size(20.dp)
                    )
                }

                AnimatedVisibility(
                    visible = showDenominations,
                    enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFFAFAFD))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (nonZeroBundles.isNotEmpty()) {
                            Text(
                                text = "BUNDLES",
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                letterSpacing = 0.7.sp,
                                color = ValteSecondaryText
                            )
                            nonZeroBundles.forEach { denom ->
                                val qty = state.bundleCounts[denom.minorValue] ?: 0L
                                val total = CashCalculator.bundleTotalMinor(denom.minorValue, qty)
                                DenomPreviewLine(
                                    label = denom.label,
                                    qty = qty,
                                    amountMinor = total
                                )
                            }
                        }
                        if (nonZeroBundles.isNotEmpty() && nonZeroPetty.isNotEmpty()) {
                            HorizontalDivider(
                                color = ValteDivider,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                        if (nonZeroPetty.isNotEmpty()) {
                            Text(
                                text = "PETTY",
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                letterSpacing = 0.7.sp,
                                color = ValteSecondaryText
                            )
                            nonZeroPetty.forEach { denom ->
                                val qty = state.pettyCounts[denom.minorValue] ?: 0L
                                val total = CashCalculator.pettyRowTotalMinor(denom.minorValue, qty)
                                DenomPreviewLine(
                                    label = denom.label,
                                    qty = qty,
                                    amountMinor = total
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = ValteDivider, thickness = 1.dp)

            // Action row: Copy All & Share
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(
                            role = Role.Button,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = ValtePrimaryPurple)
                        ) {
                            val slip = formatCashBookSlip(state, includeDenominations = true)
                            copyToClipboard(context, "VALTE Cash Book Summary", slip)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            justCopiedAll = true
                            onFeedback("Copied full cash book summary")
                        }
                        .testTag("preview_copy_all_button"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (justCopiedAll) ValteSuccessContainer else ValteLavenderSurface,
                    border = BorderStroke(
                        1.dp,
                        if (justCopiedAll) ValteSuccessGreen.copy(alpha = 0.35f)
                        else ValtePrimaryPurple.copy(alpha = 0.16f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (justCopiedAll) Icons.Rounded.Check else Icons.Outlined.ContentCopy,
                            contentDescription = null,
                            tint = if (justCopiedAll) ValteSuccessGreen else ValtePrimaryPurple,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (justCopiedAll) "Copied!" else "Copy All",
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = if (justCopiedAll) ValteSuccessGreen else ValtePrimaryPurple,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(
                            role = Role.Button,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = ValtePrimaryPurple)
                        ) {
                            val slip = formatCashBookSlip(state, includeDenominations = true)
                            sharePlainText(
                                context = context,
                                text = slip,
                                title = "VALTE Cash Book - $displayDate"
                            )
                        }
                        .testTag("preview_share_button"),
                    shape = RoundedCornerShape(12.dp),
                    color = ValteSurface,
                    border = BorderStroke(1.dp, ValteLavenderBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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
    }
}

@Composable
private fun PreviewSectionLabel(text: String) {
    Text(
        text = text,
        fontFamily = ValteSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 10.5.sp,
        letterSpacing = 0.8.sp,
        color = ValteSecondaryText,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 4.dp)
    )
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
            .padding(horizontal = 16.dp, vertical = 9.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = ValteSansFamily,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            fontSize = 13.5.sp,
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
private fun DenomPreviewLine(
    label: String,
    qty: Long,
    amountMinor: Long
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "$label  ×  $qty",
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.5.sp,
            color = ValtePrimaryText,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
        Text(
            text = EtbFormatter.format(amountMinor, includeCurrency = false),
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            color = ValteSecondaryText,
            style = TextStyle(fontFeatureSettings = "tnum"),
            textAlign = TextAlign.End
        )
    }
}

/**
 * Reusable bottom sheet displaying the complete Cash Book Preview
 * from Cash Counting or Daily Calculation screens without leaving the workflow.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CashBookPreviewSheet(
    state: ValteUiState,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFFF7F7FA),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            CashBookPreviewCard(
                state = state,
                onFeedback = onFeedback,
                initialExpanded = false
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
