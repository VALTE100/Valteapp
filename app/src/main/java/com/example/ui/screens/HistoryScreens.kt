package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.domain.DailyHistoryEntry
import com.example.domain.DateUtils
import com.example.domain.EtbFormatter
import com.example.ui.components.ValteCurvedHeader
import com.example.ui.components.ValteGradientButton
import com.example.ui.components.ValteOutlinedButton
import com.example.ui.theme.ValteDivider
import com.example.ui.theme.ValteErrorRed
import com.example.ui.theme.ValteGradientEnd
import com.example.ui.theme.ValteLavenderSurface
import com.example.ui.theme.ValtePrimaryPurple
import com.example.ui.theme.ValtePrimaryText
import com.example.ui.theme.ValteSansFamily
import com.example.ui.theme.ValteSecondaryPurple
import com.example.ui.theme.ValteSecondaryText

private val HistoryCanvas = Color(0xFFF7F7FA)
private val HistoryCardBorder = Color(0xFFE8E8EF)

private fun parseMonthDay(isoDate: String): Pair<String, String> {
    val parts = isoDate.split("-")
    if (parts.size != 3) return "DATE" to "--"
    val monthNames = listOf(
        "JAN", "FEB", "MAR", "APR", "MAY", "JUN",
        "JUL", "AUG", "SEP", "OCT", "NOV", "DEC"
    )
    val monthIdx = (parts[1].toIntOrNull() ?: 1) - 1
    val month = monthNames.getOrElse(monthIdx) { "DAY" }
    val day = parts[2].trimStart('0').ifEmpty { "0" }
    return month to day
}

/**
 * Daily History list displaying strictly:
 * - Working date
 * - Final calculated balance
 * - Saved timestamp
 *
 * Deleting a history record NEVER touches the persistent working table.
 */
@Composable
fun HistoryListScreen(
    branchName: String,
    records: List<DailyHistoryEntry>,
    onBack: () -> Unit,
    onSelectRecord: (String) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onStartNextDay: () -> Unit,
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
    var pendingDeleteDate by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HistoryCanvas)
    ) {
        ValteCurvedHeader(
            title = "Daily History",
            subtitle = branchName,
            onBack = onBack,
            bottomColor = HistoryCanvas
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
                        text = "One saved final balance per date. Deleting history keeps your working counts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ValteSecondaryText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                if (records.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 56.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier.size(96.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val c = Offset(size.width / 2f, size.height / 2f)
                                    drawCircle(
                                        color = ValtePrimaryPurple.copy(alpha = 0.07f),
                                        radius = size.minDimension * 0.48f,
                                        center = c
                                    )
                                    drawCircle(
                                        color = ValtePrimaryPurple.copy(alpha = 0.14f),
                                        radius = size.minDimension * 0.48f,
                                        center = c,
                                        style = Stroke(width = 1.dp.toPx())
                                    )
                                }
                                Surface(
                                    modifier = Modifier.size(56.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, HistoryCardBorder)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.EventNote,
                                            contentDescription = null,
                                            tint = ValtePrimaryPurple,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "No daily history saved yet.",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = ValtePrimaryText
                            )
                        }
                    }
                } else {
                    items(records, key = { "${it.branchName}_${it.businessDate}" }) { record ->
                        HistoryRecordRow(
                            record = record,
                            onClick = { onSelectRecord(record.businessDate) },
                            onDeleteClick = { pendingDeleteDate = record.businessDate }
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

    pendingDeleteDate?.let { date ->
        DeleteHistoryConfirmDialog(
            businessDate = date,
            onConfirm = {
                pendingDeleteDate = null
                onDeleteRecord(date)
            },
            onDismiss = { pendingDeleteDate = null }
        )
    }
}

@Composable
private fun HistoryRecordRow(
    record: DailyHistoryEntry,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val (monthLabel, dayLabel) = remember(record.businessDate) {
        parseMonthDay(record.businessDate)
    }
    val shape = RoundedCornerShape(16.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .testTag("history_row_${record.businessDate}")
            .clickable(onClick = onClick),
        shape = shape,
        color = Color.White,
        border = BorderStroke(1.dp, HistoryCardBorder),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Crisp stacked calendar badge tile
            Box(
                modifier = Modifier
                    .size(width = 48.dp, height = 52.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(ValteLavenderSurface),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = monthLabel,
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.6.sp,
                        color = ValteSecondaryPurple
                    )
                    Text(
                        text = dayLabel,
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = ValtePrimaryPurple
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = DateUtils.formatDisplayDate(record.businessDate),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = ValtePrimaryText
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = EtbFormatter.format(record.finalBalanceMinor),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = ValtePrimaryPurple
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Saved ${DateUtils.formatTimestamp(record.savedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ValteSecondaryText
                )
            }

            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("history_delete_${record.businessDate}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete history for ${DateUtils.formatDisplayDate(record.businessDate)}",
                    tint = ValteErrorRed
                )
            }
        }
    }
}

@Composable
fun HistoryDetailScreen(
    record: DailyHistoryEntry?,
    onBack: () -> Unit,
    onOpenForEditing: (String) -> Unit,
    onDeleteRecord: (String) -> Unit,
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
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HistoryCanvas)
    ) {
        ValteCurvedHeader(
            title = record?.let { DateUtils.formatDisplayDate(it.businessDate) } ?: "History Detail",
            onBack = onBack,
            bottomColor = HistoryCanvas
        )

        if (record == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("History record not found.", color = ValteSecondaryText)
            }
            return@Column
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
                val cardShape = RoundedCornerShape(16.dp)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = cardShape,
                    color = Color.White,
                    border = BorderStroke(1.dp, HistoryCardBorder),
                    shadowElevation = 0.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(ValtePrimaryPurple)
                        )
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            DetailRow(
                                label = "Working Date",
                                value = DateUtils.formatDisplayDate(record.businessDate),
                                valueColor = ValtePrimaryText
                            )
                            HorizontalDivider(color = ValteDivider)
                            DetailRow(
                                label = "Final Calculated Balance",
                                value = EtbFormatter.format(record.finalBalanceMinor),
                                valueColor = ValtePrimaryPurple
                            )
                            HorizontalDivider(color = ValteDivider)
                            DetailRow(
                                label = "Saved Timestamp",
                                value = DateUtils.formatTimestamp(record.savedAt),
                                valueColor = ValteSecondaryText
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "History stores only the working date, final calculated balance, and saved time. Your active working table remains independent.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ValteSecondaryText
                )

                Spacer(modifier = Modifier.height(22.dp))

                ValteGradientButton(
                    text = "Open Working Table for Date",
                    onClick = { onOpenForEditing(record.businessDate) },
                    testTag = "history_detail_edit_button"
                )

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("history_detail_delete_button")
                    ) {
                        Text(
                            text = "Delete History Entry",
                            color = ValteErrorRed,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && record != null) {
        DeleteHistoryConfirmDialog(
            businessDate = record.businessDate,
            onConfirm = {
                showDeleteConfirm = false
                onDeleteRecord(record.businessDate)
                onBack()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun DeleteHistoryConfirmDialog(
    businessDate: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text(
                text = "Delete history record?",
                fontWeight = FontWeight.Bold,
                color = ValtePrimaryText
            )
        },
        text = {
            Text(
                text = "Delete the saved balance for ${DateUtils.formatDisplayDate(businessDate)}? Your working cash counts will NOT be deleted.",
                color = ValteSecondaryText
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", color = ValteErrorRed, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = ValtePrimaryPurple, fontWeight = FontWeight.SemiBold)
            }
        }
    )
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
