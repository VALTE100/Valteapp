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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.domain.BUNDLE_DENOMINATIONS
import com.example.domain.CashCalculator
import com.example.domain.DateUtils
import com.example.domain.EtbFormatter
import com.example.domain.PETTY_DENOMINATIONS
import com.example.ui.ValteUiState
import com.example.ui.theme.ValteSansFamily

private enum class CashCountingStep(val index: Int, val title: String, val helper: String) {
    BUNDLE(0, "Bundle Cash", "One bundle = 1,000 notes."),
    PETTY(1, "Petty Cash", "Individual notes and coins.")
}

@OptIn(ExperimentalFoundationApi::class)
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
    // Keep status bar icons crisp white on the purple wave app bar, restoring on leave.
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
    val reducedMotion = rememberCountingReducedMotion()
    val slide16Px = with(LocalDensity.current) { 16.dp.toPx() }

    var currentStep by rememberSaveable { mutableStateOf(CashCountingStep.BUNDLE) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }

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

    // Pre-split Petty Cash denominations into BIRR (>= 1 ETB) and SANTIM (< 1 ETB).
    val birrDenominations = remember { PETTY_DENOMINATIONS.filter { it.minorValue >= 1_00L } }
    val santimDenominations = remember { PETTY_DENOMINATIONS.filter { it.minorValue < 1_00L } }

    // Focus requesters for fast keyboard-first Next/Done traversal.
    val bundleRequesters = remember { List(BUNDLE_DENOMINATIONS.size) { FocusRequester() } }
    val pettyRequesters = remember { List(PETTY_DENOMINATIONS.size) { FocusRequester() } }

    // Memoised totals updated immediately on every keystroke.
    val bundleTotalMinor = remember(state.bundleCounts) {
        CashCalculator.totalBundleCashMinor(state.bundleCounts)
    }
    val pettyTotalMinor = remember(state.pettyCounts) {
        CashCalculator.totalPettyCashMinor(state.pettyCounts)
    }

    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    Surface(
        modifier = modifier.fillMaxSize(),
        shape = sheetShape,
        color = CountingTokens.Background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CountingTokens.Background)
                .imePadding()
                .navigationBarsPadding()
        ) {
            CountingAppBar(
                title = currentStep.title,
                stepIndex = currentStep.index,
                onBack = handleBack,
                onLoadSample = onLoadSample,
                onClearCounts = { showClearConfirmDialog = true }
            )

            // Branch and working-date card
            Surface(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                shadowElevation = 3.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, CountingTokens.Border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(CountingTokens.Purple50),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "▦",
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 23.sp,
                            color = CountingTokens.Purple600
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${state.branchName}  ·  ${DateUtils.formatDisplayDate(state.workingDate)}",
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = CountingTokens.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = currentStep.helper,
                            fontFamily = ValteSansFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 13.sp,
                            color = CountingTokens.TextSecondary
                        )
                    }
                }
            }

            HorizontalDivider(color = CountingTokens.Border, thickness = 1.dp)

            // Step content area with horizontal 16dp slide + fade between steps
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
                            fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                        } else {
                            (slideInHorizontally(
                                animationSpec = tween(260, easing = CountingTokens.EntranceEasing),
                                initialOffsetX = { enterOffset.toInt() }
                            ) + fadeIn(tween(260, easing = CountingTokens.EntranceEasing))) togetherWith
                                (slideOutHorizontally(
                                    animationSpec = tween(200, easing = CountingTokens.StateEasing),
                                    targetOffsetX = { exitOffset.toInt() }
                                ) + fadeOut(tween(180)))
                        }
                    },
                    label = "cash_counting_step_transition"
                ) { step ->
                    when (step) {
                        CashCountingStep.BUNDLE -> {
                            LazyColumn(
                                modifier = Modifier
                                    .widthIn(max = 560.dp)
                                    .fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 16.dp)
                            ) {
                                itemsIndexed(
                                    items = BUNDLE_DENOMINATIONS,
                                    key = { _, denom -> denom.minorValue }
                                ) { idx, denom ->
                                    val count = state.bundleCounts[denom.minorValue] ?: 0L
                                    val bundleVal = CashCalculator.bundleValueMinor(denom.minorValue)
                                    val rowTotal = CashCalculator.bundleTotalMinor(denom.minorValue, count)
                                    val isLast = idx == BUNDLE_DENOMINATIONS.lastIndex

                                    CountingRowItem(
                                        denomination = denom,
                                        subtitle = "${EtbFormatter.formatCompactNumber(bundleVal)} per bundle",
                                        count = count,
                                        rowTotalMinor = rowTotal,
                                        unitCaption = "bundles",
                                        maxDigits = 6,
                                        showDecimals = true,
                                        isLastRow = isLast,
                                        focusRequester = bundleRequesters[idx],
                                        onNextOrDone = {
                                            if (!isLast) {
                                                bundleRequesters[idx + 1].requestFocus()
                                            } else {
                                                goToStep(CashCountingStep.PETTY)
                                            }
                                        },
                                        onValueChange = { onUpdateBundleCount(denom.minorValue, it) },
                                        onStepDelta = { delta ->
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onStepBundleCount(denom.minorValue, delta)
                                        },
                                        rowHeightDp = 72,
                                        inputTag = "bundle_input_${denom.shortLabel}",
                                        reducedMotion = reducedMotion,
                                        modifier = Modifier.countingRowEntrance(idx, step.index, reducedMotion)
                                    )
                                    if (!isLast) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 24.dp),
                                            color = CountingTokens.Border,
                                            thickness = 1.dp
                                        )
                                    }
                                }
                            }
                        }

                        CashCountingStep.PETTY -> {
                            LazyColumn(
                                modifier = Modifier
                                    .widthIn(max = 560.dp)
                                    .fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 16.dp)
                            ) {
                                stickyHeader(key = "header_birr") {
                                    PettyGroupStickyHeader(title = "BIRR")
                                }
                                itemsIndexed(
                                    items = birrDenominations,
                                    key = { _, denom -> "birr_${denom.minorValue}" }
                                ) { idx, denom ->
                                    val count = state.pettyCounts[denom.minorValue] ?: 0L
                                    val rowTotal = CashCalculator.pettyRowTotalMinor(denom.minorValue, count)

                                    CountingRowItem(
                                        denomination = denom,
                                        subtitle = null,
                                        count = count,
                                        rowTotalMinor = rowTotal,
                                        unitCaption = "qty",
                                        maxDigits = 7,
                                        showDecimals = true,
                                        isLastRow = false,
                                        focusRequester = pettyRequesters[idx],
                                        onNextOrDone = {
                                            pettyRequesters[idx + 1].requestFocus()
                                        },
                                        onValueChange = { onUpdatePettyCount(denom.minorValue, it) },
                                        onStepDelta = { delta ->
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onStepPettyCount(denom.minorValue, delta)
                                        },
                                        rowHeightDp = 64,
                                        inputTag = "petty_input_${denom.shortLabel}",
                                        reducedMotion = reducedMotion,
                                        modifier = Modifier.countingRowEntrance(idx, step.index, reducedMotion)
                                    )
                                    if (idx < birrDenominations.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 24.dp),
                                            color = CountingTokens.Border,
                                            thickness = 1.dp
                                        )
                                    }
                                }

                                stickyHeader(key = "header_santim") {
                                    PettyGroupStickyHeader(title = "SANTIM")
                                }
                                itemsIndexed(
                                    items = santimDenominations,
                                    key = { _, denom -> "santim_${denom.minorValue}" }
                                ) { idx, denom ->
                                    val count = state.pettyCounts[denom.minorValue] ?: 0L
                                    val rowTotal = CashCalculator.pettyRowTotalMinor(denom.minorValue, count)
                                    val globalIdx = birrDenominations.size + idx
                                    val isLast = globalIdx == PETTY_DENOMINATIONS.lastIndex

                                    CountingRowItem(
                                        denomination = denom,
                                        subtitle = null,
                                        count = count,
                                        rowTotalMinor = rowTotal,
                                        unitCaption = "qty",
                                        maxDigits = 7,
                                        showDecimals = true,
                                        isLastRow = isLast,
                                        focusRequester = pettyRequesters[globalIdx],
                                        onNextOrDone = {
                                            if (!isLast) {
                                                pettyRequesters[globalIdx + 1].requestFocus()
                                            } else {
                                                focusManager.clearFocus()
                                                onSaveAndContinue()
                                            }
                                        },
                                        onValueChange = { onUpdatePettyCount(denom.minorValue, it) },
                                        onStepDelta = { delta ->
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onStepPettyCount(denom.minorValue, delta)
                                        },
                                        rowHeightDp = 64,
                                        inputTag = "petty_input_${denom.shortLabel}",
                                        reducedMotion = reducedMotion,
                                        modifier = Modifier.countingRowEntrance(globalIdx, step.index, reducedMotion)
                                    )
                                    if (!isLast) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 24.dp),
                                            color = CountingTokens.Border,
                                            thickness = 1.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Sticky bottom bar stays above keyboard & gesture bar on both steps
            when (currentStep) {
                CashCountingStep.BUNDLE -> {
                    CountingStickyBottomBar(
                        totalLabel = "Total Bundle Cash",
                        totalMinor = bundleTotalMinor,
                        buttonText = "Next: Petty Cash",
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
                        isLoading = state.isBusy,
                        reducedMotion = reducedMotion,
                        buttonTestTag = "counting_save_continue_button",
                        totalTestTag = "total_petty_cash_text",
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

@Composable
private fun PettyGroupStickyHeader(title: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CountingTokens.Purple50)
            .padding(horizontal = 20.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(CountingTokens.Purple600)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            fontFamily = ValteSansFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            letterSpacing = 0.8.sp,
            color = CountingTokens.Purple700
        )
    }
}
