package com.example.ui.screens

import android.app.Activity
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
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
import com.example.ui.theme.ValteSansFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

// Single source of truth for the accounting sign rule:
// Today Ending Balance = Previous Ending Balance + DR - CR
private const val CR_SIGN: Long = -1L
private const val DR_SIGN: Long = +1L

private object CalcTokens {
    val Purple = Color(0xFF6D28D9)
    val PurpleTint = Color(0xFFF3EEFD)

    val Background = Color(0xFFFFFFFF)
    val Divider = Color(0xFFE5E7EB)
    val InputBorder = Color(0xFFD1D5DB)

    val TextPrimary = Color(0xFF161822)
    val TextSecondary = Color(0xFF5F6475)
    val Placeholder = Color(0xFF9AA3B5)

    val Red = Color(0xFFD93843)
    val RedLight = Color(0xFFFDEEEF)

    val StateEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
}

/**
 * Pure live currency formatter for ETB inputs:
 * - Digits + at most ONE decimal point; strips everything else (including pasted letters/spaces).
 * - Leading "." becomes "0." and lone "." stays editable as "0.".
 * - Strips leading zeros from integer part ("007" -> "7", "0.5" stays "0.5").
 * - Max 12 integer digits and 2 decimal digits.
 * - Inserts live thousands commas and restores caret by counting significant chars before cursor.
 * - Parses to exact integer minor units (santim) with zero floating-point drift.
 */
internal object CurrencyInputFormatter {
    private const val MAX_INT_DIGITS = 12
    private const val MAX_DEC_DIGITS = 2
    private val wholeFmt = DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US))

    data class FormattedResult(
        val text: String,
        val cursorOffset: Int
    )

    fun formatInput(raw: String, rawCursor: Int): FormattedResult {
        val safeCursor = rawCursor.coerceIn(0, raw.length)
        var significantBeforeCursor = 0
        var seenDot = false
        val intDigits = StringBuilder()
        val decDigits = StringBuilder()

        for (i in raw.indices) {
            val ch = raw[i]
            val accepted: Boolean = when {
                ch.isDigit() -> {
                    if (!seenDot) {
                        if (intDigits.length < MAX_INT_DIGITS) {
                            intDigits.append(ch)
                            true
                        } else {
                            false
                        }
                    } else {
                        if (decDigits.length < MAX_DEC_DIGITS) {
                            decDigits.append(ch)
                            true
                        } else {
                            false
                        }
                    }
                }
                ch == '.' && !seenDot -> {
                    seenDot = true
                    true
                }
                else -> false
            }
            if (accepted && i < safeCursor) {
                significantBeforeCursor++
            }
        }

        if (intDigits.isEmpty() && !seenDot) {
            return FormattedResult("", 0)
        }

        val rawInt = intDigits.toString()
        val strippedInt = rawInt.trimStart('0')
        val removedLeadingZeros = (rawInt.length - strippedInt.length) -
            (if (strippedInt.isEmpty() && (rawInt.isNotEmpty() || seenDot)) 1 else 0)
        val normalizedInt = if (strippedInt.isEmpty()) "0" else strippedInt

        val groupedInt = normalizedInt
            .reversed()
            .chunked(3)
            .joinToString(",")
            .reversed()

        val result = if (seenDot) "$groupedInt.$decDigits" else groupedInt

        val addedLeadingZero = if (rawInt.isEmpty() && seenDot) 1 else 0
        val targetSignificant = (significantBeforeCursor - removedLeadingZeros.coerceAtLeast(0) + addedLeadingZero)
            .coerceIn(0, result.count { it.isDigit() || it == '.' })

        var count = 0
        var newCursor = result.length
        if (targetSignificant == 0) {
            newCursor = 0
        } else {
            for (idx in result.indices) {
                if (result[idx].isDigit() || result[idx] == '.') {
                    count++
                    if (count == targetSignificant) {
                        newCursor = idx + 1
                        break
                    }
                }
            }
        }

        return FormattedResult(result, newCursor.coerceIn(0, result.length))
    }

    fun normalizeOnBlur(formatted: String): String {
        val cleaned = formatted.replace(",", "").trim()
        if (cleaned.isEmpty() || cleaned == ".") return ""
        val minor = parseToMinor(cleaned)
        if (cleaned == "0." && minor == 0L) return ""
        val bd = BigDecimal.valueOf(minor, 2)
        val intPart = wholeFmt.format(bd.toLong())
        val fracPart = String.format(Locale.US, "%02d", abs(minor) % 100L)
        return "$intPart.$fracPart"
    }

    fun parseToMinor(formatted: String): Long {
        val cleaned = formatted.replace(",", "").trim()
        if (cleaned.isEmpty() || cleaned == ".") return 0L
        return try {
            val bd = BigDecimal(cleaned)
            if (bd < BigDecimal.ZERO) 0L
            else bd.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).toLong()
        } catch (_: Exception) {
            0L
        }
    }

    fun toRawPlain(minor: Long): String {
        if (minor <= 0L) return ""
        val bd = BigDecimal.valueOf(minor, 2)
        return if (minor % 100L == 0L) (minor / 100L).toString() else bd.toPlainString()
    }
}

@Composable
private fun rememberCalcReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }
}

/**
 * Simple, banking-standard Daily Calculation screen:
 *   Previous Ending Balance
 *   DR (Debit)   -> adds to the previous ending balance
 *   CR (Credit)  -> subtracts from the previous ending balance
 *   Today Ending Balance = Previous Ending Balance + DR - CR
 */
@Composable
fun DailyCalculationScreen(
    state: ValteUiState,
    onBack: () -> Unit,
    onCreditChange: (String) -> Unit,
    onDebitChange: (String) -> Unit,
    onUpdatePreviousBalance: (String) -> Unit,
    onContinue: () -> Unit,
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

    val reducedMotion = rememberCalcReducedMotion()
    val keyboardController = LocalSoftwareKeyboardController.current
    val crFocusRequester = remember { FocusRequester() }
    val continueFocusRequester = remember { FocusRequester() }
    var showEditPrevDialog by remember { mutableStateOf(false) }
    var showPreviewSheet by remember { mutableStateOf(false) }
    var prevDialogField by remember { mutableStateOf(TextFieldValue("")) }

    var crField by remember {
        val raw = CurrencyInputFormatter.toRawPlain(state.creditMinor)
        val formatted = CurrencyInputFormatter.formatInput(raw, raw.length)
        mutableStateOf(TextFieldValue(formatted.text, TextRange(formatted.text.length)))
    }
    var drField by remember {
        val raw = CurrencyInputFormatter.toRawPlain(state.debitMinor)
        val formatted = CurrencyInputFormatter.formatInput(raw, raw.length)
        mutableStateOf(TextFieldValue(formatted.text, TextRange(formatted.text.length)))
    }

    LaunchedEffect(state.creditMinor) {
        if (CurrencyInputFormatter.parseToMinor(crField.text) != state.creditMinor) {
            val raw = CurrencyInputFormatter.toRawPlain(state.creditMinor)
            val formatted = CurrencyInputFormatter.formatInput(raw, raw.length)
            crField = TextFieldValue(formatted.text, TextRange(formatted.text.length))
        }
    }
    LaunchedEffect(state.debitMinor) {
        if (CurrencyInputFormatter.parseToMinor(drField.text) != state.debitMinor) {
            val raw = CurrencyInputFormatter.toRawPlain(state.debitMinor)
            val formatted = CurrencyInputFormatter.formatInput(raw, raw.length)
            drField = TextFieldValue(formatted.text, TextRange(formatted.text.length))
        }
    }

    val creditMinor = remember(crField.text) { CurrencyInputFormatter.parseToMinor(crField.text) }
    val debitMinor = remember(drField.text) { CurrencyInputFormatter.parseToMinor(drField.text) }

    val calculatedBalanceMinor = remember(state.previousEndingBalanceMinor, creditMinor, debitMinor) {
        state.previousEndingBalanceMinor + (DR_SIGN * debitMinor) + (CR_SIGN * creditMinor)
    }
    val isNegativeBalance = calculatedBalanceMinor < 0L

    // Smooth exact Long interpolation for Today Ending Balance
    val animatedBalance = if (reducedMotion) {
        calculatedBalanceMinor
    } else {
        var fromMinor by remember { mutableLongStateOf(calculatedBalanceMinor) }
        var activeTarget by remember { mutableLongStateOf(calculatedBalanceMinor) }
        val progress = remember { Animatable(1f) }
        LaunchedEffect(calculatedBalanceMinor) {
            if (calculatedBalanceMinor != activeTarget) {
                fromMinor = (fromMinor + ((activeTarget - fromMinor) * progress.value.toDouble())).toLong()
                activeTarget = calculatedBalanceMinor
                progress.snapTo(0f)
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 260, easing = CalcTokens.StateEasing)
                )
            }
        }
        if (progress.value >= 1f) {
            calculatedBalanceMinor
        } else {
            (fromMinor + ((calculatedBalanceMinor - fromMinor) * progress.value.toDouble())).toLong()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CalcTokens.Background)
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
    ) {
        // Solid #6D28D9 app bar with Preview & Copy action
        ValteCurvedHeader(
            title = stringResource(R.string.label_daily_calculation),
            subtitle = "${state.branchName} · ${DateUtils.formatDisplayDate(state.workingDate)}",
            onBack = onBack,
            bottomColor = CalcTokens.Background,
            trailing = {
                IconButton(
                    onClick = {
                        keyboardController?.hide()
                        showPreviewSheet = true
                    },
                    modifier = Modifier.testTag("calc_preview_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                        contentDescription = "Preview & Copy",
                        tint = Color.White
                    )
                }
            }
        )

        // Clean, uncluttered vertical flow with generous banking typography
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
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                // 1. Previous Ending Balance
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.label_previous_ending_balance),
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        color = CalcTokens.TextSecondary
                    )
                    TextButton(
                        onClick = {
                            val raw = CurrencyInputFormatter.toRawPlain(state.previousEndingBalanceMinor)
                            val formatted = CurrencyInputFormatter.formatInput(raw, raw.length)
                            prevDialogField = TextFieldValue(formatted.text, TextRange(formatted.text.length))
                            showEditPrevDialog = true
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("calc_edit_previous_balance_button")
                    ) {
                        Text(
                            text = "Edit",
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = CalcTokens.Purple
                        )
                    }
                }

                Text(
                    text = EtbFormatter.format(state.previousEndingBalanceMinor),
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    lineHeight = 34.sp,
                    color = CalcTokens.TextPrimary,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    modifier = Modifier.testTag("calc_previous_balance_text")
                )

                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(thickness = 1.dp, color = CalcTokens.Divider)
                Spacer(modifier = Modifier.height(24.dp))

                // 2. DR (Debit)
                SimpleMoneyEntryField(
                    label = "DR (Debit)",
                    helperText = "DR adds to the previous ending balance.",
                    value = drField,
                    onValueChange = { next ->
                        drField = next
                        val minor = CurrencyInputFormatter.parseToMinor(next.text)
                        onDebitChange(CurrencyInputFormatter.toRawPlain(minor))
                    },
                    onBlurNormalize = {
                        val normalized = CurrencyInputFormatter.normalizeOnBlur(drField.text)
                        drField = TextFieldValue(normalized, TextRange(normalized.length))
                        val minor = CurrencyInputFormatter.parseToMinor(normalized)
                        onDebitChange(CurrencyInputFormatter.toRawPlain(minor))
                    },
                    onClear = {
                        drField = TextFieldValue("")
                        onDebitChange("")
                    },
                    isError = false,
                    imeAction = ImeAction.Next,
                    onImeAction = { crFocusRequester.requestFocus() },
                    inputTag = "calc_debit_input",
                    clearTag = "calc_debit_clear"
                )

                Spacer(modifier = Modifier.height(22.dp))

                // 3. CR (Credit)
                SimpleMoneyEntryField(
                    label = "CR (Credit)",
                    helperText = "CR subtracts from the previous ending balance.",
                    value = crField,
                    onValueChange = { next ->
                        crField = next
                        val minor = CurrencyInputFormatter.parseToMinor(next.text)
                        onCreditChange(CurrencyInputFormatter.toRawPlain(minor))
                    },
                    onBlurNormalize = {
                        val normalized = CurrencyInputFormatter.normalizeOnBlur(crField.text)
                        crField = TextFieldValue(normalized, TextRange(normalized.length))
                        val minor = CurrencyInputFormatter.parseToMinor(normalized)
                        onCreditChange(CurrencyInputFormatter.toRawPlain(minor))
                    },
                    onClear = {
                        crField = TextFieldValue("")
                        onCreditChange("")
                    },
                    isError = isNegativeBalance,
                    imeAction = ImeAction.Done,
                    onImeAction = {
                        keyboardController?.hide()
                        if (!isNegativeBalance) {
                            continueFocusRequester.requestFocus()
                        }
                    },
                    focusRequester = crFocusRequester,
                    inputTag = "calc_credit_input",
                    clearTag = "calc_credit_clear"
                )

                AnimatedVisibility(
                    visible = isNegativeBalance,
                    enter = expandVertically(tween(180)) + fadeIn(tween(150)),
                    exit = shrinkVertically(tween(140)) + fadeOut(tween(120))
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite }
                            .testTag("calc_negative_error"),
                        shape = RoundedCornerShape(10.dp),
                        color = CalcTokens.RedLight
                    ) {
                        Text(
                            text = "CR is higher than the available balance.",
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.5.sp,
                            color = CalcTokens.Red,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))
                HorizontalDivider(thickness = 1.dp, color = CalcTokens.Divider)
                Spacer(modifier = Modifier.height(22.dp))

                // 4. Today Ending Balance (prominent banking total)
                val endingColor = if (isNegativeBalance) CalcTokens.Red else CalcTokens.Purple
                Text(
                    text = "Today Ending Balance",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = CalcTokens.TextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                SmoothEtbText(
                    minorUnits = animatedBalance,
                    fontSize = 34.sp,
                    currencyColor = endingColor.copy(alpha = 0.72f),
                    amountColor = endingColor,
                    fontWeight = FontWeight.Bold,
                    durationMillis = 260,
                    modifier = Modifier
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .testTag("calc_result_balance_text")
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // Fixed bottom Continue button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CalcTokens.Background)
        ) {
            HorizontalDivider(color = CalcTokens.Divider, thickness = 1.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (!isNegativeBalance && !state.isBusy) CalcTokens.Purple
                            else CalcTokens.Purple.copy(alpha = 0.4f)
                        )
                        .focusRequester(continueFocusRequester)
                        .clickable(
                            enabled = !isNegativeBalance && !state.isBusy,
                            role = Role.Button,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = Color.White),
                            onClick = onContinue
                        )
                        .testTag("calc_continue_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (state.isBusy) "Saving..." else stringResource(R.string.action_continue),
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }

    if (showPreviewSheet) {
        val previewState = remember(state, debitMinor, creditMinor) {
            state.copy(debitMinor = debitMinor, creditMinor = creditMinor)
        }
        CashBookPreviewSheet(
            state = previewState,
            onDismiss = { showPreviewSheet = false },
            onFeedback = onFeedback
        )
    }

    if (showEditPrevDialog) {
        AlertDialog(
            onDismissRequest = { showEditPrevDialog = false },
            containerColor = CalcTokens.Background,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text(
                    text = "Previous Ending Balance",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Bold,
                    color = CalcTokens.TextPrimary
                )
            },
            text = {
                OutlinedTextField(
                    value = prevDialogField,
                    onValueChange = { incoming ->
                        val formatted = CurrencyInputFormatter.formatInput(
                            raw = incoming.text,
                            rawCursor = incoming.selection.end
                        )
                        prevDialogField = TextFieldValue(
                            text = formatted.text,
                            selection = TextRange(formatted.cursorOffset)
                        )
                    },
                    label = { Text("Amount (ETB)") },
                    prefix = { Text("ETB ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calc_previous_balance_dialog_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val minor = CurrencyInputFormatter.parseToMinor(prevDialogField.text)
                        onUpdatePreviousBalance(CurrencyInputFormatter.toRawPlain(minor))
                        showEditPrevDialog = false
                    },
                    modifier = Modifier.testTag("calc_previous_balance_dialog_save")
                ) {
                    Text(
                        text = "Save",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Bold,
                        color = CalcTokens.Purple
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditPrevDialog = false }) {
                    Text(
                        text = "Cancel",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = CalcTokens.TextSecondary
                    )
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SimpleMoneyEntryField(
    label: String,
    helperText: String,
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    onBlurNormalize: () -> Unit,
    onClear: () -> Unit,
    isError: Boolean,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    inputTag: String,
    clearTag: String,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() }
) {
    val scope = rememberCoroutineScope()
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    var hadFocus by remember { mutableStateOf(false) }

    LaunchedEffect(isFocused) {
        if (isFocused) {
            hadFocus = true
            onValueChange(value.copy(selection = TextRange(value.text.length)))
            delay(80)
            bringIntoViewRequester.bringIntoView()
        } else if (hadFocus) {
            onBlurNormalize()
        }
    }

    val isFilled = value.text.isNotEmpty()
    val borderColor by animateColorAsState(
        targetValue = when {
            isError -> CalcTokens.Red
            isFocused -> CalcTokens.Purple
            isFilled -> CalcTokens.Purple.copy(alpha = 0.45f)
            else -> CalcTokens.InputBorder
        },
        animationSpec = tween(durationMillis = 150, easing = CalcTokens.StateEasing),
        label = "calc_field_border"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
    ) {
        Text(
            text = label,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            color = CalcTokens.TextPrimary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(CalcTokens.Background)
                .border(
                    width = if (isFocused || isError) 2.dp else 1.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(10.dp)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    focusRequester.requestFocus()
                    scope.launch {
                        delay(80)
                        bringIntoViewRequester.bringIntoView()
                    }
                }
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ETB",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = CalcTokens.TextSecondary
                )

                if (isFilled) {
                    IconButton(
                        onClick = {
                            onClear()
                            focusRequester.requestFocus()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag(clearTag)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(CalcTokens.PurpleTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear $label",
                                tint = CalcTokens.TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(12.dp))
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    BasicTextField(
                        value = value,
                        onValueChange = { incoming ->
                            val formatted = CurrencyInputFormatter.formatInput(
                                raw = incoming.text,
                                rawCursor = incoming.selection.end
                            )
                            onValueChange(
                                TextFieldValue(
                                    text = formatted.text,
                                    selection = TextRange(formatted.cursorOffset)
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .onFocusChanged { focusState ->
                                if (!focusState.isFocused && hadFocus) {
                                    onBlurNormalize()
                                }
                            }
                            .semantics { contentDescription = "$label in Ethiopian Birr" }
                            .testTag(inputTag),
                        singleLine = true,
                        interactionSource = interactionSource,
                        cursorBrush = SolidColor(CalcTokens.Purple),
                        textStyle = TextStyle(
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = CalcTokens.TextPrimary,
                            textAlign = TextAlign.End,
                            fontFeatureSettings = "tnum"
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = imeAction,
                            autoCorrectEnabled = false
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { onImeAction() },
                            onDone = { onImeAction() }
                        ),
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                if (value.text.isEmpty()) {
                                    Text(
                                        text = "0.00",
                                        fontFamily = ValteSansFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp,
                                        color = CalcTokens.Placeholder,
                                        textAlign = TextAlign.End,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                                inner()
                            }
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = helperText,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.5.sp,
            color = CalcTokens.TextSecondary
        )
    }
}
