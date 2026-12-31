package com.example.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.R
import com.example.domain.DateUtils
import com.example.domain.EtbFormatter
import com.example.ui.ValteUiState
import com.example.ui.components.CashBookPreviewSheet
import com.example.ui.components.SmoothEtbText
import com.example.ui.components.ValteCurvedHeader
import com.example.ui.components.copyCashBookSlip
import com.example.ui.components.shareCashBookSlip
import com.example.ui.theme.ValteBackground
import com.example.ui.theme.ValteDivider
import com.example.ui.theme.ValteErrorContainer
import com.example.ui.theme.ValteErrorRed
import com.example.ui.theme.ValteLavenderBorder
import com.example.ui.theme.ValteMutedText
import com.example.ui.theme.ValtePrimaryPurple
import com.example.ui.theme.ValtePrimaryText
import com.example.ui.theme.ValteSansFamily
import com.example.ui.theme.ValteSecondaryText
import com.example.ui.theme.ValteSuccessContainer
import com.example.ui.theme.ValteSuccessGreen
import com.example.ui.theme.ValteSurface
import kotlinx.coroutines.delay

private val DraftBadgeBg = Color(0xFFF1F2F6)
private val DraftBadgeText = Color(0xFF4B5162)

/**
 * Simple single-screen banking reconciliation view.
 * Shows only the essential figures on one screen:
 * - Status + Expected Cash Balance vs Physical Cash Balance vs Difference
 * - Compact Cash Summary (Bundle Cash, Petty Cash, Prev / DR / CR)
 * - One-tap "Full Breakdown" sheet for every individual denomination row
 * - Fixed bottom bar with Copy All, Share, History, and primary decision buttons
 */
@Composable
fun ReconciliationScreen(
    state: ValteUiState,
    onBack: () -> Unit,
    onSaveDraft: () -> Unit,
    onFinalize: () -> Unit,
    onFinalizeUnbalanced: () -> Unit,
    onFinish: () -> Unit,
    onStartNextDay: () -> Unit,
    onOpenHistory: () -> Unit,
    onFeedback: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevLight = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            if (prevLight != null) {
                controller.isAppearanceLightStatusBars = prevLight
            }
        }
    }

    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val balanced = state.isBalanced
    val statusColor = if (balanced) ValteSuccessGreen else ValteErrorRed
    val statusBg = if (balanced) ValteSuccessContainer else ValteErrorContainer
    val displayDate = remember(state.workingDate) { DateUtils.formatDisplayDate(state.workingDate) }

    var justCopiedAll by remember { mutableStateOf(false) }
    var showUnbalancedWarning by remember { mutableStateOf(false) }
    var showBreakdownSheet by remember { mutableStateOf(false) }
    LaunchedEffect(justCopiedAll) {
        if (justCopiedAll) {
            delay(1800L)
            justCopiedAll = false
        }
    }

    val copyFigure: (String, Long, Boolean) -> Unit = { label, minor, signed ->
        val plain = if (signed) {
            EtbFormatter.formatSigned(minor, includeCurrency = false)
        } else {
            EtbFormatter.format(minor, includeCurrency = false)
        }
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, plain))
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onFeedback("Copied $label: $plain")
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ValteBackground)
    ) {
        ValteCurvedHeader(
            title = "Reconciliation",
            subtitle = "${state.branchName} · $displayDate",
            onBack = onBack,
            bottomColor = ValteBackground
        )

        // Single-screen body (verticalScroll is only a safety net for ultra-small windows / large fonts)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                // 1. Verdict & Comparison Card (Expected vs Physical vs Difference)
                ReconciliationComparisonCard(
                    balanced = balanced,
                    isFinalized = state.isCurrentDateFinalized,
                    expectedCashMinor = state.calculatedBalanceMinor,
                    physicalCashMinor = state.physicalCashMinor,
                    differenceMinor = state.differenceMinor,
                    statusColor = statusColor,
                    statusBg = statusBg,
                    onCopyFigure = copyFigure
                )

                // 2. Compact Totals Card (Bundle, Petty, Cash Book DR/CR) — no long scrolling list
                CompactReconciliationSummaryCard(
                    previousMinor = state.previousEndingBalanceMinor,
                    debitMinor = state.debitMinor,
                    creditMinor = state.creditMinor,
                    bundleTotalMinor = state.totalBundleCashMinor,
                    pettyTotalMinor = state.totalPettyCashMinor,
                    onCopyFigure = copyFigure,
                    onOpenBreakdown = { showBreakdownSheet = true }
                )
            }
        }

        // Fixed Bottom Action Bar — always accessible without scrolling
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = ValteSurface,
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HorizontalDivider(color = ValteDivider, thickness = 1.dp)

                // Utility row: Copy All | Share | History
                Row(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CompactFooterAction(
                        icon = if (justCopiedAll) Icons.Rounded.Check else Icons.Outlined.ContentCopy,
                        label = if (justCopiedAll) "Copied" else "Copy All",
                        tint = if (justCopiedAll) ValteSuccessGreen else ValtePrimaryPurple,
                        testTag = "preview_copy_all_button",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            copyCashBookSlip(context, state, onFeedback)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            justCopiedAll = true
                        }
                    )
                    CompactFooterAction(
                        icon = Icons.Outlined.Share,
                        label = "Share",
                        tint = ValtePrimaryText,
                        testTag = "preview_share_button",
                        modifier = Modifier.weight(1f),
                        onClick = { shareCashBookSlip(context, state) }
                    )
                    CompactFooterAction(
                        icon = Icons.Outlined.History,
                        label = "History",
                        tint = ValtePrimaryText,
                        testTag = "reconciliation_history_button",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenHistory
                    )
                }

                HorizontalDivider(color = ValteDivider.copy(alpha = 0.7f), thickness = 0.75.dp)

                // Primary decision row
                Row(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.isCurrentDateFinalized) {
                        OutlinedButton(
                            onClick = onStartNextDay,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ValteLavenderBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ValteSurface,
                                contentColor = ValtePrimaryText
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("reconciliation_next_day_button")
                        ) {
                            Text(
                                text = "Next Day",
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = onFinish,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ValtePrimaryPurple,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("reconciliation_finish_button")
                        ) {
                            Text(
                                text = stringResource(R.string.action_finish),
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    } else if (balanced) {
                        OutlinedButton(
                            onClick = onSaveDraft,
                            enabled = !state.isBusy,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ValteLavenderBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ValteSurface,
                                contentColor = ValtePrimaryText
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("reconciliation_save_draft_button")
                        ) {
                            Text(
                                text = if (state.isBusy) "Saving..." else "Save Draft",
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Button(
                            onClick = onFinalize,
                            enabled = !state.isBusy,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ValtePrimaryPurple,
                                contentColor = Color.White,
                                disabledContainerColor = ValteMutedText.copy(alpha = 0.25f),
                                disabledContentColor = ValteMutedText
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("reconciliation_finalize_button")
                        ) {
                            Text(
                                text = if (state.isBusy) "Finalizing..." else "Finalize Day",
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = onBack,
                            enabled = !state.isBusy,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ValteLavenderBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ValteSurface,
                                contentColor = ValtePrimaryText
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("reconciliation_continue_button")
                        ) {
                            Text(
                                text = "Continue",
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Button(
                            onClick = { showUnbalancedWarning = true },
                            enabled = !state.isBusy,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ValteErrorRed,
                                contentColor = Color.White,
                                disabledContainerColor = ValteMutedText.copy(alpha = 0.25f),
                                disabledContentColor = ValteMutedText
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("reconciliation_close_save_button")
                        ) {
                            Text(
                                text = if (state.isBusy) "Saving..." else "Close & Save",
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBreakdownSheet) {
        CashBookPreviewSheet(
            state = state,
            onDismiss = { showBreakdownSheet = false },
            onFeedback = onFeedback
        )
    }

    if (showUnbalancedWarning) {
        UnbalancedCloseConfirmDialog(
            physicalCashMinor = state.physicalCashMinor,
            calculatedBalanceMinor = state.calculatedBalanceMinor,
            differenceMinor = state.differenceMinor,
            onContinue = { showUnbalancedWarning = false },
            onConfirmCloseAndSave = {
                showUnbalancedWarning = false
                onFinalizeUnbalanced()
            }
        )
    }
}

@Composable
private fun CompactReconciliationSummaryCard(
    previousMinor: Long,
    debitMinor: Long,
    creditMinor: Long,
    bundleTotalMinor: Long,
    pettyTotalMinor: Long,
    onCopyFigure: (label: String, minor: Long, signed: Boolean) -> Unit,
    onOpenBreakdown: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = ValteSurface,
        border = BorderStroke(1.dp, ValteLavenderBorder),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Cash Book compact rows
            SummaryAmountRow(
                label = "Previous Ending Balance",
                minorUnits = previousMinor,
                valueColor = ValtePrimaryText,
                onClick = { onCopyFigure("Previous Ending Balance", previousMinor, false) }
            )
            HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryHalfCell(
                    label = "DR (+ Debit)",
                    minorUnits = debitMinor,
                    valueColor = if (debitMinor > 0L) ValteSuccessGreen else ValteSecondaryText,
                    signed = debitMinor > 0L,
                    modifier = Modifier.weight(1f),
                    onClick = { onCopyFigure("DR", debitMinor, false) }
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(30.dp)
                        .background(ValteDivider)
                )
                SummaryHalfCell(
                    label = "CR (− Credit)",
                    minorUnits = -creditMinor,
                    valueColor = if (creditMinor > 0L) ValteErrorRed else ValteSecondaryText,
                    signed = creditMinor > 0L,
                    modifier = Modifier.weight(1f),
                    onClick = { onCopyFigure("CR", creditMinor, false) }
                )
            }

            HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)

            // Physical Cash breakdown totals
            SummaryAmountRow(
                label = "Bundle Cash",
                minorUnits = bundleTotalMinor,
                valueColor = ValtePrimaryText,
                onClick = { onCopyFigure("Bundle Cash", bundleTotalMinor, false) }
            )
            HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)
            SummaryAmountRow(
                label = "Petty Cash",
                minorUnits = pettyTotalMinor,
                valueColor = ValtePrimaryText,
                onClick = { onCopyFigure("Petty Cash", pettyTotalMinor, false) }
            )

            HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)

            // One-tap trigger for the full denomination-by-denomination breakdown sheet
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = ValtePrimaryPurple.copy(alpha = 0.1f)),
                        onClick = onOpenBreakdown
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("reconciliation_full_breakdown_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                        contentDescription = null,
                        tint = ValtePrimaryPurple,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "View full denomination breakdown",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = ValtePrimaryPurple
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open full breakdown",
                    tint = ValtePrimaryPurple,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun SummaryAmountRow(
    label: String,
    minorUnits: Long,
    valueColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = ValtePrimaryPurple.copy(alpha = 0.08f)),
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            color = ValteSecondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false).padding(end = 10.dp)
        )
        Text(
            text = EtbFormatter.format(minorUnits, includeCurrency = true),
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            color = valueColor,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun SummaryHalfCell(
    label: String,
    minorUnits: Long,
    valueColor: Color,
    signed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = ValtePrimaryPurple.copy(alpha = 0.08f)),
                onClick = onClick
            )
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = label,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            color = ValteMutedText,
            maxLines = 1
        )
        Text(
            text = if (signed) {
                EtbFormatter.formatSigned(minorUnits, includeCurrency = false)
            } else {
                EtbFormatter.format(minorUnits, includeCurrency = false)
            },
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            color = valueColor,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun ReconciliationComparisonCard(
    balanced: Boolean,
    isFinalized: Boolean,
    expectedCashMinor: Long,
    physicalCashMinor: Long,
    differenceMinor: Long,
    statusColor: Color,
    statusBg: Color,
    onCopyFigure: (label: String, minor: Long, signed: Boolean) -> Unit
) {
    val workflowLabel = when {
        isFinalized && !balanced -> "CLOSED · UNBALANCED"
        isFinalized -> "FINALIZED"
        else -> "DRAFT"
    }
    val workflowBg = when {
        isFinalized && !balanced -> ValteErrorContainer
        isFinalized -> ValteSuccessContainer
        else -> DraftBadgeBg
    }
    val workflowText = when {
        isFinalized && !balanced -> ValteErrorRed
        isFinalized -> ValteSuccessGreen
        else -> DraftBadgeText
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = ValteSurface,
        border = BorderStroke(1.dp, ValteLavenderBorder),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Subtle 3dp semantic top accent rule
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(statusColor)
            )

            // Status pills row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = statusBg
                ) {
                    Text(
                        text = stringResource(
                            if (balanced) R.string.status_balanced else R.string.status_unbalanced
                        ),
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.6.sp,
                        color = statusColor,
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("reconciliation_status_text")
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = workflowBg
                ) {
                    Text(
                        text = workflowLabel,
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.5.sp,
                        letterSpacing = 0.4.sp,
                        color = workflowText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)

            // 1. Expected Cash Balance
            ComparisonFigureRow(
                label = "Expected Cash Balance",
                caption = "Cash book ending",
                minorUnits = expectedCashMinor,
                valueColor = ValtePrimaryText,
                onClick = { onCopyFigure("Expected Cash Balance", expectedCashMinor, false) }
            )

            HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)

            // 2. Physical Cash Balance
            ComparisonFigureRow(
                label = "Physical Cash Balance",
                caption = "Bundle + Petty",
                minorUnits = physicalCashMinor,
                valueColor = ValtePrimaryText,
                onClick = { onCopyFigure("Physical Cash Balance", physicalCashMinor, false) }
            )

            HorizontalDivider(color = statusColor.copy(alpha = 0.25f), thickness = 1.dp)

            // 3. Difference (prominent comparison outcome)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(statusBg)
                    .clickable(
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = statusColor.copy(alpha = 0.14f))
                    ) {
                        onCopyFigure("Difference", differenceMinor, true)
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.padding(end = 8.dp)) {
                    Text(
                        text = "Difference",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = statusColor
                    )
                    Text(
                        text = when {
                            balanced -> "Exact match"
                            differenceMinor > 0L -> "Physical cash exceeds expected"
                            else -> "Physical cash is below expected"
                        },
                        fontFamily = ValteSansFamily,
                        fontSize = 10.5.sp,
                        color = statusColor.copy(alpha = 0.82f)
                    )
                }

                val diffStr = EtbFormatter.formatSigned(differenceMinor, includeCurrency = false)
                val diffSp = when {
                    diffStr.length >= 14 -> 15.sp
                    diffStr.length >= 11 -> 17.sp
                    else -> 19.sp
                }
                SmoothEtbText(
                    minorUnits = differenceMinor,
                    fontSize = diffSp,
                    amountColor = statusColor,
                    currencyColor = statusColor.copy(alpha = 0.82f),
                    fontWeight = FontWeight.Bold,
                    signed = true,
                    animate = false,
                    modifier = Modifier.testTag("reconciliation_difference_text")
                )
            }
        }
    }
}

@Composable
private fun ComparisonFigureRow(
    label: String,
    caption: String,
    minorUnits: Long,
    valueColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = ValtePrimaryPurple.copy(alpha = 0.08f)),
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = label,
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = ValtePrimaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = caption,
                fontFamily = ValteSansFamily,
                fontSize = 10.5.sp,
                color = ValteMutedText,
                maxLines = 1
            )
        }
        Text(
            text = EtbFormatter.format(minorUnits, includeCurrency = true),
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.5.sp,
            color = valueColor,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun CompactFooterAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = ValtePrimaryPurple.copy(alpha = 0.1f)),
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            color = tint,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun UnbalancedCloseConfirmDialog(
    physicalCashMinor: Long,
    calculatedBalanceMinor: Long,
    differenceMinor: Long,
    onContinue: () -> Unit,
    onConfirmCloseAndSave: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onContinue,
        containerColor = ValteSurface,
        shape = RoundedCornerShape(16.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(ValteErrorContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = "Warning",
                    tint = ValteErrorRed,
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        title = {
            Text(
                text = "Cash is unbalanced",
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = ValtePrimaryText
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Do you want to continue checking, or confirm closing and saving this daily calculation with a difference? Saved history cannot be deleted.",
                    fontFamily = ValteSansFamily,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = ValteSecondaryText
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = ValteBackground,
                    border = BorderStroke(1.dp, ValteLavenderBorder)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        WarningFigureRow(
                            label = "Expected Cash",
                            minorUnits = calculatedBalanceMinor,
                            valueColor = ValtePrimaryText
                        )
                        HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)
                        WarningFigureRow(
                            label = "Physical Cash",
                            minorUnits = physicalCashMinor,
                            valueColor = ValtePrimaryText
                        )
                        HorizontalDivider(color = ValteErrorRed.copy(alpha = 0.22f), thickness = 1.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ValteErrorContainer)
                        ) {
                            WarningFigureRow(
                                label = "Difference",
                                minorUnits = differenceMinor,
                                valueColor = ValteErrorRed,
                                signed = true,
                                bold = true
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onContinue,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("unbalanced_dialog_continue_button")
            ) {
                Text(
                    text = "Continue",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = ValtePrimaryPurple
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmCloseAndSave,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ValteErrorRed,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("unbalanced_dialog_confirm_button")
            ) {
                Text(
                    text = "Close & Save",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    )
}

@Composable
private fun WarningFigureRow(
    label: String,
    minorUnits: Long,
    valueColor: Color,
    signed: Boolean = false,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = ValteSansFamily,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            fontSize = 12.5.sp,
            color = if (bold) valueColor else ValteSecondaryText
        )
        SmoothEtbText(
            minorUnits = minorUnits,
            fontSize = if (bold) 14.sp else 13.sp,
            amountColor = valueColor,
            currencyColor = valueColor.copy(alpha = 0.78f),
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            signed = signed,
            animate = false
        )
    }
}
