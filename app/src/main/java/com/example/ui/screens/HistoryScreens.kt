package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AuditTrailEntry
import com.example.domain.DailyCashRecord
import com.example.domain.DateUtils
import com.example.domain.EtbFormatter
import com.example.domain.STATUS_FINALIZED
import com.example.ui.components.ValteCurvedHeader
import com.example.ui.components.ValteGradientButton
import com.example.ui.components.ValteOutlinedButton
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
fun HistoryListScreen(
    branchName: String,
    records: List<DailyCashRecord>,
    onBack: () -> Unit,
    onSelectRecord: (String) -> Unit,
    onStartNextDay: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        ValteCurvedHeader(
            title = "Daily History",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "$branchName · One record per business date",
                        style = MaterialTheme.typography.bodySmall,
                        color = ValteSecondaryText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                if (records.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No daily records saved yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ValteSecondaryText
                            )
                        }
                    }
                } else {
                    items(records, key = { "${it.branchName}_${it.businessDate}" }) { record ->
                        HistoryRecordRow(
                            record = record,
                            onClick = { onSelectRecord(record.businessDate) }
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                ValteOutlinedButton(
                    text = "Start Next Working Day",
                    onClick = onStartNextDay,
                    testTag = "history_next_day_button"
                )
            }
        }
    }
}

@Composable
private fun HistoryRecordRow(
    record: DailyCashRecord,
    onClick: () -> Unit
) {
    val isFinalized = record.status == STATUS_FINALIZED
    val isBalanced = record.differenceMinor == 0L
    val badgeBg = when {
        isFinalized -> ValteSuccessContainer
        !isBalanced -> ValteErrorContainer
        else -> ValteLavenderSurface
    }
    val badgeFg = when {
        isFinalized -> ValteSuccessGreen
        !isBalanced -> ValteErrorRed
        else -> ValtePrimaryPurple
    }
    val badgeText = when {
        isFinalized -> "FINALIZED"
        !isBalanced -> "DRAFT · UNBALANCED"
        else -> "DRAFT"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_row_${record.businessDate}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, ValteLavenderBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = DateUtils.formatDisplayDate(record.businessDate),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = ValtePrimaryText
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Physical Cash", style = MaterialTheme.typography.labelSmall, color = ValteSecondaryText)
                    Text(
                        text = EtbFormatter.format(record.physicalCashMinor),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = ValtePrimaryText
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Difference", style = MaterialTheme.typography.labelSmall, color = ValteSecondaryText)
                    Text(
                        text = EtbFormatter.formatSigned(record.differenceMinor, includeCurrency = true),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (isBalanced) ValteSuccessGreen else ValteErrorRed
                    )
                }
            }
        }
    }
}

@Composable
fun HistoryDetailScreen(
    record: DailyCashRecord?,
    auditEntries: List<AuditTrailEntry>,
    onBack: () -> Unit,
    onOpenForEditing: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        ValteCurvedHeader(
            title = record?.let { DateUtils.formatDisplayDate(it.businessDate) } ?: "Record Detail",
            onBack = onBack
        )

        if (record == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Record not found.", color = ValteSecondaryText)
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = ValteLavenderSurface,
                        border = BorderStroke(1.dp, ValteLavenderBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            DetailRow("Status", record.status, if (record.status == STATUS_FINALIZED) ValteSuccessGreen else ValtePrimaryPurple)
                            DetailRow("Branch", record.branchName, ValtePrimaryText)
                            HorizontalDivider(color = ValteDivider)
                            DetailRow("Previous Balance", EtbFormatter.format(record.previousEndingBalanceMinor), ValtePrimaryText)
                            DetailRow("+ Today's DR", "+${EtbFormatter.format(record.debitMinor)}", ValteSuccessGreen)
                            DetailRow("- Today's CR", "-${EtbFormatter.format(record.creditMinor)}", ValteSecondaryText)
                            DetailRow("Calculated Balance", EtbFormatter.format(record.calculatedBalanceMinor), ValtePrimaryPurple)
                            HorizontalDivider(color = ValteDivider)
                            DetailRow("Bundle Cash", EtbFormatter.format(record.totalBundleCashMinor), ValtePrimaryText)
                            DetailRow("Petty Cash", EtbFormatter.format(record.totalPettyCashMinor), ValtePrimaryText)
                            DetailRow("Physical Cash", EtbFormatter.format(record.physicalCashMinor), ValtePrimaryText)
                            DetailRow(
                                "Difference",
                                EtbFormatter.formatSigned(record.differenceMinor, true),
                                if (record.differenceMinor == 0L) ValteSuccessGreen else ValteErrorRed
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    ValteGradientButton(
                        text = if (record.status == STATUS_FINALIZED) "Review / Update Record" else "Continue Editing",
                        onClick = { onOpenForEditing(record.businessDate) },
                        testTag = "history_detail_edit_button"
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Text(
                        text = "Audit Trail",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ValtePrimaryText
                    )
                }
            }

            items(auditEntries, key = { it.id }) { entry ->
                Surface(
                    modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, ValteDivider)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = entry.action.replace("_", " "),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = ValtePrimaryPurple
                            )
                            Text(
                                text = DateUtils.formatTimestamp(entry.timestamp),
                                style = MaterialTheme.typography.labelSmall,
                                color = ValteSecondaryText
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = entry.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = ValtePrimaryText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "By ${entry.actorName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ValteSecondaryText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = ValteSecondaryText)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = valueColor
        )
    }
}
