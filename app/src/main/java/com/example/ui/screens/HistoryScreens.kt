package com.example.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.domain.DailyHistoryEntry
import com.example.domain.DateUtils
import com.example.domain.EtbFormatter
import com.example.ui.components.SmoothEtbText
import com.example.ui.components.ValteCurvedHeader
import com.example.ui.theme.ValteBackground
import com.example.ui.theme.ValteDivider
import com.example.ui.theme.ValteLavenderBorder
import com.example.ui.theme.ValteLavenderSurface
import com.example.ui.theme.ValteMutedText
import com.example.ui.theme.ValtePrimaryPurple
import com.example.ui.theme.ValtePrimaryText
import com.example.ui.theme.ValteSansFamily
import com.example.ui.theme.ValteSecondaryText
import com.example.ui.theme.ValteSurface

private val HistoryAccentBg = Color(0xFFF4F0FD)
private val HistoryAccentBorder = Color(0xFFDDD3F8)

private fun parseMonthDay(isoDate: String): Pair<String, String> {
    val parts = isoDate.split("-")
    if (parts.size != 3) return "DAY" to "--"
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
 * Smart, minimal Daily History list.
 * Records are permanent and CANNOT be deleted from the app to preserve audit integrity.
 */
@Composable
fun HistoryListScreen(
    branchName: String,
    records: List<DailyHistoryEntry>,
    onBack: () -> Unit,
    onSelectRecord: (String) -> Unit,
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

    val latestRecord = remember(records) { records.firstOrNull() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ValteBackground)
    ) {
        ValteCurvedHeader(
            title = "Daily History",
            subtitle = branchName,
            onBack = onBack,
            bottomColor = ValteBackground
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (latestRecord != null) {
                    item(key = "summary_header") {
                        HistorySummaryCard(
                            totalDays = records.size,
                            latestBalanceMinor = latestRecord.finalBalanceMinor,
                            latestDate = latestRecord.businessDate
                        )
                    }
                }

                item(key = "permanent_note") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = ValteMutedText,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Saved records are permanent and cannot be deleted.",
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            color = ValteSecondaryText
                        )
                    }
                }

                if (records.isEmpty()) {
                    item(key = "empty_state") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 24.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = ValteSurface,
                            border = BorderStroke(1.dp, ValteLavenderBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 40.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ValteLavenderSurface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.EventNote,
                                        contentDescription = null,
                                        tint = ValtePrimaryPurple,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "No saved history yet",
                                    fontFamily = ValteSansFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = ValtePrimaryText
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Close and save a daily calculation to view it here.",
                                    fontFamily = ValteSansFamily,
                                    fontSize = 12.5.sp,
                                    color = ValteSecondaryText,
                                    textAlign = TextAlign.Center
                                )
                            }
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

            // Fixed bottom primary navigation button
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = ValteSurface,
                border = BorderStroke(0.dp, Color.Transparent)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    HorizontalDivider(color = ValteDivider, thickness = 1.dp)
                    Box(
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onStartNextDay,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ValtePrimaryPurple.copy(alpha = 0.4f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ValteSurface,
                                contentColor = ValtePrimaryPurple
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("history_next_day_button")
                        ) {
                            Text(
                                text = "Start Next Working Day",
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistorySummaryCard(
    totalDays: Int,
    latestBalanceMinor: Long,
    latestDate: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = HistoryAccentBg,
        border = BorderStroke(1.dp, HistoryAccentBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.padding(end = 12.dp)) {
                Text(
                    text = "LATEST ENDING BALANCE",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp,
                    color = ValtePrimaryPurple,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.height(3.dp))
                SmoothEtbText(
                    minorUnits = latestBalanceMinor,
                    fontSize = 20.sp,
                    amountColor = ValtePrimaryText,
                    currencyColor = ValteSecondaryText,
                    centsColor = ValteSecondaryText,
                    fontWeight = FontWeight.Bold,
                    animate = false
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = DateUtils.formatDisplayDate(latestDate),
                    fontFamily = ValteSansFamily,
                    fontSize = 11.5.sp,
                    color = ValteSecondaryText
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ValteSurface,
                border = BorderStroke(1.dp, HistoryAccentBorder)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = totalDays.toString(),
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = ValtePrimaryPurple,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    Text(
                        text = if (totalDays == 1) "Day" else "Days",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.5.sp,
                        color = ValteSecondaryText
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryRecordRow(
    record: DailyHistoryEntry,
    onClick: () -> Unit
) {
    val (monthLabel, dayLabel) = remember(record.businessDate) {
        parseMonthDay(record.businessDate)
    }
    val shape = RoundedCornerShape(12.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .testTag("history_row_${record.businessDate}")
            .clickable(onClick = onClick),
        shape = shape,
        color = ValteSurface,
        border = BorderStroke(1.dp, ValteLavenderBorder),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Compact date badge
            Box(
                modifier = Modifier
                    .size(width = 44.dp, height = 46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ValteLavenderSurface),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = monthLabel,
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.5.sp,
                        color = ValtePrimaryPurple,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = dayLabel,
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = ValtePrimaryPurple,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = DateUtils.formatDisplayDate(record.businessDate),
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = ValtePrimaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = DateUtils.formatTimestamp(record.savedAt),
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 11.5.sp,
                    color = ValteSecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = EtbFormatter.format(record.finalBalanceMinor, includeCurrency = false),
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
                color = ValtePrimaryText,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                softWrap = false
            )

            Spacer(modifier = Modifier.width(4.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open ${DateUtils.formatDisplayDate(record.businessDate)}",
                tint = ValteMutedText,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Clean, permanent History Detail screen.
 * No delete action is available so saved daily balances remain intact.
 */
@Composable
fun HistoryDetailScreen(
    record: DailyHistoryEntry?,
    onBack: () -> Unit,
    onOpenForEditing: (String) -> Unit,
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ValteBackground)
    ) {
        ValteCurvedHeader(
            title = record?.let { DateUtils.formatDisplayDate(it.businessDate) } ?: "History Detail",
            subtitle = record?.branchName ?: "",
            onBack = onBack,
            bottomColor = ValteBackground
        )

        if (record == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "History record not found.",
                    fontFamily = ValteSansFamily,
                    color = ValteSecondaryText
                )
            }
            return@Column
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero Final Balance Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = HistoryAccentBg,
                    border = BorderStroke(1.dp, HistoryAccentBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "FINAL ENDING BALANCE",
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                letterSpacing = 0.6.sp,
                                color = ValtePrimaryPurple
                            )
                            Surface(
                                shape = RoundedCornerShape(percent = 50),
                                color = ValteSurface,
                                border = BorderStroke(1.dp, HistoryAccentBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = null,
                                        tint = ValtePrimaryPurple,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "PERMANENT",
                                        fontFamily = ValteSansFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp,
                                        letterSpacing = 0.4.sp,
                                        color = ValtePrimaryPurple
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        SmoothEtbText(
                            minorUnits = record.finalBalanceMinor,
                            fontSize = 30.sp,
                            amountColor = ValtePrimaryText,
                            currencyColor = ValteSecondaryText,
                            centsColor = ValteSecondaryText,
                            fontWeight = FontWeight.Bold,
                            animate = false
                        )
                    }
                }

                // Clean Record Details Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = ValteSurface,
                    border = BorderStroke(1.dp, ValteLavenderBorder)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        DetailRow(
                            label = "Working Date",
                            value = DateUtils.formatDisplayDate(record.businessDate),
                            valueColor = ValtePrimaryText
                        )
                        HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)
                        DetailRow(
                            label = "Branch",
                            value = record.branchName,
                            valueColor = ValtePrimaryText
                        )
                        HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)
                        DetailRow(
                            label = "Saved Time",
                            value = DateUtils.formatTimestamp(record.savedAt),
                            valueColor = ValteSecondaryText
                        )
                        HorizontalDivider(color = ValteDivider, thickness = 0.75.dp)
                        DetailRow(
                            label = "Protection",
                            value = "Cannot be deleted",
                            valueColor = ValtePrimaryPurple
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Quick Copy Action
                OutlinedButton(
                    onClick = {
                        val plain = EtbFormatter.format(record.finalBalanceMinor, includeCurrency = false)
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Ending Balance", plain))
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onFeedback("Copied balance: $plain")
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ValteLavenderBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ValteSurface,
                        contentColor = ValtePrimaryText
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("history_detail_copy_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Copy Final Balance",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                // Primary Action: Open Working Table
                Button(
                    onClick = { onOpenForEditing(record.businessDate) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ValtePrimaryPurple,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("history_detail_edit_button")
                ) {
                    Text(
                        text = "Open Working Table",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        softWrap = false
                    )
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
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            color = ValteSecondaryText
        )
        Text(
            text = value,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            color = valueColor,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}
