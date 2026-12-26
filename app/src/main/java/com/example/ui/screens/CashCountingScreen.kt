package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.domain.BUNDLE_DENOMINATIONS
import com.example.domain.CashCalculator
import com.example.domain.DateUtils
import com.example.domain.EtbFormatter
import com.example.domain.PETTY_DENOMINATIONS
import com.example.ui.ValteUiState
import com.example.ui.theme.ValteSansFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class CashCountingStep(
    val index: Int,
    val title: String,
    val helper: String,
    val quantityColumnLabel: String
) {
    BUNDLE(0, "Bundle Cash", "One bundle = 1,000 notes.", "Bundles"),
    PETTY(1, "Petty Cash", "Individual notes and coins.", "Quantity")
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun CashCountingScreen(
    state: ValteUiState,
    onBack: () -> Unit,
    onUpdateBundleCount: (Long, String) -> Unit,
    onStepBundleCount: (Long, Long) -> Unit,
    onUpdatePettyCount: (Long, String) -> Unit,
    onStepPettyCount: (Long, Long) -> Unit,
    onClearCounts: () -> Unit,
    onLoadSample: () -> Unit,
    onSaveAndContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Keep status bar icons crisp white on the purple gradient app bar, restoring on leave.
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

    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberCountingReducedMotion()
    val slide16Px = with(LocalDensity.current) { 16.dp.toPx() }

    var currentStep by rememberSaveable { mutableStateOf(CashCountingStep.BUNDLE) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }

    val bundleListState = rememberLazyListState()
    val pettyListState = rememberLazyListState()

    val goToStep: (CashCountingStep) -> Unit = { target ->
        if (target != currentStep) {
            focusManager.clearFocus()
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            currentStep = target
        }
    }

    // Back arrow & system Back step backwards smoothly and always preserve entered values.
    val handleBack: () -> Unit = {
        focusManager.clearFocus()
        when (currentStep) {
            CashCountingStep.BUNDLE -> onBack()
            CashCountingStep.PETTY -> goToStep(CashCountingStep.BUNDLE)
        }
    }
    BackHandler(onBack = handleBack)

    // Smoothly scroll so the focused row sits as the SECOND visible row,
    // keeping upcoming rows visible above the keyboard and bottom bar.
    val scrollRowToSecond: (LazyListState, Int) -> Unit = { listState, itemIndex ->
        scope.launch {
            delay(120L)
            val targetIndex = (itemIndex - 1).coerceAtLeast(0)
            if (reducedMotion) {
                listState.scrollToItem(targetIndex)
            } else {
                listState.animateScrollToItem(targetIndex)
            }
        }
    }

    // Pre-split Petty Cash denominations into BIRR (>= 1 ETB) and SANTIM (< 1 ETB).
    val birrDenominations = remember { PETTY_DENOMINATIONS.filter { it.minorValue >= 1_00L } }
    val santimDenominations = remember { PETTY_DENOMINATIONS.filter { it.minorValue < 1_00L } }

    // Focus requesters for keyboard-first Next/Done traversal (no auto-focus on first entry).
    val bundleRequesters = remember { List(BUNDLE_DENOMINATIONS.size) { FocusRequester() } }
    val pettyRequesters = remember { List(PETTY_DENOMINATIONS.size) { FocusRequester() } }
    val saveContinueFocusRequester = remember { FocusRequester() }

    // Memoised totals & group subtotals updated immediately on every keystroke in integer minor units.
    val bundleTotalMinor = remember(state.bundleCounts) {
        CashCalculator.totalBundleCashMinor(state.bundleCounts)
    }
    val pettyTotalMinor = remember(state.pettyCounts) {
        CashCalculator.totalPettyCashMinor(state.pettyCounts)
    }
    val birrSubtotalMinor = remember(state.pettyCounts, birrDenominations) {
        birrDenominations.sumOf { denom ->
            CashCalculator.pettyRowTotalMinor(denom.minorValue, state.pettyCounts[denom.minorValue] ?: 0L)
        }
    }
    val santimSubtotalMinor = remember(state.pettyCounts, santimDenominations) {
        santimDenominations.sumOf { denom ->
            CashCalculator.pettyRowTotalMinor(denom.minorValue, state.pettyCounts[denom.minorValue] ?: 0L)
        }
    }
    val bundleFilledCount = remember(state.bundleCounts) {
        BUNDLE_DENOMINATIONS.count { (state.bundleCounts[it.minorValue] ?: 0L) > 0L }
    }
    val pettyFilledCount = remember(state.pettyCounts) {
        PETTY_DENOMINATIONS.count { (state.pettyCounts[it.minorValue] ?: 0L) > 0L }
    }

    val formattedDate = remember(state.workingDate) {
        DateUtils.formatDisplayDate(state.workingDate)
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = CountingTokens.Canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CountingTokens.Canvas)
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
        ) {
            CountingAppBar(
                title = currentStep.title,
                stepIndex = currentStep.index,
                reducedMotion = reducedMotion,
                onBack = handleBack,
                onLoadSample = onLoadSample,
                onClearCounts = { showClearConfirmDialog = true }
            )

            // Step content area: slide 16dp + fade, 300ms, cubic-bezier(0.22, 1, 0.36, 1)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        val forward = targetState.index > initialState.index
                        val enterOffset = if (forward) slide16Px else -slide16Px
                        val exitOffset = if (forward) -slide16Px else slide16Px
                        if (reducedMotion) {
                            fadeIn(tween(100)) togetherWith fadeOut(tween(100))
                        } else {
                            (slideInHorizontally(
                                animationSpec = tween(300, easing = CountingTokens.EntranceEasing),
                                initialOffsetX = { enterOffset.toInt() }
                            ) + fadeIn(tween(300, easing = CountingTokens.EntranceEasing))) togetherWith
                                (slideOutHorizontally(
                                    animationSpec = tween(300, easing = CountingTokens.EntranceEasing),
                                    targetOffsetX = { exitOffset.toInt() }
                                ) + fadeOut(tween(220, easing = CountingTokens.StateEasing)))
                        }
                    },
                    label = "cash_counting_step_transition"
                ) { step ->
                    when (step) {
                        CashCountingStep.BUNDLE -> {
                            LazyColumn(
                                state = bundleListState,
                                modifier = Modifier
                                    .widthIn(max = 560.dp)
                                    .fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 12.dp)
                            ) {
                                // Index 0: scrolling context block with live counted badge
                                item(key = "bundle_context") {
                                    CountingContextBlock(
                                        branchName = state.branchName,
                                        formattedDate = formattedDate,
                                        helperText = step.helper,
                                        filledCount = bundleFilledCount,
                                        totalRows = BUNDLE_DENOMINATIONS.size
                                    )
                                }
                                // Index 1: scrolling banking-ledger column header
                                item(key = "bundle_columns") {
                                    CountingColumnHeaderRow(quantityLabel = step.quantityColumnLabel)
                                }
                                // Indices 2..6: Bundle denomination rows (64dp min height)
                                itemsIndexed(
                                    items = BUNDLE_DENOMINATIONS,
                                    key = { _, denom -> "bundle_${denom.minorValue}" }
                                ) { idx, denom ->
                                    val count = state.bundleCounts[denom.minorValue] ?: 0L
                                    val bundleVal = CashCalculator.bundleValueMinor(denom.minorValue)
                                    val rowTotal = CashCalculator.bundleTotalMinor(denom.minorValue, count)
                                    val isLast = idx == BUNDLE_DENOMINATIONS.lastIndex
                                    val listItemIndex = idx + 2

                                    CountingRowItem(
                                        denomination = denom,
                                        subtitle = "${EtbFormatter.formatCompactNumber(bundleVal)} per bundle",
                                        count = count,
                                        rowTotalMinor = rowTotal,
                                        unitLabel = "bundles",
                                        maxDigits = 6,
                                        isLastRow = false, // Last Bundle row shows Next and goes to Petty Cash
                                        isAlternateRow = idx % 2 == 1,
                                        focusRequester = bundleRequesters[idx],
                                        onFocused = { scrollRowToSecond(bundleListState, listItemIndex) },
                                        onNextOrDone = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (!isLast) {
                                                bundleRequesters[idx + 1].requestFocus()
                                            } else {
                                                goToStep(CashCountingStep.PETTY)
                                            }
                                        },
                                        onValueChange = { onUpdateBundleCount(denom.minorValue, it) },
                                        rowMinHeightDp = 64,
                                        inputTag = "bundle_input_${denom.shortLabel}",
                                        reducedMotion = reducedMotion,
                                        modifier = Modifier.countingRowEntrance(idx, step.index, reducedMotion)
                                    )
                                    HorizontalDivider(
                                        modifier = if (!isLast) Modifier.padding(horizontal = 16.dp) else Modifier,
                                        color = if (isLast) CountingTokens.TableBorder else CountingTokens.Border,
                                        thickness = 1.dp
                                    )
                                }
                            }
                        }

                        CashCountingStep.PETTY -> {
                            LazyColumn(
                                state = pettyListState,
                                modifier = Modifier
                                    .widthIn(max = 560.dp)
                                    .fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 12.dp)
                            ) {
                                // Index 0: scrolling context block with live counted badge
                                item(key = "petty_context") {
                                    CountingContextBlock(
                                        branchName = state.branchName,
                                        formattedDate = formattedDate,
                                        helperText = step.helper,
                                        filledCount = pettyFilledCount,
                                        totalRows = PETTY_DENOMINATIONS.size
                                    )
                                }
                                // Index 1: scrolling banking-ledger column header
                                item(key = "petty_columns") {
                                    CountingColumnHeaderRow(quantityLabel = step.quantityColumnLabel)
                                }
                                // Index 2: inline (non-sticky) BIRR group label with live subtotal
                                item(key = "header_birr") {
                                    PettyGroupInlineHeader(
                                        title = "BIRR",
                                        subtotalMinor = birrSubtotalMinor,
                                        reducedMotion = reducedMotion
                                    )
                                }
                                // Indices 3..8: BIRR rows (56dp min height)
                                itemsIndexed(
                                    items = birrDenominations,
                                    key = { _, denom -> "birr_${denom.minorValue}" }
                                ) { idx, denom ->
                                    val count = state.pettyCounts[denom.minorValue] ?: 0L
                                    val rowTotal = CashCalculator.pettyRowTotalMinor(denom.minorValue, count)
                                    val listItemIndex = idx + 3
                                    val isGroupEnd = idx == birrDenominations.lastIndex

                                    CountingRowItem(
                                        denomination = denom,
                                        subtitle = null,
                                        count = count,
                                        rowTotalMinor = rowTotal,
                                        unitLabel = "quantity",
                                        maxDigits = 7,
                                        isLastRow = false,
                                        isAlternateRow = idx % 2 == 1,
                                        focusRequester = pettyRequesters[idx],
                                        onFocused = { scrollRowToSecond(pettyListState, listItemIndex) },
                                        onNextOrDone = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            pettyRequesters[idx + 1].requestFocus()
                                        },
                                        onValueChange = { onUpdatePettyCount(denom.minorValue, it) },
                                        rowMinHeightDp = 56,
                                        inputTag = "petty_input_${denom.shortLabel}",
                                        reducedMotion = reducedMotion,
                                        modifier = Modifier.countingRowEntrance(idx, step.index, reducedMotion)
                                    )
                                    HorizontalDivider(
                                        modifier = if (!isGroupEnd) Modifier.padding(horizontal = 16.dp) else Modifier,
                                        color = if (isGroupEnd) CountingTokens.TableBorder else CountingTokens.Border,
                                        thickness = 1.dp
                                    )
                                }

                                // Index 9: inline (non-sticky) SANTIM group label with live subtotal
                                item(key = "header_santim") {
                                    PettyGroupInlineHeader(
                                        title = "SANTIM",
                                        subtotalMinor = santimSubtotalMinor,
                                        reducedMotion = reducedMotion
                                    )
                                }
                                // Indices 10..14: SANTIM rows (56dp min height)
                                itemsIndexed(
                                    items = santimDenominations,
                                    key = { _, denom -> "santim_${denom.minorValue}" }
                                ) { idx, denom ->
                                    val count = state.pettyCounts[denom.minorValue] ?: 0L
                                    val rowTotal = CashCalculator.pettyRowTotalMinor(denom.minorValue, count)
                                    val globalIdx = birrDenominations.size + idx
                                    val isLast = globalIdx == PETTY_DENOMINATIONS.lastIndex
                                    val listItemIndex = idx + 10

                                    CountingRowItem(
                                        denomination = denom,
                                        subtitle = null,
                                        count = count,
                                        rowTotalMinor = rowTotal,
                                        unitLabel = "quantity",
                                        maxDigits = 7,
                                        isLastRow = isLast, // Done on last Petty row focuses Save & Continue (no auto-nav)
                                        isAlternateRow = idx % 2 == 1,
                                        focusRequester = pettyRequesters[globalIdx],
                                        onFocused = { scrollRowToSecond(pettyListState, listItemIndex) },
                                        onNextOrDone = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (!isLast) {
                                                pettyRequesters[globalIdx + 1].requestFocus()
                                            } else {
                                                keyboardController?.hide()
                                                scope.launch {
                                                    delay(80L)
                                                    saveContinueFocusRequester.requestFocus()
                                                }
                                            }
                                        },
                                        onValueChange = { onUpdatePettyCount(denom.minorValue, it) },
                                        rowMinHeightDp = 56,
                                        inputTag = "petty_input_${denom.shortLabel}",
                                        reducedMotion = reducedMotion,
                                        modifier = Modifier.countingRowEntrance(globalIdx, step.index, reducedMotion)
                                    )
                                    HorizontalDivider(
                                        modifier = if (!isLast) Modifier.padding(horizontal = 16.dp) else Modifier,
                                        color = if (isLast) CountingTokens.TableBorder else CountingTokens.Border,
                                        thickness = 1.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Compact 72dp bottom bar stays directly above the keyboard / nav bar on both steps
            when (currentStep) {
                CashCountingStep.BUNDLE -> {
                    CountingStickyBottomBar(
                        totalLabel = "Total Bundle Cash",
                        totalMinor = bundleTotalMinor,
                        buttonText = "Next: Petty Cash",
                        buttonIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                        reducedMotion = reducedMotion,
                        buttonTestTag = "counting_next_petty_button",
                        totalTestTag = "total_bundle_cash_text",
                        onButtonClick = { goToStep(CashCountingStep.PETTY) }
                    )
                }

                CashCountingStep.PETTY -> {
                    CountingStickyBottomBar(
                        totalLabel = "Total Petty Cash",
                        totalMinor = pettyTotalMinor,
                        buttonText = "Save & Continue",
                        buttonIcon = Icons.Rounded.Check,
                        isLoading = state.isBusy,
                        reducedMotion = reducedMotion,
                        buttonTestTag = "counting_save_continue_button",
                        totalTestTag = "total_petty_cash_text",
                        buttonFocusRequester = saveContinueFocusRequester,
                        onButtonClick = {
                            focusManager.clearFocus()
                            onSaveAndContinue()
                        }
                    )
                }
            }
        }
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = "Clear all counts?",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.Bold,
                    color = CountingTokens.TextPrimary
                )
            },
            text = {
                Text(
                    text = "This resets all bundle and petty cash quantities in your working table to zero. Saved daily history will not be affected.",
                    fontFamily = ValteSansFamily,
                    color = CountingTokens.TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirmDialog = false
                        onClearCounts()
                    }
                ) {
                    Text(
                        text = "Clear",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Bold,
                        color = CountingTokens.Red
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text(
                        text = "Cancel",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = CountingTokens.Purple600
                    )
                }
            }
        )
    }
}
