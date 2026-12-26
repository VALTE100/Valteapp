package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.auth.AuthFailure
import com.example.data.auth.AuthService
import com.example.data.auth.AuthSession
import com.example.data.auth.DefaultAuthService
import com.example.data.repository.LocalValteRepository
import com.example.data.repository.ValteRepository
import com.example.domain.AuditTrailEntry
import com.example.domain.BUNDLE_DENOMINATIONS
import com.example.domain.CashCalculator
import com.example.domain.DEFAULT_BRANCH_NAME
import com.example.domain.DailyCashRecord
import com.example.domain.DateUtils
import com.example.domain.DemoUser
import com.example.domain.EtbFormatter
import com.example.domain.PETTY_DENOMINATIONS
import com.example.domain.STATUS_DRAFT
import com.example.domain.STATUS_FINALIZED
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ValteScreen {
    data object Splash : ValteScreen
    data object Onboarding : ValteScreen
    data object Login : ValteScreen
    data object Register : ValteScreen
    data object Home : ValteScreen
    data object CashCounting : ValteScreen
    data object DailyCalculation : ValteScreen
    data object Reconciliation : ValteScreen
    data object History : ValteScreen
    data class HistoryDetail(val businessDate: String) : ValteScreen
}

data class ValteUiState(
    val currentScreen: ValteScreen = ValteScreen.Splash,
    val isReady: Boolean = false,
    val isBusy: Boolean = false,
    val isGoogleBusy: Boolean = false,
    val user: DemoUser? = null,
    val branchName: String = DEFAULT_BRANCH_NAME,
    val workingDate: String = LocalValteRepository.INITIAL_WORKING_DATE,
    val previousEndingBalanceMinor: Long = LocalValteRepository.DEFAULT_PREVIOUS_BALANCE_MINOR,
    val currentRecordStatus: String = STATUS_DRAFT,
    val currentRecordFinalizedAt: Long? = null,
    val bundleCounts: Map<Long, Long> = CashCalculator.emptyCounts(BUNDLE_DENOMINATIONS),
    val pettyCounts: Map<Long, Long> = CashCalculator.emptyCounts(PETTY_DENOMINATIONS),
    val creditInput: String = "",
    val debitInput: String = "",
    val creditMinor: Long = 0L,
    val debitMinor: Long = 0L,
    val creditError: String? = null,
    val debitError: String? = null,
    val authError: String? = null,
    val googleAuthError: String? = null,
    val loginFailureCount: Int = 0,
    val feedbackMessage: String? = null,
    val historyRecords: List<DailyCashRecord> = emptyList(),
    val selectedDateAudit: List<AuditTrailEntry> = emptyList()
) {
    val totalBundleCashMinor: Long
        get() = CashCalculator.totalBundleCashMinor(bundleCounts)

    val totalPettyCashMinor: Long
        get() = CashCalculator.totalPettyCashMinor(pettyCounts)

    val physicalCashMinor: Long
        get() = CashCalculator.physicalCashMinor(totalBundleCashMinor, totalPettyCashMinor)

    val calculatedBalanceMinor: Long
        get() = CashCalculator.calculatedBalanceMinor(
            previousEndingBalanceMinor = previousEndingBalanceMinor,
            creditMinor = creditMinor,
            debitMinor = debitMinor
        )

    val differenceMinor: Long
        get() = CashCalculator.differenceMinor(physicalCashMinor, calculatedBalanceMinor)

    val isBalanced: Boolean
        get() = CashCalculator.isBalanced(differenceMinor)

    val isCurrentDateFinalized: Boolean
        get() = currentRecordStatus == STATUS_FINALIZED

    val greetingLabel: String
        get() {
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            return when (hour) {
                in 5..11 -> "Good morning"
                in 12..17 -> "Good afternoon"
                else -> "Good evening"
            }
        }
}

class ValteViewModel(
    private val repository: ValteRepository,
    private val authService: AuthService = DefaultAuthService(repository)
) : ViewModel() {

    private val _uiState = MutableStateFlow(ValteUiState())
    val uiState: StateFlow<ValteUiState> = _uiState.asStateFlow()

    // Kept strictly in memory only; never persisted to plain-text storage.
    private var inMemoryAuthSession: AuthSession? = null

    private var historyJob: Job? = null
    private var auditJob: Job? = null

    init {
        bootstrap()
    }

    private fun bootstrap() {
        viewModelScope.launch {
            repository.ensureSeedData()
            val activeUser = repository.getActiveUser()
            val workingDate = repository.getActiveWorkingDate()
            val branch = activeUser?.branchName ?: DEFAULT_BRANCH_NAME

            observeHistory(branch)
            loadWorkingDate(branch, workingDate)

            _uiState.update {
                it.copy(
                    user = activeUser,
                    branchName = branch,
                    workingDate = workingDate,
                    isReady = true
                )
            }

            // Brief splash display matching the branded welcome screen
            delay(1300L)
            val nextScreen = when {
                activeUser != null -> ValteScreen.Home
                repository.hasSeenOnboarding() -> ValteScreen.Login
                else -> ValteScreen.Onboarding
            }
            _uiState.update { it.copy(currentScreen = nextScreen) }
        }
    }

    private fun observeHistory(branchName: String) {
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            repository.observeRecords(branchName).collect { list ->
                _uiState.update { it.copy(historyRecords = list) }
            }
        }
    }

    private fun observeAudit(branchName: String, businessDate: String) {
        auditJob?.cancel()
        auditJob = viewModelScope.launch {
            repository.observeAuditForDate(branchName, businessDate).collect { entries ->
                _uiState.update { it.copy(selectedDateAudit = entries) }
            }
        }
    }

    private suspend fun loadWorkingDate(branchName: String, businessDate: String) {
        val prevBalance = repository.getPreviousEndingBalanceMinor(branchName, businessDate)
        val existing = repository.getRecord(branchName, businessDate)
        if (existing != null) {
            _uiState.update {
                it.copy(
                    branchName = branchName,
                    workingDate = businessDate,
                    previousEndingBalanceMinor = existing.previousEndingBalanceMinor,
                    currentRecordStatus = existing.status,
                    currentRecordFinalizedAt = existing.finalizedAt,
                    bundleCounts = existing.bundleCounts,
                    pettyCounts = existing.pettyCounts,
                    creditMinor = existing.creditMinor,
                    debitMinor = existing.debitMinor,
                    creditInput = EtbFormatter.formatPlainInput(existing.creditMinor),
                    debitInput = EtbFormatter.formatPlainInput(existing.debitMinor),
                    creditError = null,
                    debitError = null
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    branchName = branchName,
                    workingDate = businessDate,
                    previousEndingBalanceMinor = prevBalance,
                    currentRecordStatus = STATUS_DRAFT,
                    currentRecordFinalizedAt = null,
                    bundleCounts = CashCalculator.emptyCounts(BUNDLE_DENOMINATIONS),
                    pettyCounts = CashCalculator.emptyCounts(PETTY_DENOMINATIONS),
                    creditMinor = 0L,
                    debitMinor = 0L,
                    creditInput = "",
                    debitInput = "",
                    creditError = null,
                    debitError = null
                )
            }
        }
    }

    fun finishOnboarding() {
        repository.markOnboardingSeen()
        _uiState.update { it.copy(currentScreen = ValteScreen.Login, authError = null) }
    }

    fun navigateTo(screen: ValteScreen) {
        _uiState.update { it.copy(currentScreen = screen, authError = null) }
        if (screen is ValteScreen.HistoryDetail) {
            observeAudit(_uiState.value.branchName, screen.businessDate)
        }
    }

    fun navigateBack() {
        val current = _uiState.value.currentScreen
        val target = when (current) {
            ValteScreen.Splash -> ValteScreen.Splash
            ValteScreen.Onboarding -> ValteScreen.Onboarding
            ValteScreen.Login -> ValteScreen.Login
            ValteScreen.Register -> ValteScreen.Login
            ValteScreen.Home -> ValteScreen.Home
            ValteScreen.CashCounting -> ValteScreen.Home
            ValteScreen.DailyCalculation -> ValteScreen.CashCounting
            ValteScreen.Reconciliation -> ValteScreen.DailyCalculation
            ValteScreen.History -> ValteScreen.Home
            is ValteScreen.HistoryDetail -> ValteScreen.History
        }
        _uiState.update { it.copy(currentScreen = target, authError = null) }
    }

    fun login(username: String, password: String) {
        if (_uiState.value.isBusy || _uiState.value.isGoogleBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, authError = null, googleAuthError = null) }
            val result = authService.signInWithEmail(username, password)
            result.onSuccess { session ->
                inMemoryAuthSession = session
                val user = session.user
                val workingDate = repository.getActiveWorkingDate()
                observeHistory(user.branchName)
                loadWorkingDate(user.branchName, workingDate)
                _uiState.update {
                    it.copy(
                        user = user,
                        isBusy = false,
                        authError = null,
                        googleAuthError = null,
                        currentScreen = ValteScreen.Home
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        authError = err.message ?: "Unable to sign in.",
                        loginFailureCount = it.loginFailureCount + 1
                    )
                }
            }
        }
    }

    fun signInWithGoogle() {
        if (_uiState.value.isBusy || _uiState.value.isGoogleBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isGoogleBusy = true, authError = null, googleAuthError = null) }
            val result = authService.signInWithGoogle()
            result.onSuccess { session ->
                inMemoryAuthSession = session
                val user = session.user
                val workingDate = repository.getActiveWorkingDate()
                observeHistory(user.branchName)
                loadWorkingDate(user.branchName, workingDate)
                _uiState.update {
                    it.copy(
                        user = user,
                        isGoogleBusy = false,
                        authError = null,
                        googleAuthError = null,
                        currentScreen = ValteScreen.Home
                    )
                }
            }.onFailure { err ->
                val message = when (err) {
                    is AuthFailure.NoNetwork -> err.message
                    is AuthFailure.Cancelled -> err.message
                    else -> err.message ?: AuthFailure.Cancelled.message
                }
                _uiState.update {
                    it.copy(
                        isGoogleBusy = false,
                        googleAuthError = message
                    )
                }
            }
        }
    }

    fun register(fullName: String, username: String, password: String, confirmPassword: String) {
        if (password != confirmPassword) {
            _uiState.update { it.copy(authError = "Passwords do not match.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, authError = null) }
            val result = repository.registerDemo(fullName, username, password)
            result.onSuccess { user ->
                inMemoryAuthSession = AuthSession(user = user, idTokenInMemory = null)
                val workingDate = repository.getActiveWorkingDate()
                observeHistory(user.branchName)
                loadWorkingDate(user.branchName, workingDate)
                _uiState.update {
                    it.copy(
                        user = user,
                        isBusy = false,
                        authError = null,
                        currentScreen = ValteScreen.Home
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        authError = err.message ?: "Unable to create account."
                    )
                }
            }
        }
    }

    fun signOut() {
        inMemoryAuthSession = null
        repository.setActiveUsername(null)
        _uiState.update {
            it.copy(
                user = null,
                authError = null,
                googleAuthError = null,
                currentScreen = ValteScreen.Login
            )
        }
    }

    fun startCalculation() {
        viewModelScope.launch {
            loadWorkingDate(_uiState.value.branchName, _uiState.value.workingDate)
            _uiState.update { it.copy(currentScreen = ValteScreen.CashCounting) }
        }
    }

    fun updateBundleCount(denominationMinor: Long, rawValue: String) {
        val cleaned = rawValue.filter { it.isDigit() }.trimStart('0').take(6)
        val count = if (cleaned.isEmpty()) 0L else cleaned.toLongOrNull() ?: return
        _uiState.update { state ->
            val updated = state.bundleCounts.toMutableMap()
            updated[denominationMinor] = count
            state.copy(bundleCounts = updated)
        }
    }

    fun stepBundleCount(denominationMinor: Long, delta: Long) {
        _uiState.update { state ->
            val current = state.bundleCounts[denominationMinor] ?: 0L
            val updated = state.bundleCounts.toMutableMap()
            updated[denominationMinor] = (current + delta).coerceIn(0L, 999_999L)
            state.copy(bundleCounts = updated)
        }
    }

    fun updatePettyCount(denominationMinor: Long, rawValue: String) {
        val cleaned = rawValue.filter { it.isDigit() }.trimStart('0').take(7)
        val count = if (cleaned.isEmpty()) 0L else cleaned.toLongOrNull() ?: return
        _uiState.update { state ->
            val updated = state.pettyCounts.toMutableMap()
            updated[denominationMinor] = count
            state.copy(pettyCounts = updated)
        }
    }

    fun stepPettyCount(denominationMinor: Long, delta: Long) {
        _uiState.update { state ->
            val current = state.pettyCounts[denominationMinor] ?: 0L
            val updated = state.pettyCounts.toMutableMap()
            updated[denominationMinor] = (current + delta).coerceIn(0L, 9_999_999L)
            state.copy(pettyCounts = updated)
        }
    }

    fun clearCounts() {
        _uiState.update {
            it.copy(
                bundleCounts = CashCalculator.emptyCounts(BUNDLE_DENOMINATIONS),
                pettyCounts = CashCalculator.emptyCounts(PETTY_DENOMINATIONS),
                feedbackMessage = "Counts cleared to zero."
            )
        }
    }

    fun loadSampleTestData() {
        _uiState.update {
            it.copy(
                bundleCounts = CashCalculator.sampleBundleCounts(),
                pettyCounts = CashCalculator.samplePettyCounts(),
                creditMinor = 250_000_00L,
                debitMinor = 500_000_00L,
                creditInput = "250000",
                debitInput = "500000",
                creditError = null,
                debitError = null,
                feedbackMessage = "Sample test values loaded."
            )
        }
    }

    fun updateCreditInput(raw: String) {
        val sanitized = raw.filter { it.isDigit() || it == '.' || it == ',' }
        val parsed = EtbFormatter.parseToMinor(sanitized)
        _uiState.update {
            it.copy(
                creditInput = sanitized,
                creditMinor = parsed ?: it.creditMinor,
                creditError = if (parsed == null) "Enter a valid non-negative amount." else null
            )
        }
    }

    fun updateDebitInput(raw: String) {
        val sanitized = raw.filter { it.isDigit() || it == '.' || it == ',' }
        val parsed = EtbFormatter.parseToMinor(sanitized)
        _uiState.update {
            it.copy(
                debitInput = sanitized,
                debitMinor = parsed ?: it.debitMinor,
                debitError = if (parsed == null) "Enter a valid non-negative amount." else null
            )
        }
    }

    fun saveAndGoToCalculation() {
        viewModelScope.launch {
            val state = _uiState.value
            _uiState.update { it.copy(isBusy = true) }
            val result = repository.saveDailyRecord(
                branchName = state.branchName,
                businessDate = state.workingDate,
                previousEndingBalanceMinor = state.previousEndingBalanceMinor,
                creditMinor = state.creditMinor,
                debitMinor = state.debitMinor,
                bundleCounts = state.bundleCounts,
                pettyCounts = state.pettyCounts,
                finalize = false,
                actorName = state.user?.fullName ?: "Branch Officer",
                actionLabel = "COUNTS_SAVED"
            )
            result.onSuccess { record ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        currentRecordStatus = record.status,
                        currentScreen = ValteScreen.DailyCalculation
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        feedbackMessage = err.message ?: "Could not save draft."
                    )
                }
            }
        }
    }

    fun proceedToReconciliation() {
        val state = _uiState.value
        val crParsed = EtbFormatter.parseToMinor(state.creditInput)
        val drParsed = EtbFormatter.parseToMinor(state.debitInput)
        if (crParsed == null || drParsed == null) {
            _uiState.update {
                it.copy(
                    creditError = if (crParsed == null) "Enter a valid non-negative amount." else null,
                    debitError = if (drParsed == null) "Enter a valid non-negative amount." else null
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, creditMinor = crParsed, debitMinor = drParsed) }
            val result = repository.saveDailyRecord(
                branchName = state.branchName,
                businessDate = state.workingDate,
                previousEndingBalanceMinor = state.previousEndingBalanceMinor,
                creditMinor = crParsed,
                debitMinor = drParsed,
                bundleCounts = state.bundleCounts,
                pettyCounts = state.pettyCounts,
                finalize = false,
                actorName = state.user?.fullName ?: "Branch Officer",
                actionLabel = "CALCULATION_UPDATED"
            )
            result.onSuccess { record ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        currentRecordStatus = record.status,
                        currentScreen = ValteScreen.Reconciliation
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        feedbackMessage = err.message ?: "Could not save calculation."
                    )
                }
            }
        }
    }

    fun saveDraftFromReconciliation() {
        viewModelScope.launch {
            val state = _uiState.value
            _uiState.update { it.copy(isBusy = true) }
            val result = repository.saveDailyRecord(
                branchName = state.branchName,
                businessDate = state.workingDate,
                previousEndingBalanceMinor = state.previousEndingBalanceMinor,
                creditMinor = state.creditMinor,
                debitMinor = state.debitMinor,
                bundleCounts = state.bundleCounts,
                pettyCounts = state.pettyCounts,
                finalize = false,
                actorName = state.user?.fullName ?: "Branch Officer",
                actionLabel = "SAVED_DRAFT"
            )
            result.onSuccess { record ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        currentRecordStatus = record.status,
                        feedbackMessage = "Draft saved for ${DateUtils.formatDisplayDate(record.businessDate)}."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        feedbackMessage = err.message ?: "Unable to save draft."
                    )
                }
            }
        }
    }

    fun finalizeCurrentRecord() {
        val state = _uiState.value
        if (!state.isBalanced) {
            _uiState.update {
                it.copy(
                    feedbackMessage = "Finalization requires a zero difference. Save as draft instead."
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = repository.saveDailyRecord(
                branchName = state.branchName,
                businessDate = state.workingDate,
                previousEndingBalanceMinor = state.previousEndingBalanceMinor,
                creditMinor = state.creditMinor,
                debitMinor = state.debitMinor,
                bundleCounts = state.bundleCounts,
                pettyCounts = state.pettyCounts,
                finalize = true,
                actorName = state.user?.fullName ?: "Branch Officer",
                actionLabel = "FINALIZED"
            )
            result.onSuccess { record ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        currentRecordStatus = record.status,
                        currentRecordFinalizedAt = record.finalizedAt,
                        feedbackMessage = "Record finalized for ${DateUtils.formatDisplayDate(record.businessDate)}."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        feedbackMessage = err.message ?: "Could not finalize record."
                    )
                }
            }
        }
    }

    fun finishToHome() {
        _uiState.update { it.copy(currentScreen = ValteScreen.Home) }
    }

    fun openRecordForEditing(businessDate: String) {
        viewModelScope.launch {
            repository.setActiveWorkingDate(businessDate)
            loadWorkingDate(_uiState.value.branchName, businessDate)
            _uiState.update { it.copy(currentScreen = ValteScreen.CashCounting) }
        }
    }

    fun startNextWorkingDay() {
        viewModelScope.launch {
            val branch = _uiState.value.branchName
            val latestFinalized = repository.getLatestFinalizedRecord(branch)
            val baseDate = latestFinalized?.businessDate ?: _uiState.value.workingDate
            val nextDate = DateUtils.nextCalendarDayIso(baseDate)
            repository.setActiveWorkingDate(nextDate)
            loadWorkingDate(branch, nextDate)
            _uiState.update {
                it.copy(
                    currentScreen = ValteScreen.Home,
                    feedbackMessage = "Started ${DateUtils.formatDisplayDate(nextDate)} with balance ${
                        EtbFormatter.format(it.previousEndingBalanceMinor)
                    }."
                )
            }
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    fun clearAuthError() {
        _uiState.update { it.copy(authError = null) }
    }

    fun clearGoogleAuthError() {
        _uiState.update { it.copy(googleAuthError = null) }
    }
}

class ValteViewModelFactory(
    private val repository: ValteRepository,
    private val authService: AuthService = DefaultAuthService(repository)
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ValteViewModel::class.java)) {
            return ValteViewModel(repository, authService) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
