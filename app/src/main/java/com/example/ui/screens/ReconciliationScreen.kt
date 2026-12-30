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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.R
import com.example.domain.DateUtils
import com.example.domain.EtbFormatter
import com.example.ui.ValteUiState
import com.example.ui.components.CashBookActionButtons
import com.example.ui.components.CashBookPreviewCard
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

    // Keep white status bar icons over the solid #6D28D9 header.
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
    LaunchedEffect(justCopiedAll) {
        if (justCopiedAll) {
            delay(1800L)
            justCopiedAll = false
        }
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

        // Fits cleanly on a single standard phone window; verticalScroll acts only as a safety net
        // on very small split-screen heights or enlarged system font scales.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 540.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Compact Status + Difference Verdict Strip
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(
                            role = Role.Button,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = statusColor.copy(alpha = 0.14f))
                        ) {
                            val plainDiff = EtbFormatter.formatSigned(
                                state.differenceMinor,
                                includeCurrency = false
                            )
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Difference", plainDiff))
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onFeedback("Copied Difference: $plainDiff")
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = statusBg,
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.24f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(statusColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (balanced) Icons.Rounded.Check else Icons.Rounded.Close,
                                    contentDescription = if (balanced) "Balanced" else "Unbalanced",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = stringResource(
                                        if (balanced) R.string.status_balanced else R.string.status_unbalanced
                                    ),
                                    fontFamily = ValteSansFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = statusColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.testTag("reconciliation_status_text")
                                )
                                Text(
                                    text = when {
                                        state.isCurrentDateFinalized && !balanced -> "CLOSED · UNBALANCED"
                                        state.isCurrentDateFinalized -> "FINALIZED"
                                        else -> "DRAFT"
                                    },
                                    fontFamily = ValteSansFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.5.sp,
                                    color = statusColor.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Difference",
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.sp,
                                color = statusColor.copy(alpha = 0.8f),
                                maxLines = 1,
                                softWrap = false
                            )
                            val diffStr = EtbFormatter.formatSigned(
                                state.differenceMinor,
                                includeCurrency = false
                            )
                            val diffFontSp = when {
                                diffStr.length >= 14 -> 13.5.sp
                                diffStr.length >= 11 -> 15.sp
                                else -> 16.5.sp
                            }
                            SmoothEtbText(
                                minorUnits = state.differenceMinor,
                                fontSize = diffFontSp,
                                amountColor = statusColor,
                                currencyColor = statusColor.copy(alpha = 0.8f),
                                fontWeight = FontWeight.Bold,
                                signed = true,
                                modifier = Modifier.testTag("reconciliation_difference_text")
                            )
                        }
                    }
                }

                // 2. Single-window Cash Book Ledger (Bundle | Petty | DR/CR | Total Physical Cash)
                CashBookPreviewCard(
                    state = state,
                    onFeedback = onFeedback,
                    showCardHeader = true,
                    showDifferenceRow = false,
                    showActionButtons = false
                )

                // 3. Copy & Share Actions (tonal/outlined so Finalize stays the sole filled purple CTA)
                CashBookActionButtons(
                    justCopiedAll = justCopiedAll,
                    primaryCopy = false,
                    onCopyAll = {
                        copyCashBookSlip(context, state, onFeedback)
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        justCopiedAll = true
                    },
                    onShare = { shareCashBookSlip(context, state) }
                )

                // 4. Compact Primary Decision Row (Side-by-side to keep everything on one screen)
                Row(
                    modifier = Modifier.fillMaxWidth(),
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

                // 5. Quiet History Link
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TextButton(
                        onClick = onOpenHistory,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("reconciliation_history_button")
                    ) {
                        Text(
                            text = "View Daily History",
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = ValtePrimaryPurple
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
            }
        }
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
        shape = RoundedCornerShape(18.dp),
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
                            label = "Physical Cash",
                            minorUnits = physicalCashMinor,
                            valueColor = ValtePrimaryText
                        )
                        HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)
                        WarningFigureRow(
                            label = "Today Ending",
                            minorUnits = calculatedBalanceMinor,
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
