package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ReceiptValidationService
import com.example.data.ApexGoldRepository
import com.example.model.AiValidationStatus
import com.example.model.BorrowerProfile
import com.example.model.Installment
import com.example.model.InstallmentStatus
import com.example.model.LendingConfig
import com.example.model.Loan
import com.example.model.LoanQuote
import com.example.model.LoanStatus
import com.example.model.PaymentProof
import com.example.model.activeBlockingLoan
import com.example.util.SecurityUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class PaymentFeedback(
    val autoApproved: Boolean,
    val title: String,
    val message: String,
    val updatedBalanceBs: Double
)

@OptIn(ExperimentalCoroutinesApi::class)
class ApexGoldViewModel(
    private val repository: ApexGoldRepository,
    private val receiptValidator: ReceiptValidationService,
    val currentUserId: String,
    val currentUserEmail: String,
    val isEmailVerified: Boolean
) : ViewModel() {

    val lendingConfig: StateFlow<LendingConfig> = repository.observeLendingConfig()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = LendingConfig()
        )

    val profileState: StateFlow<UiState<BorrowerProfile?>> = repository.observeBorrowerProfile(currentUserId)
        .map<BorrowerProfile?, UiState<BorrowerProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).localizedMessage ?: "Error al cargar el perfil."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val loansState: StateFlow<UiState<List<Loan>>> = repository.observeUserLoans(currentUserId)
        .map<List<Loan>, UiState<List<Loan>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).localizedMessage ?: "Error al cargar préstamos."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val userPayments: StateFlow<List<PaymentProof>> = repository.observeUserPayments(currentUserId)
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing payments", fsError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val _selectedLoanId = MutableStateFlow<String?>(null)
    val selectedLoanId: StateFlow<String?> = _selectedLoanId.asStateFlow()

    val activeLoanInstallments: StateFlow<List<Installment>> = _selectedLoanId
        .flatMapLatest { loanId ->
            if (loanId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeInstallments(loanId, currentUserId, asAdmin = false)
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing installments", fsError ?: error)
                    emit(emptyList())
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    // Lock & Welcome flow states
    private val _isAppUnlocked = MutableStateFlow(false)
    val isAppUnlocked: StateFlow<Boolean> = _isAppUnlocked.asStateFlow()

    private val _showWelcomeBanner = MutableStateFlow(true)
    val showWelcomeBanner: StateFlow<Boolean> = _showWelcomeBanner.asStateFlow()

    // Admin access states
    private val _isAdminInDb = MutableStateFlow(false)
    val isAdminVerified: Boolean
        get() = _isAdminInDb.value ||
            (isEmailVerified && currentUserEmail.equals(ADMIN_EMAIL, ignoreCase = true))

    private val isAdminFlow = _isAdminInDb.map { inDb ->
        inDb || (isEmailVerified && currentUserEmail.equals(ADMIN_EMAIL, ignoreCase = true))
    }

    private val _isAdminPanelActive = MutableStateFlow(false)
    val isAdminPanelActive: StateFlow<Boolean> = _isAdminPanelActive.asStateFlow()

    // Live pending disbursement requests observed only for verified Admin (powers instant alerts + padlock badge)
    val pendingDisbursementAlerts: StateFlow<List<Loan>> = isAdminFlow
        .flatMapLatest { verified ->
            if (verified) {
                repository.observePendingDisbursementLoans()
                    .catch { e ->
                        if (unwrapFirestoreError(e) == null && e is CancellationException) throw e
                        emit(emptyList())
                    }
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Admin live streams gated strictly by admin activation
    val adminBorrowers: StateFlow<List<BorrowerProfile>> = _isAdminPanelActive
        .flatMapLatest { active ->
            if (active && isAdminVerified) repository.observeAllBorrowers()
                .catch { e ->
                    if (unwrapFirestoreError(e) == null && e is CancellationException) throw e
                    emit(emptyList())
                }
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminLoans: StateFlow<List<Loan>> = _isAdminPanelActive
        .flatMapLatest { active ->
            if (active && isAdminVerified) repository.observeAllLoans()
                .catch { e ->
                    if (unwrapFirestoreError(e) == null && e is CancellationException) throw e
                    emit(emptyList())
                }
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminPayments: StateFlow<List<PaymentProof>> = _isAdminPanelActive
        .flatMapLatest { active ->
            if (active && isAdminVerified) repository.observeAllPayments()
                .catch { e ->
                    if (unwrapFirestoreError(e) == null && e is CancellationException) throw e
                    emit(emptyList())
                }
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _adminSelectedLoanId = MutableStateFlow<String?>(null)
    val adminSelectedLoanInstallments: StateFlow<List<Installment>> = combine(
        _adminSelectedLoanId,
        _isAdminPanelActive,
        isAdminFlow
    ) { loanId, panelActive, verified ->
        Triple(loanId, panelActive, verified)
    }.flatMapLatest { (loanId, panelActive, verified) ->
        if (loanId.isNullOrBlank() || !panelActive || !verified) {
            flowOf(emptyList())
        } else {
            repository.observeInstallments(loanId, currentUserId, asAdmin = true)
                .catch { e ->
                    if (unwrapFirestoreError(e) == null && e is CancellationException) throw e
                    emit(emptyList())
                }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Action states
    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _pendingContractDispatch = MutableStateFlow<Loan?>(null)
    val pendingContractDispatch: StateFlow<Loan?> = _pendingContractDispatch.asStateFlow()

    private val _paymentFeedback = MutableStateFlow<PaymentFeedback?>(null)
    val paymentFeedback: StateFlow<PaymentFeedback?> = _paymentFeedback.asStateFlow()

    init {
        viewModelScope.launch {
            _isAdminInDb.value = repository.checkIfAdminInDb(currentUserId)
        }
    }

    fun selectLoan(loanId: String) {
        if (_selectedLoanId.value != loanId) {
            _selectedLoanId.value = loanId
        }
    }

    fun selectAdminLoan(loanId: String?) {
        _adminSelectedLoanId.value = loanId
    }

    fun unlockWithBiometric() {
        _isAppUnlocked.value = true
        _showWelcomeBanner.value = true
    }

    fun unlockWithPin(pin: String, profile: BorrowerProfile): Boolean {
        val ok = SecurityUtils.verifyPin(pin, profile.pinSalt, profile.pinHash)
        if (ok) {
            _isAppUnlocked.value = true
            _showWelcomeBanner.value = true
        }
        return ok
    }

    fun dismissWelcomeScreen() {
        _showWelcomeBanner.value = false
    }

    fun openAdminPanel() {
        _isAdminPanelActive.value = true
    }

    fun closeAdminPanel() {
        _isAdminPanelActive.value = false
        _adminSelectedLoanId.value = null
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun clearPendingContractDispatch() {
        _pendingContractDispatch.value = null
    }

    fun clearPaymentFeedback() {
        _paymentFeedback.value = null
    }

    fun registerAndCreateInitialLoan(
        fullName: String,
        username: String,
        cedula: String,
        email: String,
        phone: String,
        address: String,
        pin: String,
        biometricEnabled: Boolean,
        quote: LoanQuote,
        config: LendingConfig
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            _actionMessage.value = null
            val result = repository.registerBorrowerWithInitialLoan(
                fullName = fullName,
                username = username,
                cedula = cedula,
                email = email,
                phone = phone,
                address = address,
                pin = pin,
                biometricEnabled = biometricEnabled,
                quote = quote,
                config = config
            )
            _isSubmitting.value = false
            result.onSuccess { loan ->
                _selectedLoanId.value = loan.id
                _isAppUnlocked.value = true
                _showWelcomeBanner.value = true
                _pendingContractDispatch.value = loan
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "No se pudo completar el registro."
            }
        }
    }

    fun requestNewLoan(
        profile: BorrowerProfile,
        quote: LoanQuote,
        config: LendingConfig,
        onSuccess: () -> Unit
    ) {
        val currentLoans = (loansState.value as? UiState.Success)?.data.orEmpty()
        if (currentLoans.activeBlockingLoan() != null) {
            _actionMessage.value = "Solo se permite un crédito activo por persona. Al cumplir todos tus pagos podrás solicitar otro crédito."
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.createAdditionalLoan(profile, quote, config)
            _isSubmitting.value = false
            result.onSuccess { loan ->
                _selectedLoanId.value = loan.id
                _pendingContractDispatch.value = loan
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "No se pudo crear el préstamo."
            }
        }
    }

    fun toggleBiometricPreference(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateBiometricPreference(currentUserId, enabled)
                .onSuccess {
                    _actionMessage.value = if (enabled) {
                        "Desbloqueo con huella digital activado."
                    } else {
                        "Desbloqueo con huella digital desactivado."
                    }
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "No se pudo actualizar la preferencia."
                }
        }
    }

    fun submitPaymentCapture(
        loan: Loan,
        installment: Installment,
        allInstallments: List<Installment>,
        receiptBitmap: Bitmap,
        receiptBase64: String,
        manualReference: String,
        config: LendingConfig,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val expectedTotal = installment.amountBs + installment.lateFeeBs
            val aiResult = receiptValidator.validateReceipt(
                bitmap = receiptBitmap,
                expectedAmountBs = expectedTotal,
                expectedBank = config.pagoMovilBank,
                expectedPhone = config.pagoMovilPhone
            )

            val (aiStatus, detectedAmount, refNum, bankName, summary, confidence) =
                aiResult.fold(
                    onSuccess = { res ->
                        val approved = res.isPaymentReceipt &&
                            res.matchesExpectedAmount &&
                            res.confidence >= 0.65
                        val status = if (approved) {
                            AiValidationStatus.AUTO_APPROVED
                        } else if (res.isPaymentReceipt) {
                            AiValidationStatus.NEEDS_REVIEW
                        } else {
                            AiValidationStatus.FAILED
                        }
                        Tuple6(
                            status,
                            if (res.detectedAmountBs > 0.0) res.detectedAmountBs else expectedTotal,
                            res.referenceNumber.ifBlank { manualReference },
                            res.bankName.ifBlank { "Pago Móvil" },
                            res.summarySpanish,
                            res.confidence
                        )
                    },
                    onFailure = { err ->
                        Tuple6(
                            AiValidationStatus.NEEDS_REVIEW,
                            expectedTotal,
                            manualReference,
                            "Pago Móvil",
                            "Comprobante enviado para verificación rápida (${err.localizedMessage ?: "sin respuesta automática"}).",
                            0.0
                        )
                    }
                )

            val saveResult = repository.submitValidatedPayment(
                loan = loan,
                installment = installment,
                allInstallments = allInstallments,
                receiptImageBase64 = receiptBase64,
                reportedAmountBs = detectedAmount,
                referenceNumber = refNum,
                bankName = bankName,
                aiValidationStatus = aiStatus,
                aiSummary = summary,
                aiConfidence = confidence
            )
            _isSubmitting.value = false

            saveResult.onSuccess { autoApproved ->
                val updatedBalance = if (autoApproved) {
                    (loan.remainingBalanceBs - expectedTotal).coerceAtLeast(0.0)
                } else {
                    loan.remainingBalanceBs
                }
                _paymentFeedback.value = PaymentFeedback(
                    autoApproved = autoApproved,
                    title = if (autoApproved) {
                        "¡Pago validado automáticamente!"
                    } else {
                        "Comprobante recibido en revisión"
                    },
                    message = if (autoApproved) {
                        "Hemos verificado tu comprobante ($summary). Tu cuota #${installment.installmentNumber} fue acreditada y tu saldo ha sido actualizado con éxito."
                    } else {
                        "Tu capture fue guardado en la nube ($summary). El administrador lo validará a la brevedad."
                    },
                    updatedBalanceBs = updatedBalance
                )
                onComplete()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Error al enviar el comprobante."
            }
        }
    }

    fun acknowledgeDisbursement(loan: Loan) {
        viewModelScope.launch {
            repository.acknowledgeDisbursementNotification(loan.id)
                .onFailure { err ->
                    Log.w(TAG, "Error acknowledging disbursement", err)
                }
        }
    }

    // --- ADMIN ACTIONS ---
    fun adminConfirmDisbursement(loan: Loan, reference: String) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.adminConfirmDisbursement(loan, reference)
                .onSuccess {
                    _actionMessage.value = "Desembolso confirmado. El cliente ya fue notificado y sus fechas de pago están activas."
                }
                .onFailure {
                    _actionMessage.value = it.localizedMessage ?: "No se pudo confirmar el desembolso."
                }
            _isSubmitting.value = false
        }
    }

    fun adminSaveConfig(config: LendingConfig) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.adminSaveLendingConfig(config)
                .onSuccess { _actionMessage.value = "Configuración de ApexGold actualizada en la nube." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Error al guardar configuración." }
            _isSubmitting.value = false
        }
    }

    fun adminToggleBorrowerStatus(profile: BorrowerProfile) {
        viewModelScope.launch {
            val nextStatus = if (profile.status == "ACTIVE") "SUSPENDED" else "ACTIVE"
            repository.adminUpdateBorrowerStatus(profile.userId, nextStatus)
                .onSuccess { _actionMessage.value = "Estado del cliente actualizado a $nextStatus." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "No se pudo actualizar el cliente." }
        }
    }

    fun adminUpdateLoanTerms(
        loan: Loan,
        newPrincipalBs: Double,
        newChargePercent: Double,
        newWeeklyCommissionPercent: Double,
        newMoraDailyPercent: Double,
        newLateFeePercent: Double,
        newStartDateEpochMs: Long,
        newStatus: LoanStatus
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.adminUpdateLoanTerms(
                loan = loan,
                newPrincipalBs = newPrincipalBs,
                newChargePercent = newChargePercent,
                newWeeklyCommissionPercent = newWeeklyCommissionPercent,
                newMoraDailyPercent = newMoraDailyPercent,
                newLateFeePercent = newLateFeePercent,
                newStartDateEpochMs = newStartDateEpochMs,
                newStatus = newStatus
            ).onSuccess {
                _actionMessage.value = "Condiciones del préstamo actualizadas."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "No se pudo actualizar el préstamo."
            }
            _isSubmitting.value = false
        }
    }

    fun adminSetInstallmentState(
        loan: Loan,
        installment: Installment,
        allInstallments: List<Installment>,
        newStatus: InstallmentStatus,
        newDueDateEpochMs: Long,
        newLateFeeBs: Double
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.adminSetInstallmentState(
                loan = loan,
                installment = installment,
                allInstallments = allInstallments,
                newStatus = newStatus,
                newDueDateEpochMs = newDueDateEpochMs,
                newLateFeeBs = newLateFeeBs
            ).onSuccess {
                _actionMessage.value = "Cuota #${installment.installmentNumber} actualizada."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Error al actualizar cuota."
            }
            _isSubmitting.value = false
        }
    }

    fun adminReviewPayment(payment: PaymentProof, approve: Boolean, notes: String) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.adminReviewPayment(payment, approve, notes)
                .onSuccess {
                    _actionMessage.value = if (approve) {
                        "Pago aprobado y saldo acreditado."
                    } else {
                        "Comprobante rechazado y saldo ajustado."
                    }
                }
                .onFailure {
                    _actionMessage.value = it.localizedMessage ?: "Error al revisar pago."
                }
            _isSubmitting.value = false
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private data class Tuple6<A, B, C, D, E, F>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E,
        val sixth: F
    )

    companion object {
        private const val TAG = "ApexGoldVM"
        const val ADMIN_EMAIL = "belandrialfredo@gmail.com"
    }
}
