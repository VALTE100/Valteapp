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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import com.example.domain.PETTY_DENOMINATIONS
import com.example.ui.ValteUiState
import com.example.ui.components.CashBookPreviewSheet
import com.example.ui.theme.ValteSansFamily
import kotlinx.coroutines.delay

private enum class CashCountingStep(
    val index: Int,
    val title: String,
    val quantityColumnLabel: String
) {
    BUNDLE(0, "Bundle Cash", "Bundles"),
    PETTY(1, "Petty Cash", "Quantity")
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

    var currentStep by rememberSaveable { mutableStateOf(CashCountingStep.BUNDLE) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var showPreviewSheet by remember { mutableStateOf(false) }

    val bundleListState = rememberLazyListState()
    val pettyListState = rememberLazyListState()

    // Active LazyColumn item index for keeping the focused row fully visible above the bar & keyboard.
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

    // Re-ensure visibility when either the focused row changes or the IME finishes animating open/closed.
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

    LaunchedEffect(isKeyboardOpen) {
        if (!isKeyboardOpen) {
            focusedBundleItemIndex = null
            focusedPettyItemIndex = null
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

    val birrDenominations = remember { PETTY_DENOMINATIONS.filter { it.minorValue >= 1_00L } }
    val santimDenominations = remember { PETTY_DENOMINATIONS.filter { it.minorValue < 1_00L } }

    val bundleRequesters = remember { List(BUNDLE_DENOMINATIONS.size) { FocusRequester() } }
    val pettyRequesters = remember { List(PETTY_DENOMINATIONS.size) { FocusRequester() } }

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

    val formattedDate = remember(state.workingDate) {
        DateUtils.formatDisplayDate(state.workingDate)
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = CountingTokens.Background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CountingTokens.Background)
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

            val infoText = when (currentStep) {
                CashCountingStep.BUNDLE -> "${state.branchName} · $formattedDate · 1 bundle = 1,000 notes"
                CashCountingStep.PETTY -> "${state.branchName} · $formattedDate"
            }
            CountingInfoLine(text = infoText)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        fadeIn(tween(160)) togetherWith fadeOut(tween(120))
                    },
                    label = "cash_counting_step_transition"
                ) { step ->
                    when (step) {
                        CashCountingStep.BUNDLE -> {
                            BoxWithConstraints(
                                modifier = Modifier
                                    .widthIn(max = 600.dp)
                                    .fillMaxSize()
                            ) {
                                // Fill available vertical space comfortably when keyboard is closed
                                // so the 5 bundle rows act as a true full-screen cash counting table.
                                val adaptiveBundleRowHeight = if (isKeyboardOpen) {
                                    58.dp
                                } else {
                                    ((maxHeight - 48.dp) / BUNDLE_DENOMINATIONS.size)
                                        .coerceIn(66.dp, 96.dp)
                                }
                                val adaptiveInputHeight = if (isKeyboardOpen) 48.dp else 54.dp

                                LazyColumn(
                                    state = bundleListState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = if (isKeyboardOpen) 16.dp else 8.dp)
                                ) {
                                    // Index 0: table column headers
                                    item(key = "bundle_columns") {
                                        CountingColumnHeaderRow(quantityLabel = step.quantityColumnLabel)
                                    }
                                    // Indices 1..5: Bundle denomination rows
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
                                                    bundleRequesters[idx + 1].requestFocus()
                                                } else {
                                                    keyboardController?.hide()
                                                    focusManager.clearFocus()
                                                    focusedBundleItemIndex = null
                                                }
                                            },
                                            onValueChange = { onUpdateBundleCount(denom.minorValue, it) },
                                            inputTag = "bundle_input_${denom.shortLabel}",
                                            rowMinHeight = adaptiveBundleRowHeight,
                                            inputMinHeight = adaptiveInputHeight,
                                            alternateBackground = idx % 2 == 1
                                        )
                                        HorizontalDivider(
                                            color = CountingTokens.Divider,
                                            thickness = 1.dp
                                        )
                                    }
                                }
                            }
                        }

                        CashCountingStep.PETTY -> {
                            val pettyRowHeight = if (isKeyboardOpen) 56.dp else 62.dp
                            val pettyInputHeight = if (isKeyboardOpen) 48.dp else 50.dp

                            LazyColumn(
                                state = pettyListState,
                                modifier = Modifier
                                    .widthIn(max = 600.dp)
                                    .fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 16.dp)
                            ) {
                                // Index 0: table column headers
                                item(key = "petty_columns") {
                                    CountingColumnHeaderRow(quantityLabel = step.quantityColumnLabel)
                                }
                                // Index 1: BIRR inline subtotal header
                                item(key = "header_birr") {
                                    PettyGroupInlineHeader(
                                        title = "BIRR",
                                        subtotalMinor = birrSubtotalMinor
                                    )
                                }
                                // Indices 2..7: BIRR rows
                                itemsIndexed(
                                    items = birrDenominations,
                                    key = { _, denom -> "birr_${denom.minorValue}" }
                                ) { idx, denom ->
                                    val count = state.pettyCounts[denom.minorValue] ?: 0L
                                    val rowTotal = CashCalculator.pettyRowTotalMinor(denom.minorValue, count)
                                    val listItemIndex = idx + 2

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
                                            val nextListIndex = if (idx == birrDenominations.lastIndex) {
                                                listItemIndex + 2 // skip SANTIM header
                                            } else {
                                                listItemIndex + 1
                                            }
                                            focusedPettyItemIndex = nextListIndex
                                            pettyRequesters[idx + 1].requestFocus()
                                        },
                                        onValueChange = { onUpdatePettyCount(denom.minorValue, it) },
                                        inputTag = "petty_input_${denom.shortLabel}",
                                        rowMinHeight = pettyRowHeight,
                                        inputMinHeight = pettyInputHeight,
                                        alternateBackground = idx % 2 == 1
                                    )
                                    HorizontalDivider(
                                        color = CountingTokens.Divider,
                                        thickness = 1.dp
                                    )
                                }

                                // Index 8: SANTIM inline subtotal header
                                item(key = "header_santim") {
                                    PettyGroupInlineHeader(
                                        title = "SANTIM",
                                        subtotalMinor = santimSubtotalMinor
                                    )
                                }
                                // Indices 9..13: SANTIM rows
                                itemsIndexed(
                                    items = santimDenominations,
                                    key = { _, denom -> "santim_${denom.minorValue}" }
                                ) { idx, denom ->
                                    val count = state.pettyCounts[denom.minorValue] ?: 0L
                                    val rowTotal = CashCalculator.pettyRowTotalMinor(denom.minorValue, count)
                                    val globalIdx = birrDenominations.size + idx
                                    val isLast = globalIdx == PETTY_DENOMINATIONS.lastIndex
                                    val listItemIndex = idx + 9

                                    CountingRowItem(
                                        denomination = denom,
                                        count = count,
                                        rowTotalMinor = rowTotal,
                                        unitLabel = "quantity",
                                        maxDigits = 7,
                                        isLastRow = isLast,
                                        focusRequester = pettyRequesters[globalIdx],
                                        onFocused = { focusedPettyItemIndex = listItemIndex },
                                        onNextOrDone = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (!isLast) {
                                                focusedPettyItemIndex = listItemIndex + 1
                                                pettyRequesters[globalIdx + 1].requestFocus()
                                            } else {
                                                keyboardController?.hide()
                                                focusManager.clearFocus()
                                                focusedPettyItemIndex = null
                                            }
                                        },
                                        onValueChange = { onUpdatePettyCount(denom.minorValue, it) },
                                        inputTag = "petty_input_${denom.shortLabel}",
                                        rowMinHeight = pettyRowHeight,
                                        inputMinHeight = pettyInputHeight,
                                        alternateBackground = idx % 2 == 1
                                    )
                                    HorizontalDivider(
                                        color = CountingTokens.Divider,
                                        thickness = 1.dp
                                    )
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
                        color = CountingTokens.Danger
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text(
                        text = "Cancel",
                        fontFamily = ValteSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = CountingTokens.Primary
                    )
                }
            }
        )
    }
}
