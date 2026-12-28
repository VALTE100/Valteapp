package com.example.ui.screens

import android.app.Activity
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.R
import com.example.domain.DateUtils
import com.example.ui.ValteUiState
import com.example.ui.components.CashBookPreviewCard
import com.example.ui.components.ValteCurvedHeader
import com.example.ui.components.ValteGradientButton
import com.example.ui.components.ValteOutlinedButton
import com.example.ui.theme.ValteBackground
import com.example.ui.theme.ValteErrorContainer
import com.example.ui.theme.ValteErrorRed
import com.example.ui.theme.ValtePrimaryPurple
import com.example.ui.theme.ValteSansFamily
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

    val balanced = state.isBalanced
    val statusColor = if (balanced) ValteSuccessGreen else ValteErrorRed
    val statusBg = if (balanced) ValteSuccessContainer else ValteErrorContainer
    val displayDate = remember(state.workingDate) { DateUtils.formatDisplayDate(state.workingDate) }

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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Compact, confident reconciliation status banner
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = statusBg,
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.24f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(statusColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (balanced) Icons.Rounded.Check else Icons.Rounded.Close,
                                contentDescription = if (balanced) "Balanced" else "Unbalanced",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(
                                    if (balanced) R.string.status_balanced else R.string.status_unbalanced
                                ),
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = statusColor,
                                modifier = Modifier.testTag("reconciliation_status_text")
                            )
                            Text(
                                text = when {
                                    state.isCurrentDateFinalized -> "Finalized for $displayDate."
                                    balanced -> "Physical cash matches calculated balance."
                                    else -> "Difference must be zero before finalizing."
                                },
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = statusColor.copy(alpha = 0.88f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(percent = 50),
                            color = Color.White.copy(alpha = 0.85f)
                        ) {
                            Text(
                                text = if (state.isCurrentDateFinalized) "FINAL" else "DRAFT",
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                letterSpacing = 0.5.sp,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // 2. Centerpiece Cash Book Preview Card (Bundle, Petty, Total Cash, DR, CR, Ending, Diff + Copy/Share)
                CashBookPreviewCard(
                    state = state,
                    onFeedback = onFeedback,
                    initialExpanded = false
                )

                Text(
                    text = "Saving updates daily history only. Your working counts stay saved.",
                    fontFamily = ValteSansFamily,
                    fontSize = 12.5.sp,
                    color = ValteSecondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                // 3. Actions
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.isCurrentDateFinalized) {
                        ValteGradientButton(
                            text = stringResource(R.string.action_finish),
                            onClick = onFinish,
                            testTag = "reconciliation_finish_button"
                        )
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
                        ValteOutlinedButton(
                            text = if (state.isBusy) "Saving..." else "Save to History",
                            onClick = onSaveDraft,
                            enabled = !state.isBusy,
                            testTag = "reconciliation_save_draft_button"
                        )
                    }
                }

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TextButton(
                        onClick = onOpenHistory,
                        modifier = Modifier.testTag("reconciliation_history_button")
                    ) {
                        Text(
                            text = "View Daily History",
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp,
                            color = ValtePrimaryPurple
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
