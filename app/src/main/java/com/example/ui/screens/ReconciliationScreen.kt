package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.DateUtils
import com.example.domain.EtbFormatter
import com.example.ui.ValteUiState
import com.example.ui.components.ValteCurvedHeader
import com.example.ui.components.ValteGradientButton
import com.example.ui.components.ValteOutlinedButton
import com.example.ui.components.ValteSoftBottomWave
import com.example.ui.theme.ValteDivider
import com.example.ui.theme.ValteErrorContainer
import com.example.ui.theme.ValteErrorRed
import com.example.ui.theme.ValteLavenderBorder
import com.example.ui.theme.ValteLavenderSurface
import com.example.ui.theme.ValtePrimaryPurple
import com.example.ui.theme.ValtePrimaryText
import com.example.ui.theme.ValteSecondaryText
import com.example.ui.theme.ValteSuccessContainer
import com.example.ui.theme.ValteSuccessGreen

@Composable
fun ReconciliationScreen(
    state: ValteUiState,
    onBack: () -> Unit,
    onSaveDraft: () -> Unit,
    onFinalize: () -> Unit,
    onFinish: () -> Unit,
    onStartNextDay: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val balanced = state.isBalanced
    val statusColor = if (balanced) ValteSuccessGreen else ValteErrorRed
    val statusContainer = if (balanced) ValteSuccessContainer else ValteErrorContainer

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        ValteSoftBottomWave(modifier = Modifier.align(Alignment.BottomCenter))

        Column(modifier = Modifier.fillMaxSize()) {
            ValteCurvedHeader(
                title = "Reconciliation",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 500.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(10.dp))

                    // Status icon circle
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(statusColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (balanced) Icons.Rounded.Check else Icons.Rounded.Close,
                            contentDescription = if (balanced) "Balanced" else "Unbalanced",
                            tint = Color.White,
                            modifier = Modifier.size(44.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = stringResource(
                            if (balanced) R.string.status_balanced else R.string.status_unbalanced
                        ),
                        style = MaterialTheme.typography.headlineMedium,
                        color = statusColor,
                        modifier = Modifier.testTag("reconciliation_status_text")
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = when {
                            state.isCurrentDateFinalized ->
                                "Record finalized for ${DateUtils.formatDisplayDate(state.workingDate)}."
                            balanced -> "Your cash is balanced and ready to finalize."
                            else -> "Difference must be zero before finalizing. You may save a draft."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = ValteSecondaryText,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(26.dp))

                    // Full Formula Reconciliation Breakdown Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = ValteLavenderSurface,
                        border = BorderStroke(1.dp, ValteLavenderBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ReconciliationRow(
                                label = stringResource(R.string.label_previous_ending_balance),
                                value = EtbFormatter.format(state.previousEndingBalanceMinor),
                                valueColor = ValtePrimaryText
                            )
                            ReconciliationRow(
                                label = "+ Today's DR",
                                value = "+${EtbFormatter.format(state.debitMinor)}",
                                valueColor = ValteSuccessGreen
                            )
                            ReconciliationRow(
                                label = "- Today's CR",
                                value = "-${EtbFormatter.format(state.creditMinor)}",
                                valueColor = ValteSecondaryText
                            )
                            HorizontalDivider(color = ValteDivider, thickness = 1.dp)
                            ReconciliationRow(
                                label = stringResource(R.string.label_calculated_balance),
                                value = EtbFormatter.format(state.calculatedBalanceMinor),
                                valueColor = ValtePrimaryPurple,
                                bold = true
                            )
                            ReconciliationRow(
                                label = stringResource(R.string.label_physical_cash),
                                value = EtbFormatter.format(state.physicalCashMinor),
                                valueColor = ValtePrimaryText,
                                bold = true
                            )
                            HorizontalDivider(color = ValteDivider, thickness = 1.dp)
                            ReconciliationRow(
                                label = stringResource(R.string.label_difference),
                                value = EtbFormatter.formatSigned(state.differenceMinor, includeCurrency = true),
                                valueColor = statusColor,
                                bold = true,
                                valueTag = "reconciliation_difference_text"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Compact status & branch metadata row
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (state.isCurrentDateFinalized) ValteSuccessContainer else statusContainer
                    ) {
                        Text(
                            text = "${state.branchName} · ${DateUtils.formatDisplayDate(state.workingDate)} · ${
                                if (state.isCurrentDateFinalized) "FINALIZED" else "DRAFT"
                            }",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.isCurrentDateFinalized) ValteSuccessGreen else statusColor,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Saving updates daily history only. Your working counts stay saved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ValteSecondaryText,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (state.isCurrentDateFinalized) {
                        ValteGradientButton(
                            text = stringResource(R.string.action_finish),
                            onClick = onFinish,
                            testTag = "reconciliation_finish_button"
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        ValteOutlinedButton(
                            text = "Start Next Working Day",
                            onClick = onStartNextDay,
                            testTag = "reconciliation_next_day_button"
                        )
                    } else {
                        ValteGradientButton(
                            text = if (state.isBusy) "Finalizing..." else stringResource(R.string.action_finalize),
                            onClick = onFinalize,
                            enabled = balanced && !state.isBusy,
                            testTag = "reconciliation_finalize_button"
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        ValteOutlinedButton(
                            text = if (state.isBusy) "Saving..." else "Save to History",
                            onClick = onSaveDraft,
                            enabled = !state.isBusy,
                            testTag = "reconciliation_save_draft_button"
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    TextButton(
                        onClick = onOpenHistory,
                        modifier = Modifier.testTag("reconciliation_history_button")
                    ) {
                        Text(
                            text = "View Daily History",
                            style = MaterialTheme.typography.labelLarge,
                            color = ValtePrimaryPurple
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ReconciliationRow(
    label: String,
    value: String,
    valueColor: Color,
    bold: Boolean = false,
    valueTag: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = if (bold) ValtePrimaryText else ValteSecondaryText
        )
        Text(
            text = value,
            style = (if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge).copy(
                fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = valueColor,
            modifier = if (valueTag != null) Modifier.testTag(valueTag) else Modifier
        )
    }
}
