package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.ui.theme.ValtePrimaryPurple
import com.example.ui.theme.ValtePrimaryText
import com.example.ui.theme.ValteSecondaryText
import com.example.ui.theme.ValteSuccessContainer
import com.example.ui.theme.ValteSuccessGreen

private val ReconciliationCanvas = Color(0xFFF7F5FC)
private val ReconciliationBorder = Color(0xFFE6E1F4)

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
            .background(ReconciliationCanvas)
    ) {
        ValteSoftBottomWave(modifier = Modifier.align(Alignment.BottomCenter))

        Column(modifier = Modifier.fillMaxSize()) {
            ValteCurvedHeader(
                title = "Reconciliation",
                onBack = onBack,
                bottomColor = ReconciliationCanvas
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
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Status icon medallion with concentric glowing orbital rings
                    Box(
                        modifier = Modifier.size(132.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            drawCircle(
                                color = statusColor.copy(alpha = 0.08f),
                                radius = size.minDimension * 0.48f,
                                center = Offset(cx, cy)
                            )
                            drawCircle(
                                color = statusColor.copy(alpha = 0.16f),
                                radius = size.minDimension * 0.40f,
                                center = Offset(cx, cy),
                                style = Stroke(width = 1.4.dp.toPx())
                            )
                            drawCircle(
                                color = statusColor.copy(alpha = 0.14f),
                                radius = size.minDimension * 0.48f,
                                center = Offset(cx, cy),
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .shadow(
                                    elevation = 14.dp,
                                    shape = CircleShape,
                                    ambientColor = statusColor.copy(alpha = 0.32f),
                                    spotColor = statusColor.copy(alpha = 0.36f)
                                )
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = if (balanced) {
                                            listOf(Color(0xFF18B89A), Color(0xFF11A589))
                                        } else {
                                            listOf(Color(0xFFE65B62), Color(0xFFD6454D))
                                        }
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (balanced) Icons.Rounded.Check else Icons.Rounded.Close,
                                contentDescription = if (balanced) "Balanced" else "Unbalanced",
                                tint = Color.White,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = stringResource(
                            if (balanced) R.string.status_balanced else R.string.status_unbalanced
                        ),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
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

                    Spacer(modifier = Modifier.height(20.dp))

                    // Elevated White Ledger Formula Card with tinted Difference footer band
                    val cardShape = RoundedCornerShape(22.dp)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = 14.dp,
                                shape = cardShape,
                                ambientColor = ValtePrimaryPurple.copy(alpha = 0.06f),
                                spotColor = ValtePrimaryPurple.copy(alpha = 0.10f)
                            ),
                        shape = cardShape,
                        color = Color.White,
                        border = BorderStroke(1.dp, ReconciliationBorder)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .background(statusColor)
                            )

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
                            }

                            // Highlighted Difference footer strip
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(statusContainer)
                                    .padding(horizontal = 20.dp, vertical = 14.dp)
                            ) {
                                ReconciliationRow(
                                    label = stringResource(R.string.label_difference),
                                    value = EtbFormatter.formatSigned(state.differenceMinor, includeCurrency = true),
                                    valueColor = statusColor,
                                    bold = true,
                                    valueTag = "reconciliation_difference_text"
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Compact status & branch metadata pill
                    Surface(
                        shape = RoundedCornerShape(percent = 50),
                        color = if (state.isCurrentDateFinalized) ValteSuccessContainer else Color.White,
                        border = BorderStroke(
                            1.dp,
                            if (state.isCurrentDateFinalized) ValteSuccessGreen.copy(alpha = 0.25f)
                            else ReconciliationBorder
                        )
                    ) {
                        Text(
                            text = "${state.branchName} · ${DateUtils.formatDisplayDate(state.workingDate)} · ${
                                if (state.isCurrentDateFinalized) "FINALIZED" else "DRAFT"
                            }",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (state.isCurrentDateFinalized) ValteSuccessGreen else statusColor,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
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
