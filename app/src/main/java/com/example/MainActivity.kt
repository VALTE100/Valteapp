package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.ValteDatabase
import com.example.data.repository.LocalValteRepository
import com.example.ui.ValteScreen
import com.example.ui.ValteViewModel
import com.example.ui.ValteViewModelFactory
import com.example.ui.screens.CashCountingScreen
import com.example.ui.screens.DailyCalculationScreen
import com.example.ui.screens.DeveloperSupportScreen
import com.example.ui.screens.HistoryDetailScreen
import com.example.ui.screens.HistoryListScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ReconciliationScreen
import com.example.ui.screens.RegisterScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.ValtePrimaryText
import com.example.ui.theme.ValteTheme
import com.example.util.CashStatusNotification
import com.example.util.CashStatusNotifier

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        CashStatusNotifier.ensureChannel(applicationContext)

        val db = ValteDatabase.getInstance(applicationContext)
        val repository = LocalValteRepository(
            context = applicationContext,
            recordDao = db.dailyCashRecordDao(),
            auditDao = db.auditTrailDao(),
            workingStateDao = db.workingStateDao(),
            dailyHistoryDao = db.dailyHistoryDao()
        )
        val authService = com.example.data.auth.FirebaseAuthService(applicationContext)
        val factory = ValteViewModelFactory(repository, authService)

        setContent {
            ValteTheme {
                ValteAppRoot(factory = factory)
            }
        }
    }
}

@Composable
private fun ValteAppRoot(factory: ValteViewModelFactory) {
    val context = LocalContext.current
    val viewModel: ValteViewModel = viewModel(factory = factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var hasAnimatedHomeBalance by rememberSaveable { mutableStateOf(false) }
    var awaitingNotificationPermission by remember { mutableStateOf<CashStatusNotification?>(null) }
    val homeEasing = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = awaitingNotificationPermission
        awaitingNotificationPermission = null
        if (granted && pending != null) {
            CashStatusNotifier.postCashStatusNotification(context, pending)
        }
    }

    LaunchedEffect(state.pendingCashNotification) {
        val pending = state.pendingCashNotification ?: return@LaunchedEffect
        viewModel.clearPendingCashNotification()
        if (CashStatusNotifier.hasNotificationPermission(context)) {
            CashStatusNotifier.postCashStatusNotification(context, pending)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            awaitingNotificationPermission = pending
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(state.feedbackMessage) {
        val message = state.feedbackMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearFeedback()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = state.currentScreen,
            transitionSpec = {
                when {
                    initialState == ValteScreen.Home && targetState == ValteScreen.CashCounting -> {
                        (slideInVertically(
                            animationSpec = tween(350, easing = homeEasing),
                            initialOffsetY = { it }
                        ) + fadeIn(tween(260, easing = homeEasing))) togetherWith
                            fadeOut(tween(350, easing = homeEasing), targetAlpha = 0.85f)
                    }
                    initialState == ValteScreen.CashCounting && targetState == ValteScreen.Home -> {
                        fadeIn(tween(260, easing = homeEasing)) togetherWith
                            slideOutVertically(
                                animationSpec = tween(300, easing = homeEasing),
                                targetOffsetY = { it }
                            )
                    }
                    else -> {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(220))
                    }
                }
            },
            label = "valte_screen_transition"
        ) { screen ->
            when (screen) {
                ValteScreen.Splash -> SplashScreen()

                ValteScreen.Onboarding -> OnboardingScreen(
                    onComplete = viewModel::finishOnboarding
                )

                ValteScreen.Login -> LoginScreen(
                    isBusy = state.isBusy,
                    isGoogleBusy = state.isGoogleBusy,
                    isPasswordResetBusy = state.isPasswordResetBusy,
                    errorMessage = state.authError,
                    googleErrorMessage = state.googleAuthError,
                    passwordResetMessage = state.passwordResetMessage,
                    passwordResetError = state.passwordResetError,
                    loginFailureCount = state.loginFailureCount,
                    onLogin = viewModel::login,
                    onGoogleSignIn = viewModel::signInWithGoogle,
                    onSendPasswordReset = viewModel::sendPasswordReset,
                    onClearPasswordReset = viewModel::clearPasswordResetState,
                    onNavigateRegister = { viewModel.navigateTo(ValteScreen.Register) },
                    onClearError = viewModel::clearAuthError,
                    onClearGoogleError = viewModel::clearGoogleAuthError
                )

                ValteScreen.Register -> RegisterScreen(
                    isBusy = state.isBusy,
                    errorMessage = state.authError,
                    onRegister = viewModel::register,
                    onBackToLogin = { viewModel.navigateTo(ValteScreen.Login) },
                    onClearError = viewModel::clearAuthError
                )

                ValteScreen.Home -> HomeScreen(
                    greeting = state.greetingLabel,
                    branchName = state.branchName,
                    workingDateIso = state.workingDate,
                    previousEndingBalanceMinor = state.previousEndingBalanceMinor,
                    shouldAnimateCountUp = !hasAnimatedHomeBalance,
                    onCountUpCompleted = { hasAnimatedHomeBalance = true },
                    onStartCalculation = viewModel::startCalculation,
                    onOpenHistory = { viewModel.navigateTo(ValteScreen.History) },
                    onOpenSettings = { viewModel.navigateTo(ValteScreen.Settings) },
                    onUpdatePreviousBalance = viewModel::updatePreviousEndingBalance
                )

                ValteScreen.CashCounting -> CashCountingScreen(
                    state = state,
                    onBack = viewModel::navigateBack,
                    onUpdateBundleCount = viewModel::updateBundleCount,
                    onStepBundleCount = viewModel::stepBundleCount,
                    onUpdatePettyCount = viewModel::updatePettyCount,
                    onStepPettyCount = viewModel::stepPettyCount,
                    onClearCounts = viewModel::clearCounts,
                    onSaveAndContinue = viewModel::saveAndGoToCalculation,
                    onFeedback = viewModel::showFeedback
                )

                ValteScreen.DailyCalculation -> DailyCalculationScreen(
                    state = state,
                    onBack = viewModel::navigateBack,
                    onCreditChange = viewModel::updateCreditInput,
                    onDebitChange = viewModel::updateDebitInput,
                    onUpdatePreviousBalance = viewModel::updatePreviousEndingBalance,
                    onContinue = viewModel::proceedToReconciliation,
                    onFeedback = viewModel::showFeedback
                )

                ValteScreen.Reconciliation -> ReconciliationScreen(
                    state = state,
                    onBack = viewModel::navigateBack,
                    onSaveDraft = viewModel::saveDraftFromReconciliation,
                    onFinalize = { viewModel.finalizeCurrentRecord(allowUnbalanced = false) },
                    onFinalizeUnbalanced = { viewModel.finalizeCurrentRecord(allowUnbalanced = true) },
                    onFinish = viewModel::finishToHome,
                    onStartNextDay = viewModel::startNextWorkingDay,
                    onOpenHistory = { viewModel.navigateTo(ValteScreen.History) },
                    onFeedback = viewModel::showFeedback
                )

                ValteScreen.History -> HistoryListScreen(
                    branchName = state.branchName,
                    records = state.historyRecords,
                    onBack = viewModel::navigateBack,
                    onSelectRecord = { date -> viewModel.navigateTo(ValteScreen.HistoryDetail(date)) },
                    onStartNextDay = viewModel::startNextWorkingDay
                )

                is ValteScreen.HistoryDetail -> {
                    val record = state.historyRecords.find { it.businessDate == screen.businessDate }
                    HistoryDetailScreen(
                        record = record,
                        onBack = viewModel::navigateBack,
                        onOpenForEditing = viewModel::openRecordForEditing,
                        onFeedback = viewModel::showFeedback
                    )
                }

                ValteScreen.Settings -> SettingsScreen(
                    onBack = viewModel::navigateBack,
                    onOpenDeveloperSupport = { viewModel.navigateTo(ValteScreen.DeveloperSupport) },
                    onSignOut = viewModel::signOut,
                    user = state.user,
                    branchName = state.branchName
                )

                ValteScreen.DeveloperSupport -> DeveloperSupportScreen(
                    onBack = viewModel::navigateBack
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(14.dp),
                containerColor = ValtePrimaryText,
                contentColor = Color.White
            )
        }
    }
}
