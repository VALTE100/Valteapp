package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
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
import com.example.ui.components.CashBookPreviewSheet
import com.example.ui.theme.ValteSansFamily
import kotlinx.coroutines.delay

private enum class CashCountingStep(
    val index: Int,
    val title: String,
    val denominationColumnLabel: String,
    val quantityColumnLabel: String,
    val amountColumnLabel: String
) {
    BUNDLE(0, "Bundle Cash", "Note", "Bundles", "Total Amount"),
    PETTY(1, "Petty Cash", "Denomination", "Quantity", "Amount")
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
    onSaveAndContinue: () -> Unit,
    onFeedback: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Keep status bar icons crisp white on the solid #6D28D9 header.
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

    val density = LocalDensity.current
    // Must be read OUTSIDE windowInsetsPadding(WindowInsets.ime) so it never gets consumed to 0.
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val isKeyboardOpen = imeBottomPx > 0
    val scrollMarginPx = with(density) { 8.dp.roundToPx() }

    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()

    var currentStep by rememberSaveable { mutableStateOf(CashCountingStep.BUNDLE) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var showPreviewSheet by remember { mutableStateOf(false) }

    val bundleListState = rememberLazyListState()
    val pettyListState = rememberLazyListState()

    var focusedBundleItemIndex by remember { mutableStateOf<Int?>(null) }
    var focusedPettyItemIndex by remember { mutableStateOf<Int?>(null) }

    val keepFocusedRowVisible: suspend (LazyListState, Int) -> Unit = { listState, itemIndex ->
        withFrameNanos { }
        val layoutInfo = listState.layoutInfo
        val itemInfo = layoutInfo.visibleItemsInfo.find { it.index == itemIndex }
        val viewportStart = layoutInfo.viewportStartOffset
        val viewportEnd = layoutInfo.viewportEndOffset
        if (itemInfo == null) {
            listState.animateScrollToItem(itemIndex)
        } else {
            val itemTop = itemInfo.offset
            val itemBottom = itemInfo.offset + itemInfo.size
            when {
                itemBottom + scrollMarginPx > viewportEnd -> {
                    listState.animateScrollBy((itemBottom + scrollMarginPx - viewportEnd).toFloat())
                }
                itemTop - scrollMarginPx < viewportStart -> {
                    listState.animateScrollBy((itemTop - scrollMarginPx - viewportStart).toFloat())
                }
            }
        }
    }

    LaunchedEffect(focusedBundleItemIndex, imeBottomPx, currentStep) {
        if (currentStep == CashCountingStep.BUNDLE) {
            val idx = focusedBundleItemIndex ?: return@LaunchedEffect
            delay(80L)
            keepFocusedRowVisible(bundleListState, idx)
        }
    }

    LaunchedEffect(focusedPettyItemIndex, imeBottomPx, currentStep) {
        if (currentStep == CashCountingStep.PETTY) {
            val idx = focusedPettyItemIndex ?: return@LaunchedEffect
            delay(80L)
            keepFocusedRowVisible(pettyListState, idx)
        }
    }

    val focusRowSafely: (LazyListState, Int, FocusRequester) -> Unit = { listState, itemIndex, requester ->
        coroutineScope.launch {
            if (listState.layoutInfo.visibleItemsInfo.none { it.index == itemIndex }) {
                listState.animateScrollToItem(itemIndex)
                withFrameNanos { }
            }
            runCatching {
                requester.requestFocus()
                keyboardController?.show()
            }
        }
    }

    val goToStep: (CashCountingStep) -> Unit = { target ->
        if (target != currentStep) {
            focusManager.clearFocus()
            keyboardController?.hide()
            focusedBundleItemIndex = null
            focusedPettyItemIndex = null
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            currentStep = target
        }
    }

    val handleBack: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
        when (currentStep) {
            CashCountingStep.BUNDLE -> onBack()
            CashCountingStep.PETTY -> goToStep(CashCountingStep.BUNDLE)
        }
    }
    BackHandler(onBack = handleBack)

    val birrCount = remember { PETTY_DENOMINATIONS.count { it.minorValue >= 1_00L } }
    val bundleRequesters = remember { List(BUNDLE_DENOMINATIONS.size) { FocusRequester() } }
    val pettyRequesters = remember { List(PETTY_DENOMINATIONS.size) { FocusRequester() } }

    val bundleTotalMinor = remember(state.bundleCounts) {
        CashCalculator.totalBundleCashMinor(state.bundleCounts)
    }
    val pettyTotalMinor = remember(state.pettyCounts) {
        CashCalculator.totalPettyCashMinor(state.pettyCounts)
    }
    val birrSubtotalMinor = remember(state.pettyCounts) {
        PETTY_DENOMINATIONS.filter { it.minorValue >= 1_00L }.sumOf { denom ->
            CashCalculator.pettyRowTotalMinor(denom.minorValue, state.pettyCounts[denom.minorValue] ?: 0L)
        }
    }
    val santimSubtotalMinor = remember(state.pettyCounts) {
        PETTY_DENOMINATIONS.filter { it.minorValue < 1_00L }.sumOf { denom ->
            CashCalculator.pettyRowTotalMinor(denom.minorValue, state.pettyCounts[denom.minorValue] ?: 0L)
        }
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
                onBack = handleBack,
                onOpenPreview = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    showPreviewSheet = true
                },
                onClearCounts = { showClearConfirmDialog = true }
            )

            when (currentStep) {
                CashCountingStep.BUNDLE -> {
                    CountingInfoLine(
                        leftText = "${state.branchName} · $formattedDate",
                        rightText = "1 bundle = 1,000 notes"
                    )
                }

                CashCountingStep.PETTY -> {
                    CountingInfoLine(
                        leftText = "${state.branchName} · $formattedDate",
                        rightText = "${PETTY_DENOMINATIONS.size} denominations"
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        fadeIn(tween(150)) togetherWith fadeOut(tween(110))
                    },
                    label = "cash_counting_step_transition"
                ) { step ->
                    when (step) {
                        CashCountingStep.BUNDLE -> {
                            val rowHeight = if (isKeyboardOpen) 48.dp else 54.dp
                            val inputHeight = if (isKeyboardOpen) 36.dp else 38.dp

                            LazyColumn(
                                state = bundleListState,
                                modifier = Modifier
                                    .widthIn(max = 600.dp)
                                    .fillMaxSize(),
                                contentPadding = PaddingValues(bottom = if (isKeyboardOpen) 12.dp else 16.dp)
                            ) {
                                item(key = "bundle_columns") {
                                    CountingColumnHeaderRow(
                                        denominationLabel = step.denominationColumnLabel,
                                        quantityLabel = step.quantityColumnLabel,
                                        amountLabel = step.amountColumnLabel
                                    )
                                }
                                itemsIndexed(
                                    items = BUNDLE_DENOMINATIONS,
                                    key = { _, denom -> "bundle_${denom.minorValue}" }
                                ) { idx, denom ->
                                    val count = state.bundleCounts[denom.minorValue] ?: 0L
                                    val rowTotal = CashCalculator.bundleTotalMinor(denom.minorValue, count)
                                    val isLast = idx == BUNDLE_DENOMINATIONS.lastIndex
                                    val listItemIndex = idx + 1

                                    CountingRowItem(
                                        denomination = denom,
                                        count = count,
                                        rowTotalMinor = rowTotal,
                                        unitLabel = "bundles",
                                        maxDigits = 6,
                                        isLastRow = isLast,
                                        focusRequester = bundleRequesters[idx],
                                        onFocused = { focusedBundleItemIndex = listItemIndex },
                                        onNextOrDone = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (!isLast) {
                                                focusedBundleItemIndex = listItemIndex + 1
                                                focusRowSafely(
                                                    bundleListState,
                                                    listItemIndex + 1,
                                                    bundleRequesters[idx + 1]
                                                )
                                            } else {
                                                keyboardController?.hide()
                                                focusManager.clearFocus()
                                                focusedBundleItemIndex = null
                                            }
                                        },
                                        onValueChange = { onUpdateBundleCount(denom.minorValue, it) },
                                        inputTag = "bundle_input_${denom.shortLabel}",
                                        inputHeight = inputHeight,
                                        compactMode = false,
                                        alternateBackground = idx % 2 == 1,
                                        modifier = Modifier.height(rowHeight)
                                    )
                                    HorizontalDivider(
                                        color = CountingTokens.Divider,
                                        thickness = if (isLast) 1.dp else 0.75.dp
                                    )
                                }
                            }
                        }

                        CashCountingStep.PETTY -> {
                            // Single persistent LazyColumn across BOTH keyboard-closed and keyboard-open states!
                            // Never swap between Column and LazyColumn when imeBottomPx changes, because tearing
                            // down the focused BasicTextField kills the InputConnection and hides the keyboard.
                            BoxWithConstraints(
                                modifier = Modifier
                                    .widthIn(max = 600.dp)
                                    .fillMaxSize()
                                    .background(CountingTokens.Background)
                            ) {
                                val tableHeaderHeight = 30.dp
                                val groupHeadersHeight = 40.dp // 20dp BIRR + 20dp SANTIM
                                val totalDividerHeight = 0.75.dp * (PETTY_DENOMINATIONS.size - 2)
                                val availableForRows = (maxHeight - tableHeaderHeight - groupHeadersHeight - totalDividerHeight)
                                    .coerceAtLeast(0.dp)

                                // Snapshot available height while the keyboard is closed so opening the keyboard
                                // never shrinks/jitters row sizing or detaches focus.
                                var lastClosedAvailable by remember { mutableStateOf(availableForRows) }
                                SideEffect {
                                    if (!isKeyboardOpen && availableForRows > 0.dp && lastClosedAvailable != availableForRows) {
                                        lastClosedAvailable = availableForRows
                                    }
                                }

                                val closedRowHeight = (lastClosedAvailable / PETTY_DENOMINATIONS.size)
                                    .coerceIn(34.dp, 50.dp)
                                val rowHeight = if (isKeyboardOpen) 46.dp else closedRowHeight
                                val isCompact = rowHeight < 42.dp
                                val inputHeight = (rowHeight - 8.dp).coerceIn(27.dp, 36.dp)

                                LazyColumn(
                                    state = pettyListState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = if (isKeyboardOpen) 12.dp else 0.dp)
                                ) {
                                    item(key = "petty_columns") {
                                        CountingColumnHeaderRow(
                                            denominationLabel = step.denominationColumnLabel,
                                            quantityLabel = step.quantityColumnLabel,
                                            amountLabel = step.amountColumnLabel
                                        )
                                    }
                                    item(key = "petty_group_birr") {
                                        CountingGroupHeaderRow(
                                            groupLabel = "BIRR NOTES & COINS",
                                            subtotalMinor = birrSubtotalMinor
                                        )
                                    }
                                    itemsIndexed(
                                        items = PETTY_DENOMINATIONS.take(birrCount),
                                        key = { _, denom -> "petty_${denom.minorValue}" }
                                    ) { idx, denom ->
                                        val count = state.pettyCounts[denom.minorValue] ?: 0L
                                        val rowTotal = CashCalculator.pettyRowTotalMinor(denom.minorValue, count)
                                        // LazyColumn indices: 0=columns, 1=BIRR header, 2..birrCount+1=BIRR rows
                                        val listItemIndex = idx + 2
                                        val isEndOfBirr = idx == birrCount - 1

                                        CountingRowItem(
                                            denomination = denom,
                                            count = count,
                                            rowTotalMinor = rowTotal,
                                            unitLabel = "quantity",
                                            maxDigits = 7,
                                            isLastRow = false,
                                            focusRequester = pettyRequesters[idx],
                                            onFocused = { focusedPettyItemIndex = listItemIndex },
                                            onNextOrDone = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                val nextDenomIdx = idx + 1
                                                // If crossing into SANTIM, skip over the SANTIM header index (+1)
                                                val nextListIdx = if (isEndOfBirr) listItemIndex + 2 else listItemIndex + 1
                                                focusedPettyItemIndex = nextListIdx
                                                focusRowSafely(
                                                    pettyListState,
                                                    nextListIdx,
                                                    pettyRequesters[nextDenomIdx]
                                                )
                                            },
                                            onValueChange = { onUpdatePettyCount(denom.minorValue, it) },
                                            inputTag = "petty_input_${denom.shortLabel}",
                                            inputHeight = inputHeight,
                                            compactMode = isCompact,
                                            alternateBackground = false,
                                            modifier = Modifier.height(rowHeight)
                                        )
                                        if (!isEndOfBirr) {
                                            HorizontalDivider(
                                                color = CountingTokens.Divider,
                                                thickness = 0.75.dp
                                            )
                                        }
                                    }
                                    item(key = "petty_group_santim") {
                                        CountingGroupHeaderRow(
                                            groupLabel = "SANTIM COINS",
                                            subtotalMinor = santimSubtotalMinor
                                        )
                                    }
                                    itemsIndexed(
                                        items = PETTY_DENOMINATIONS.drop(birrCount),
                                        key = { _, denom -> "petty_${denom.minorValue}" }
                                    ) { localIdx, denom ->
                                        val idx = birrCount + localIdx
                                        val count = state.pettyCounts[denom.minorValue] ?: 0L
                                        val rowTotal = CashCalculator.pettyRowTotalMinor(denom.minorValue, count)
                                        val isLast = idx == PETTY_DENOMINATIONS.lastIndex
                                        // LazyColumn indices: 0=cols, 1=BIRR hdr, 2..birrCount+1=BIRR, birrCount+2=SANTIM hdr, birrCount+3..=SANTIM
                                        val listItemIndex = birrCount + 3 + localIdx

                                        CountingRowItem(
                                            denomination = denom,
                                            count = count,
                                            rowTotalMinor = rowTotal,
                                            unitLabel = "quantity",
                                            maxDigits = 7,
                                            isLastRow = isLast,
                                            focusRequester = pettyRequesters[idx],
                                            onFocused = { focusedPettyItemIndex = listItemIndex },
                                            onNextOrDone = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                if (!isLast) {
                                                    focusedPettyItemIndex = listItemIndex + 1
                                                    focusRowSafely(
                                                        pettyListState,
                                                        listItemIndex + 1,
                                                        pettyRequesters[idx + 1]
                                                    )
                                                } else {
                                                    keyboardController?.hide()
                                                    focusManager.clearFocus()
                                                    focusedPettyItemIndex = null
                                                }
                                            },
                                            onValueChange = { onUpdatePettyCount(denom.minorValue, it) },
                                            inputTag = "petty_input_${denom.shortLabel}",
                                            inputHeight = inputHeight,
                                            compactMode = isCompact,
                                            alternateBackground = false,
                                            modifier = Modifier.height(rowHeight)
                                        )
                                        if (!isLast) {
                                            HorizontalDivider(
                                                color = CountingTokens.Divider,
                                                thickness = 0.75.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            when (currentStep) {
                CashCountingStep.BUNDLE -> {
                    CountingBottomBar(
                        totalLabel = "Total Bundle Cash",
                        totalMinor = bundleTotalMinor,
                        isKeyboardOpen = isKeyboardOpen,
                        buttonText = "Next: Petty Cash",
                        buttonIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                        buttonTestTag = "counting_next_petty_button",
                        totalTestTag = "total_bundle_cash_text",
                        onButtonClick = { goToStep(CashCountingStep.PETTY) }
                    )
                }

                CashCountingStep.PETTY -> {
                    CountingBottomBar(
                        totalLabel = "Total Petty Cash",
                        totalMinor = pettyTotalMinor,
                        isKeyboardOpen = isKeyboardOpen,
                        buttonText = "Save & Continue",
                        buttonIcon = Icons.Rounded.Check,
                        isLoading = state.isBusy,
                        buttonTestTag = "counting_save_continue_button",
                        totalTestTag = "total_petty_cash_text",
                        onButtonClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            onSaveAndContinue()
                        }
                    )
                }
            }
        }
    }

    if (showPreviewSheet) {
        CashBookPreviewSheet(
            state = state,
            onDismiss = { showPreviewSheet = false },
            onFeedback = onFeedback
        )
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            containerColor = CountingTokens.Background,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text(
                    text = "Clear all counts?",
                    fontFamily = ValteSansFamily,
                    fontWeight = FontWeight.SemiBold,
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
                        fontWeight = FontWeight.SemiBold,
                        color = CountingTokens.Danger
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text(
                        text = "Cancel",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.Medium,
                        color = CountingTokens.Primary
                    )
                }
            }
        )
    }
}
