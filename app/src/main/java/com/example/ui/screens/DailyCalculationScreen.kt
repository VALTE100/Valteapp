package com.example.ui.screens

import android.app.Activity
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.R
import com.example.domain.DateUtils
import com.example.domain.EtbFormatter
import com.example.ui.ValteUiState
import com.example.ui.theme.ValteSansFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

// Single source of truth for the accounting sign rule.
private const val CR_SIGN: Long = -1L
private const val DR_SIGN: Long = +1L

private object CalcTokens {
    val Purple700 = Color(0xFF4F25C8)
    val Purple600 = Color(0xFF6A35E0)
    val Purple500 = Color(0xFF7C3AED)
    val Purple400 = Color(0xFFA855F7)
    val Purple50 = Color(0xFFF4F0FF)

    val Canvas = Color(0xFFF7F5FC)
    val Background = Color(0xFFFFFFFF)
    val SurfaceSoft = Color(0xFFFAF8FF)
    val Border = Color(0xFFE6E1F4)
    val InputBorder = Color(0xFFE4DFF2)

    val TextPrimary = Color(0xFF1F2430)
    val TextSecondary = Color(0xFF5B6475)
    val Placeholder = Color(0xFF9AA3B5)

    val Green = Color(0xFF18B89A)
    val GreenLight = Color(0xFFE8F8F3)
    val Red = Color(0xFFE65B62)
    val RedLight = Color(0xFFFFF0F0)

    val EntranceEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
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

        // Normalize leading zeros on integer part ("007" -> "7", "" + "." -> "0.")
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

        // Adjust significant count for any stripped leading zeros / inserted leading "0"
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

@Composable
private fun Modifier.calcEntrance(
    stepIndex: Int,
    reducedMotion: Boolean
): Modifier {
    if (reducedMotion) return this
    val progress = remember { Animatable(0f) }
    val offsetPx = with(LocalDensity.current) { 12.dp.toPx() }
    LaunchedEffect(Unit) {
        delay(stepIndex * 50L)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 350, easing = CalcTokens.EntranceEasing)
        )
    }
    return this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * offsetPx
    }
}

@Composable
fun DailyCalculationScreen(
    state: ValteUiState,
    onBack: () -> Unit,
    onCreditChange: (String) -> Unit,
    onDebitChange: (String) -> Unit,
    onUpdatePreviousBalance: (String) -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    // Ensure status bar icons are crisp WHITE over the purple wave app bar, restoring on leave.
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
    var prevDialogText by remember { mutableStateOf("") }

    // Restore persisted CR and DR inputs from working_state so navigation or restart never wipes them.
    var crField by remember {
        val formatted = CurrencyInputFormatter.formatInput(
            CurrencyInputFormatter.toRawPlain(state.creditMinor),
            CurrencyInputFormatter.toRawPlain(state.creditMinor).length
        )
        mutableStateOf(TextFieldValue(formatted.text, TextRange(formatted.text.length)))
    }
    var drField by remember {
        val formatted = CurrencyInputFormatter.formatInput(
            CurrencyInputFormatter.toRawPlain(state.debitMinor),
            CurrencyInputFormatter.toRawPlain(state.debitMinor).length
        )
        mutableStateOf(TextFieldValue(formatted.text, TextRange(formatted.text.length)))
    }

    LaunchedEffect(state.creditMinor) {
        if (CurrencyInputFormatter.parseToMinor(crField.text) != state.creditMinor) {
            val formatted = CurrencyInputFormatter.formatInput(
                CurrencyInputFormatter.toRawPlain(state.creditMinor),
                CurrencyInputFormatter.toRawPlain(state.creditMinor).length
            )
            crField = TextFieldValue(formatted.text, TextRange(formatted.text.length))
        }
    }
    LaunchedEffect(state.debitMinor) {
        if (CurrencyInputFormatter.parseToMinor(drField.text) != state.debitMinor) {
            val formatted = CurrencyInputFormatter.formatInput(
                CurrencyInputFormatter.toRawPlain(state.debitMinor),
                CurrencyInputFormatter.toRawPlain(state.debitMinor).length
            )
            drField = TextFieldValue(formatted.text, TextRange(formatted.text.length))
        }
    }

    val creditMinor = remember(crField.text) { CurrencyInputFormatter.parseToMinor(crField.text) }
    val debitMinor = remember(drField.text) { CurrencyInputFormatter.parseToMinor(drField.text) }

    val calculatedBalanceMinor = remember(state.previousEndingBalanceMinor, creditMinor, debitMinor) {
        state.previousEndingBalanceMinor + (CR_SIGN * creditMinor) + (DR_SIGN * debitMinor)
    }
    val isNegativeBalance = calculatedBalanceMinor < 0L

    // Smooth 300ms counter for Calculated Balance (exact Long interpolation, zero Float rounding).
    val animatedBalance = if (reducedMotion) {
        calculatedBalanceMinor
    } else {
        var fromMinor by remember { mutableStateOf(calculatedBalanceMinor) }
        var activeTarget by remember { mutableStateOf(calculatedBalanceMinor) }
        val progress = remember { Animatable(1f) }
        LaunchedEffect(calculatedBalanceMinor) {
            if (calculatedBalanceMinor != activeTarget) {
                fromMinor = (fromMinor + ((activeTarget - fromMinor) * progress.value.toDouble())).toLong()
                activeTarget = calculatedBalanceMinor
                progress.snapTo(0f)
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 300, easing = CalcTokens.StateEasing)
                )
            }
        }
        if (progress.value >= 1f) {
            calculatedBalanceMinor
        } else {
            (fromMinor + ((calculatedBalanceMinor - fromMinor) * progress.value.toDouble())).toLong()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(CalcTokens.Canvas)
    ) {
        val screenWidthDp = maxWidth.value

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
        ) {
            // 1. Compact purple gradient wave app bar
            DailyCalcAppBar(
                title = stringResource(R.string.label_daily_calculation),
                onBack = onBack
            )

            // Main scrollable body (fits without scrolling on 360x800 when keyboard is closed)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 500.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    // 2. Quiet branch + date pill chip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .calcEntrance(0, reducedMotion),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.branchName,
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = CalcTokens.TextSecondary
                        )
                        Surface(
                            modifier = Modifier.height(32.dp),
                            shape = RoundedCornerShape(percent = 50),
                            color = CalcTokens.Purple50
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = DateUtils.formatDisplayDate(state.workingDate),
                                    fontFamily = ValteSansFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = CalcTokens.Purple600
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // 3. Read-only Previous Ending Balance row (no border box, small lock icon, hairline below)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .calcEntrance(1, reducedMotion)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.label_previous_ending_balance),
                                    fontFamily = ValteSansFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = CalcTokens.TextSecondary
                                )
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = "Opening balance",
                                    tint = CalcTokens.TextSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    prevDialogText = CurrencyInputFormatter.toRawPlain(state.previousEndingBalanceMinor)
                                    showEditPrevDialog = true
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("calc_edit_previous_balance_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit previous ending balance",
                                    tint = CalcTokens.Purple600,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = EtbFormatter.format(state.previousEndingBalanceMinor),
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = CalcTokens.TextPrimary,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            modifier = Modifier.testTag("calc_previous_balance_text")
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(thickness = 1.dp, color = CalcTokens.Border)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 4a. FIRST: Today's DR (Debit) input (+ Adds)
                    MoneyEntryField(
                        label = stringResource(R.string.label_todays_dr),
                        badgeText = "+ Adds",
                        badgeTextColor = CalcTokens.Green,
                        badgeBgColor = CalcTokens.GreenLight,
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
                        clearTag = "calc_debit_clear",
                        modifier = Modifier.calcEntrance(2, reducedMotion)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // 4b. NEXT: Today's CR (Credit) input (- Subtracts)
                    MoneyEntryField(
                        label = stringResource(R.string.label_todays_cr),
                        badgeText = "- Subtracts",
                        badgeTextColor = CalcTokens.TextSecondary,
                        badgeBgColor = CalcTokens.Purple50,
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
                        clearTag = "calc_credit_clear",
                        modifier = Modifier.calcEntrance(3, reducedMotion)
                    )

                    // Inline negative-balance validation error under CR
                    AnimatedVisibility(
                        visible = isNegativeBalance,
                        enter = expandVertically(tween(200, easing = CalcTokens.EntranceEasing)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(160)) + fadeOut(tween(140))
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .semantics { liveRegion = LiveRegionMode.Polite }
                                .testTag("calc_negative_error"),
                            shape = RoundedCornerShape(12.dp),
                            color = CalcTokens.RedLight
                        ) {
                            Text(
                                text = "CR is higher than the available balance.",
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                color = CalcTokens.Red,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // 5. Calculated Ending Balance card with live Previous + DR - CR breakdown
                    CalculatedBalanceBlock(
                        previousBalanceMinor = state.previousEndingBalanceMinor,
                        debitMinor = debitMinor,
                        creditMinor = creditMinor,
                        balanceMinor = animatedBalance,
                        isNegative = isNegativeBalance,
                        availableWidthDp = screenWidthDp,
                        modifier = Modifier.calcEntrance(4, reducedMotion)
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            // 6. Sticky white bottom Continue bar above keyboard & gesture bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 16.dp,
                        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                        ambientColor = CalcTokens.Purple700.copy(alpha = 0.09f),
                        spotColor = CalcTokens.Purple700.copy(alpha = 0.12f)
                    )
                    .background(
                        color = CalcTokens.Background,
                        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                    )
                    .padding(horizontal = 24.dp, vertical = 16.dp)
                    .calcEntrance(5, reducedMotion)
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 500.dp)
                        .fillMaxWidth()
                        .align(Alignment.Center)
                ) {
                    CalcContinuePillButton(
                        text = if (state.isBusy) "Saving..." else stringResource(R.string.action_continue),
                        enabled = !isNegativeBalance && !state.isBusy,
                        focusRequester = continueFocusRequester,
                        onClick = onContinue
                    )
                }
            }
        }
    }

    if (showEditPrevDialog) {
        AlertDialog(
            onDismissRequest = { showEditPrevDialog = false },
            containerColor = CalcTokens.Background,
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
                    value = prevDialogText,
                    onValueChange = { incoming ->
                        prevDialogText = incoming.filter { it.isDigit() || it == '.' }
                    },
                    label = { Text("Amount (ETB)") },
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
                        val minor = CurrencyInputFormatter.parseToMinor(prevDialogText)
                        onUpdatePreviousBalance(CurrencyInputFormatter.toRawPlain(minor))
                        showEditPrevDialog = false
                    },
                    modifier = Modifier.testTag("calc_previous_balance_dialog_save")
                ) {
                    Text(
                        text = "Save",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Bold,
                        color = CalcTokens.Purple600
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

@Composable
private fun DailyCalcAppBar(
    title: String,
    onBack: () -> Unit
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(CalcTokens.Canvas)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(statusTop + 74.dp)
        ) {
            val w = size.width
            val h = size.height
            val backWave = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.88f)
                cubicTo(w * 0.68f, h * 1.07f, w * 0.30f, h * 0.78f, 0f, h * 0.94f)
                close()
            }
            drawPath(backWave, color = CalcTokens.Purple500.copy(alpha = 0.14f))

            val wave = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.80f)
                cubicTo(w * 0.68f, h * 1.01f, w * 0.30f, h * 0.72f, 0f, h * 0.88f)
                close()
            }
            drawPath(
                path = wave,
                brush = Brush.linearGradient(
                    colors = listOf(
                        CalcTokens.Purple700,
                        CalcTokens.Purple600,
                        CalcTokens.Purple500,
                        CalcTokens.Purple400
                    ),
                    start = Offset.Zero,
                    end = Offset(w, h)
                )
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = w * 0.32f,
                center = Offset(w * 0.90f, h * 0.22f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.12f),
                radius = w * 0.21f,
                center = Offset(w * 0.90f, h * 0.22f),
                style = Stroke(width = 1.2.dp.toPx())
            )
            val dotSpacing = 14.dp.toPx()
            for (r in 0 until 2) {
                for (c in 0 until 5) {
                    drawCircle(
                        color = Color.White.copy(alpha = (0.20f - c * 0.03f).coerceAtLeast(0.05f)),
                        radius = 1.4.dp.toPx(),
                        center = Offset(w * 0.72f + c * dotSpacing, statusTop.toPx() + 14.dp.toPx() + r * dotSpacing)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = statusTop, bottom = 14.dp, start = 4.dp, end = 16.dp)
                .height(52.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("header_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
            Text(
                text = title,
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = Color.White
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MoneyEntryField(
    label: String,
    badgeText: String,
    badgeTextColor: Color,
    badgeBgColor: Color,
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
            // Place caret at end when focused.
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
            isFocused -> CalcTokens.Purple500
            isFilled -> CalcTokens.Purple500.copy(alpha = 0.40f)
            else -> CalcTokens.InputBorder
        },
        animationSpec = tween(durationMillis = 150, easing = CalcTokens.StateEasing),
        label = "calc_field_border"
    )
    val ringColor = when {
        isError -> CalcTokens.Red.copy(alpha = 0.18f)
        isFocused -> CalcTokens.Purple500.copy(alpha = 0.20f)
        else -> Color.Transparent
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
    ) {
        // Label + semantic sign badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = CalcTokens.TextPrimary
            )
            Surface(
                shape = RoundedCornerShape(percent = 50),
                color = badgeBgColor
            ) {
                Text(
                    text = badgeText,
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = badgeTextColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 3dp focus ring wrapper around 64dp white rounded-16 field
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(width = 3.dp, color = ringColor, shape = RoundedCornerShape(19.dp))
                .padding(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CalcTokens.Background)
                    .border(
                        width = if (isFocused || isError) 1.5.dp else 1.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(16.dp)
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
                                    .background(CalcTokens.Purple50),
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
                            cursorBrush = SolidColor(CalcTokens.Purple600),
                            textStyle = TextStyle(
                                fontFamily = ValteSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 23.sp,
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
                                            fontSize = 23.sp,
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
        }
    }
}

@Composable
private fun CalculatedBalanceBlock(
    previousBalanceMinor: Long,
    debitMinor: Long,
    creditMinor: Long,
    balanceMinor: Long,
    isNegative: Boolean,
    availableWidthDp: Float,
    modifier: Modifier = Modifier
) {
    val resultColor by animateColorAsState(
        targetValue = if (isNegative) CalcTokens.Red else CalcTokens.Purple700,
        animationSpec = tween(durationMillis = 180, easing = CalcTokens.StateEasing),
        label = "calc_result_color"
    )
    val absMinor = abs(balanceMinor)
    val sign = if (balanceMinor < 0L) "-" else ""
    val formattedNumber = EtbFormatter.format(absMinor, includeCurrency = false)

    val charCount = formattedNumber.length + sign.length
    val widthFactor = ((availableWidthDp - 88f) / 280f).coerceIn(0.84f, 1.0f)
    val lenFactor = when {
        charCount >= 14 -> 0.72f
        charCount >= 12 -> 0.80f
        charCount >= 10 -> 0.89f
        else -> 1.0f
    }
    val scale = (widthFactor * lenFactor).coerceIn(0.66f, 1.0f)

    val cardShape = RoundedCornerShape(22.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = cardShape,
                ambientColor = if (isNegative) CalcTokens.Red.copy(alpha = 0.12f) else CalcTokens.Purple700.copy(alpha = 0.07f),
                spotColor = if (isNegative) CalcTokens.Red.copy(alpha = 0.16f) else CalcTokens.Purple700.copy(alpha = 0.12f)
            )
            .semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Polite
                contentDescription = "Calculated ending balance, ${sign}ETB $formattedNumber"
            },
        shape = cardShape,
        color = CalcTokens.Background,
        border = BorderStroke(1.dp, if (isNegative) CalcTokens.Red.copy(alpha = 0.35f) else CalcTokens.Border)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .background(
                        brush = if (isNegative) {
                            Brush.horizontalGradient(listOf(CalcTokens.Red, Color(0xFFFF8A90)))
                        } else {
                            Brush.horizontalGradient(
                                listOf(CalcTokens.Purple700, CalcTokens.Purple500, CalcTokens.Purple400)
                            )
                        }
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.label_calculated_ending_balance),
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = CalcTokens.TextSecondary
                )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (20f * scale).sp,
                            color = if (isNegative) CalcTokens.Red else CalcTokens.TextSecondary
                        )
                    ) {
                        append("${sign}ETB ")
                    }
                    withStyle(
                        SpanStyle(
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (36f * scale).sp,
                            color = resultColor,
                            letterSpacing = (-0.6f * scale).sp,
                            fontFeatureSettings = "tnum"
                        )
                    ) {
                        append(formattedNumber)
                    }
                },
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("calc_result_balance_text")
            )

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(thickness = 1.dp, color = CalcTokens.Border)
            Spacer(modifier = Modifier.height(12.dp))

            // Compact live formula breakdown in exact Previous + DR - CR order
            CalcBreakdownRow(
                label = "Previous Ending Balance",
                amountText = EtbFormatter.format(previousBalanceMinor),
                amountColor = CalcTokens.TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            CalcBreakdownRow(
                label = "+ Today's DR",
                amountText = if (debitMinor > 0L) "+${EtbFormatter.format(debitMinor)}" else EtbFormatter.format(0L),
                amountColor = if (debitMinor > 0L) CalcTokens.Green else CalcTokens.TextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            CalcBreakdownRow(
                label = "- Today's CR",
                amountText = if (creditMinor > 0L) "-${EtbFormatter.format(creditMinor)}" else EtbFormatter.format(0L),
                amountColor = if (creditMinor > 0L) CalcTokens.Red else CalcTokens.TextSecondary
            )
            }
        }
    }
}

@Composable
private fun CalcBreakdownRow(
    label: String,
    amountText: String,
    amountColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            color = CalcTokens.TextSecondary
        )
        Text(
            text = amountText,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = amountColor,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1
        )
    }
}

@Composable
private fun CalcContinuePillButton(
    text: String,
    enabled: Boolean,
    focusRequester: FocusRequester,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "calc_continue_scale"
    )
    val pillShape = RoundedCornerShape(percent = 50)
    val ringColor = if (focused && enabled) CalcTokens.Purple500.copy(alpha = 0.25f) else Color.Transparent

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 3.dp, color = ringColor, shape = pillShape)
            .padding(3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(
                    elevation = if (enabled) 12.dp else 0.dp,
                    shape = pillShape,
                    ambientColor = CalcTokens.Purple500.copy(alpha = 0.25f),
                    spotColor = CalcTokens.Purple500.copy(alpha = 0.28f)
                )
                .clip(pillShape)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = if (enabled) {
                            listOf(
                                CalcTokens.Purple700,
                                CalcTokens.Purple600,
                                CalcTokens.Purple500,
                                CalcTokens.Purple400
                            )
                        } else {
                            listOf(
                                CalcTokens.Purple500.copy(alpha = 0.38f),
                                CalcTokens.Purple400.copy(alpha = 0.38f)
                            )
                        }
                    )
                )
                .focusRequester(focusRequester)
                .focusable(interactionSource = interactionSource)
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = interactionSource,
                    indication = ripple(color = Color.White),
                    onClick = onClick
                )
                .testTag("calc_continue_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                fontFamily = ValteSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                color = Color.White
            )
        }
    }
}
