package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.AdminPaymentStatus
import com.example.model.AiValidationStatus
import com.example.model.BorrowerProfile
import com.example.model.Installment
import com.example.model.InstallmentStatus
import com.example.model.LendingConfig
import com.example.model.Loan
import com.example.model.LoanCalculator
import com.example.model.LoanFrequency
import com.example.model.LoanQuote
import com.example.model.LoanStatus
import com.example.model.PaymentProof
import com.example.model.activeBlockingLoan
import com.example.util.SecurityUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.cancellation.CancellationException

class ApexGoldRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = com.google.firebase.Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google primero.")
    }

    fun observeLendingConfig(): Flow<LendingConfig> =
        db.collection("config").document("lending_settings")
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(LendingConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: LendingConfig()
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                if (firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    emit(LendingConfig())
                } else {
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, "config/lending_settings")
                    emit(LendingConfig())
                }
            }

    fun observeBorrowerProfile(userId: String): Flow<BorrowerProfile?> = flow {
        if (userId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(BorrowerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserLoans(userId: String): Flow<List<Loan>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "loans"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Loan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.startDateEpochMs }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeInstallments(loanId: String, userId: String, asAdmin: Boolean = false): Flow<List<Installment>> = flow {
        if (loanId.isBlank() || userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "loans/$loanId/installments"
        val query = if (asAdmin) {
            db.collection("loans").document(loanId).collection("installments")
        } else {
            db.collection("loans").document(loanId).collection("installments")
                .whereEqualTo("userId", userId)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Installment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.installmentNumber }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserPayments(userId: String): Flow<List<PaymentProof>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "payments"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PaymentProof::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllBorrowers(): Flow<List<BorrowerProfile>> = flow {
        val uid = auth.currentUser?.uid.orEmpty()
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BorrowerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "users")
                    throw error
                }
        )
    }

    fun observeAllLoans(): Flow<List<Loan>> = flow {
        val uid = auth.currentUser?.uid.orEmpty()
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("loans")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Loan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.startDateEpochMs }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "loans")
                    throw error
                }
        )
    }

    fun observePendingDisbursementLoans(): Flow<List<Loan>> = flow {
        val uid = auth.currentUser?.uid.orEmpty()
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("loans")
                .whereEqualTo("status", LoanStatus.PENDING_DISBURSEMENT.name)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Loan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.startDateEpochMs }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        emit(emptyList())
                    } else {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, "loans")
                        throw error
                    }
                }
        )
    }

    fun observeAllPayments(): Flow<List<PaymentProof>> = flow {
        val uid = auth.currentUser?.uid.orEmpty()
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("payments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentProof::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "payments")
                    throw error
                }
        )
    }

    suspend fun checkIfAdminInDb(uid: String): Boolean {
        if (uid.isBlank()) return false
        return try {
            db.collection("admins").document(uid).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun registerBorrowerWithInitialLoan(
        fullName: String,
        username: String,
        cedula: String,
        email: String,
        phone: String,
        bankName: String,
        address: String,
        pin: String,
        biometricEnabled: Boolean,
        quote: LoanQuote,
        config: LendingConfig
    ): Result<Loan> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val claimsToCheck = listOf(
                Triple("CEDULA", cedula, "Ya existe una cuenta registrada con esta cédula."),
                Triple("EMAIL", email, "Ya existe una cuenta registrada con este correo electrónico."),
                Triple("USERNAME", username, "Este nombre de usuario ya está en uso."),
                Triple("PHONE", phone, "Ya existe una cuenta registrada con este número de teléfono.")
            )

            val claimDocs = mutableListOf<Pair<String, String>>()
            for ((type, rawValue, errorMsg) in claimsToCheck) {
                val claimId = SecurityUtils.buildClaimDocId(type, rawValue)
                val existing = db.collection("identity_claims").document(claimId).get().await()
                if (existing.exists() && existing.getString("ownerUid") != uid) {
                    return Result.failure(IllegalStateException(errorMsg))
                }
                if (!existing.exists()) {
                    claimDocs.add(claimId to type)
                }
            }

            val existingLoans = db.collection("loans")
                .whereEqualTo("userId", uid)
                .get()
                .await()
                .toObjects(Loan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (existingLoans.activeBlockingLoan() != null) {
                return Result.failure(
                    IllegalStateException(
                        "Ya tienes un crédito activo o en proceso. Completa todos tus pagos para poder optar por otro crédito."
                    )
                )
            }

            val salt = SecurityUtils.generateSaltHex()
            val pinHash = SecurityUtils.hashPin(pin, salt)
            val nowMs = System.currentTimeMillis()
            val contractNumber = LoanCalculator.generateContractNumber(nowMs)
            val contractText = LoanCalculator.buildPendingContractNotice(
                contractNumber = contractNumber,
                borrowerName = fullName.trim(),
                borrowerCedula = cedula.trim().uppercase(),
                principalBs = quote.principalBs,
                config = config
            )

            val loanRef = db.collection("loans").document()
            val loanId = loanRef.id

            val batch = db.batch()
            for ((claimId, type) in claimDocs) {
                batch.set(
                    db.collection("identity_claims").document(claimId),
                    mapOf(
                        "ownerUid" to uid,
                        "claimType" to type,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.set(
                db.collection("users").document(uid),
                mapOf(
                    "userId" to uid,
                    "fullName" to fullName.trim().take(80),
                    "username" to username.trim().lowercase().take(40),
                    "cedula" to cedula.trim().uppercase().take(24),
                    "email" to email.trim().lowercase().take(120),
                    "phone" to phone.trim().take(24),
                    "bankName" to bankName.trim().take(80),
                    "address" to address.trim().take(180),
                    "pinHash" to pinHash,
                    "pinSalt" to salt,
                    "biometricEnabled" to biometricEnabled,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val nextDue = 0L
            batch.set(
                loanRef,
                mapOf(
                    "userId" to uid,
                    "borrowerName" to fullName.trim().take(80),
                    "borrowerCedula" to cedula.trim().uppercase().take(24),
                    "borrowerEmail" to email.trim().lowercase().take(120),
                    "borrowerPhone" to phone.trim().take(24),
                    "borrowerBank" to bankName.trim().take(80),
                    "principalBs" to quote.principalBs,
                    "installmentCount" to quote.installmentCount.toLong(),
                    "frequency" to quote.frequency.name,
                    "weeklyCommissionPercent" to quote.weeklyCommissionPercent,
                    "chargePercent" to quote.chargePercent,
                    "profitBs" to quote.profitBs,
                    "totalPayableBs" to quote.totalPayableBs,
                    "installmentAmountBs" to quote.installmentAmountBs,
                    "paidAmountBs" to 0.0,
                    "remainingBalanceBs" to quote.totalPayableBs,
                    "paidInstallments" to 0L,
                    "moraDailyPercent" to quote.moraDailyPercent,
                    "lateFeePercent" to quote.lateFeePercent,
                    "moraAccruedBs" to 0.0,
                    "status" to LoanStatus.PENDING_DISBURSEMENT.name,
                    "startDateEpochMs" to nowMs,
                    "nextDueDateEpochMs" to nextDue,
                    "disbursedAtEpochMs" to 0L,
                    "disbursementRef" to "",
                    "disbursementNotified" to false,
                    "contractNumber" to contractNumber,
                    "contractText" to contractText,
                    "contractEmailSentAtMs" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            quote.scheduleDatesMs.forEachIndexed { idx, dueMs ->
                val instId = "cuota_${(idx + 1).toString().padStart(2, '0')}"
                batch.set(
                    loanRef.collection("installments").document(instId),
                    mapOf(
                        "loanId" to loanId,
                        "userId" to uid,
                        "installmentNumber" to (idx + 1).toLong(),
                        "dueDateEpochMs" to dueMs,
                        "amountBs" to quote.installmentAmountBs,
                        "lateFeeBs" to 0.0,
                        "paidAmountBs" to 0.0,
                        "status" to InstallmentStatus.PENDING.name,
                        "paidAtEpochMs" to 0L,
                        "lastPaymentId" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()

            Result.success(
                Loan(
                    id = loanId,
                    userId = uid,
                    borrowerName = fullName.trim(),
                    borrowerCedula = cedula.trim().uppercase(),
                    borrowerEmail = email.trim().lowercase(),
                    borrowerPhone = phone.trim(),
                    borrowerBank = bankName.trim(),
                    principalBs = quote.principalBs,
                    installmentCount = quote.installmentCount.toLong(),
                    frequency = quote.frequency.name,
                    weeklyCommissionPercent = quote.weeklyCommissionPercent,
                    chargePercent = quote.chargePercent,
                    profitBs = quote.profitBs,
                    totalPayableBs = quote.totalPayableBs,
                    installmentAmountBs = quote.installmentAmountBs,
                    paidAmountBs = 0.0,
                    remainingBalanceBs = quote.totalPayableBs,
                    paidInstallments = 0L,
                    moraDailyPercent = quote.moraDailyPercent,
                    lateFeePercent = quote.lateFeePercent,
                    moraAccruedBs = 0.0,
                    status = LoanStatus.PENDING_DISBURSEMENT.name,
                    startDateEpochMs = nowMs,
                    nextDueDateEpochMs = nextDue,
                    disbursedAtEpochMs = 0L,
                    disbursementRef = "",
                    disbursementNotified = false,
                    contractNumber = contractNumber,
                    contractText = contractText,
                    contractEmailSentAtMs = 0L
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun createAdditionalLoan(
        profile: BorrowerProfile,
        quote: LoanQuote,
        config: LendingConfig
    ): Result<Loan> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val existingLoans = db.collection("loans")
                .whereEqualTo("userId", uid)
                .get()
                .await()
                .toObjects(Loan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (existingLoans.activeBlockingLoan() != null) {
                return Result.failure(
                    IllegalStateException(
                        "Solo se permite un crédito activo por persona. Completa todas las cuotas de tu crédito actual para poder optar por otro."
                    )
                )
            }
            val nowMs = System.currentTimeMillis()
            val contractNumber = LoanCalculator.generateContractNumber(nowMs)
            val contractText = LoanCalculator.buildPendingContractNotice(
                contractNumber = contractNumber,
                borrowerName = profile.fullName,
                borrowerCedula = profile.cedula,
                principalBs = quote.principalBs,
                config = config
            )

            val loanRef = db.collection("loans").document()
            val loanId = loanRef.id
            val nextDue = 0L

            val batch = db.batch()
            batch.set(
                loanRef,
                mapOf(
                    "userId" to uid,
                    "borrowerName" to profile.fullName,
                    "borrowerCedula" to profile.cedula,
                    "borrowerEmail" to profile.email,
                    "borrowerPhone" to profile.phone,
                    "borrowerBank" to profile.bankName.trim().take(80),
                    "principalBs" to quote.principalBs,
                    "installmentCount" to quote.installmentCount.toLong(),
                    "frequency" to quote.frequency.name,
                    "weeklyCommissionPercent" to quote.weeklyCommissionPercent,
                    "chargePercent" to quote.chargePercent,
                    "profitBs" to quote.profitBs,
                    "totalPayableBs" to quote.totalPayableBs,
                    "installmentAmountBs" to quote.installmentAmountBs,
                    "paidAmountBs" to 0.0,
                    "remainingBalanceBs" to quote.totalPayableBs,
                    "paidInstallments" to 0L,
                    "moraDailyPercent" to quote.moraDailyPercent,
                    "lateFeePercent" to quote.lateFeePercent,
                    "moraAccruedBs" to 0.0,
                    "status" to LoanStatus.PENDING_DISBURSEMENT.name,
                    "startDateEpochMs" to nowMs,
                    "nextDueDateEpochMs" to nextDue,
                    "disbursedAtEpochMs" to 0L,
                    "disbursementRef" to "",
                    "disbursementNotified" to false,
                    "contractNumber" to contractNumber,
                    "contractText" to contractText,
                    "contractEmailSentAtMs" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            quote.scheduleDatesMs.forEachIndexed { idx, dueMs ->
                val instId = "cuota_${(idx + 1).toString().padStart(2, '0')}"
                batch.set(
                    loanRef.collection("installments").document(instId),
                    mapOf(
                        "loanId" to loanId,
                        "userId" to uid,
                        "installmentNumber" to (idx + 1).toLong(),
                        "dueDateEpochMs" to dueMs,
                        "amountBs" to quote.installmentAmountBs,
                        "lateFeeBs" to 0.0,
                        "paidAmountBs" to 0.0,
                        "status" to InstallmentStatus.PENDING.name,
                        "paidAtEpochMs" to 0L,
                        "lastPaymentId" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(
                Loan(
                    id = loanId,
                    userId = uid,
                    borrowerName = profile.fullName,
                    borrowerCedula = profile.cedula,
                    borrowerEmail = profile.email,
                    borrowerPhone = profile.phone,
                    borrowerBank = profile.bankName.trim(),
                    principalBs = quote.principalBs,
                    installmentCount = quote.installmentCount.toLong(),
                    frequency = quote.frequency.name,
                    weeklyCommissionPercent = quote.weeklyCommissionPercent,
                    chargePercent = quote.chargePercent,
                    profitBs = quote.profitBs,
                    totalPayableBs = quote.totalPayableBs,
                    installmentAmountBs = quote.installmentAmountBs,
                    paidAmountBs = 0.0,
                    remainingBalanceBs = quote.totalPayableBs,
                    paidInstallments = 0L,
                    moraDailyPercent = quote.moraDailyPercent,
                    lateFeePercent = quote.lateFeePercent,
                    moraAccruedBs = 0.0,
                    status = LoanStatus.PENDING_DISBURSEMENT.name,
                    startDateEpochMs = nowMs,
                    nextDueDateEpochMs = nextDue,
                    disbursedAtEpochMs = 0L,
                    disbursementRef = "",
                    disbursementNotified = false,
                    contractNumber = contractNumber,
                    contractText = contractText,
                    contractEmailSentAtMs = 0L
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "loans")
            Result.failure(e)
        }
    }

    suspend fun updateBiometricPreference(userId: String, enabled: Boolean): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(uid == userId) { "No autorizado" }
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "biometricEnabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$userId")
            Result.failure(e)
        }
    }

    suspend fun submitValidatedPayment(
        loan: Loan,
        installment: Installment,
        allInstallments: List<Installment>,
        receiptImageBase64: String,
        reportedAmountBs: Double,
        referenceNumber: String,
        bankName: String,
        aiValidationStatus: AiValidationStatus,
        aiSummary: String,
        aiConfidence: Double
    ): Result<Boolean> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            if (installment.status == InstallmentStatus.PAID.name) {
                return Result.failure(IllegalStateException("Esta cuota ya se encuentra pagada."))
            }
            val autoApproved = aiValidationStatus == AiValidationStatus.AUTO_APPROVED
            val paymentRef = db.collection("payments").document()
            val paymentId = paymentRef.id
            val nowMs = System.currentTimeMillis()
            val expectedTotal = LoanCalculator.round2(installment.amountBs + installment.lateFeeBs)

            val batch = db.batch()
            batch.set(
                paymentRef,
                mapOf(
                    "loanId" to loan.id,
                    "installmentId" to installment.id,
                    "installmentNumber" to installment.installmentNumber,
                    "userId" to uid,
                    "borrowerName" to loan.borrowerName,
                    "borrowerCedula" to loan.borrowerCedula,
                    "expectedAmountBs" to expectedTotal,
                    "reportedAmountBs" to LoanCalculator.round2(reportedAmountBs),
                    "referenceNumber" to referenceNumber.take(60),
                    "bankName" to bankName.take(60),
                    "receiptImageBase64" to receiptImageBase64,
                    "aiValidationStatus" to aiValidationStatus.name,
                    "aiSummary" to aiSummary.take(500),
                    "aiConfidence" to aiConfidence.coerceIn(0.0, 1.0),
                    "adminStatus" to if (autoApproved) AdminPaymentStatus.APPROVED.name else AdminPaymentStatus.PENDING.name,
                    "adminNotes" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val instRef = db.collection("loans").document(loan.id)
                .collection("installments").document(installment.id)

            if (autoApproved) {
                val creditedAmount = if (reportedAmountBs >= expectedTotal * 0.98) expectedTotal else reportedAmountBs
                batch.update(
                    instRef,
                    mapOf(
                        "status" to InstallmentStatus.PAID.name,
                        "paidAmountBs" to LoanCalculator.round2(creditedAmount),
                        "paidAtEpochMs" to nowMs,
                        "lastPaymentId" to paymentId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val newPaidAmount = LoanCalculator.round2(loan.paidAmountBs + creditedAmount)
                val rawRemaining = LoanCalculator.round2((loan.totalPayableBs + loan.moraAccruedBs - newPaidAmount).coerceAtLeast(0.0))
                val newPaidCount = (loan.paidInstallments + 1L).coerceAtMost(loan.installmentCount)
                val nextPending = allInstallments
                    .filter { it.id != installment.id && it.status != InstallmentStatus.PAID.name }
                    .minByOrNull { it.installmentNumber }
                val isFullyPaid = rawRemaining <= 0.05 || newPaidCount >= loan.installmentCount
                val newStatus = if (isFullyPaid) LoanStatus.PAID.name else LoanStatus.ACTIVE.name
                val finalRemaining = if (isFullyPaid) 0.0 else rawRemaining

                batch.update(
                    db.collection("loans").document(loan.id),
                    mapOf(
                        "paidAmountBs" to newPaidAmount,
                        "remainingBalanceBs" to finalRemaining,
                        "paidInstallments" to newPaidCount,
                        "nextDueDateEpochMs" to if (isFullyPaid) 0L else (nextPending?.dueDateEpochMs ?: 0L),
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    instRef,
                    mapOf(
                        "status" to InstallmentStatus.IN_REVIEW.name,
                        "lastPaymentId" to paymentId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(autoApproved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "payments")
            Result.failure(e)
        }
    }

    suspend fun acknowledgeDisbursementNotification(loanId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("loans").document(loanId)
                .update(
                    mapOf(
                        "disbursementNotified" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "loans/$loanId")
            Result.failure(e)
        }
    }

    // --- ADMIN OPERATIONS ---

    suspend fun adminConfirmDisbursement(loan: Loan, reference: String): Result<Unit> {
        return try {
            requireUserId()
            val nowMs = System.currentTimeMillis()
            val freq = LoanFrequency.fromRaw(loan.frequency)
            val instSnap = db.collection("loans").document(loan.id)
                .collection("installments")
                .get()
                .await()
            val installments = instSnap.toObjects(
                Installment::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedBy { it.installmentNumber }

            val config = try {
                db.collection("config").document("lending_settings").get().await()
                    .toObject(LendingConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: LendingConfig()
            } catch (_: Exception) {
                LendingConfig()
            }

            val batch = db.batch()
            var firstDueMs = nowMs + freq.daysPerStep * 86_400_000L
            val approvedDatesMs = mutableListOf<Long>()
            installments.forEach { inst ->
                val newDue = nowMs + inst.installmentNumber * freq.daysPerStep * 86_400_000L
                approvedDatesMs.add(newDue)
                if (inst.installmentNumber == 1L) {
                    firstDueMs = newDue
                }
                batch.update(
                    db.collection("loans").document(loan.id)
                        .collection("installments").document(inst.id),
                    mapOf(
                        "dueDateEpochMs" to newDue,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val userSnap = try {
                db.collection("users").document(loan.userId).get().await()
            } catch (_: Exception) {
                null
            }
            val borrowerAddress = userSnap?.getString("address").orEmpty()
            val borrowerBank = loan.borrowerBank.ifBlank { userSnap?.getString("bankName").orEmpty() }

            val approvedQuote = LoanQuote(
                principalBs = loan.principalBs,
                installmentCount = loan.installmentCount.toInt(),
                frequency = freq,
                weeklyCommissionPercent = loan.weeklyCommissionPercent,
                chargePercent = loan.chargePercent,
                profitBs = loan.profitBs,
                totalPayableBs = loan.totalPayableBs,
                installmentAmountBs = loan.installmentAmountBs,
                moraDailyPercent = loan.moraDailyPercent,
                lateFeePercent = loan.lateFeePercent,
                graceDays = config.graceDays,
                scheduleDatesMs = approvedDatesMs
            )
            val fullContractText = LoanCalculator.buildDigitalContract(
                contractNumber = loan.contractNumber,
                borrowerName = loan.borrowerName,
                borrowerCedula = loan.borrowerCedula,
                borrowerEmail = loan.borrowerEmail,
                borrowerPhone = loan.borrowerPhone,
                borrowerAddress = borrowerAddress,
                quote = approvedQuote,
                config = config,
                startEpochMs = nowMs,
                borrowerBank = borrowerBank
            )

            batch.update(
                db.collection("loans").document(loan.id),
                mapOf(
                    "status" to LoanStatus.ACTIVE.name,
                    "startDateEpochMs" to nowMs,
                    "nextDueDateEpochMs" to firstDueMs,
                    "disbursedAtEpochMs" to nowMs,
                    "disbursementRef" to reference.trim().take(60),
                    "disbursementNotified" to false,
                    "contractText" to fullContractText,
                    "contractEmailSentAtMs" to nowMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "loans/${loan.id}")
            Result.failure(e)
        }
    }

    suspend fun adminSaveLendingConfig(config: LendingConfig): Result<Unit> {
        return try {
            requireUserId()
            db.collection("config").document("lending_settings")
                .set(
                    mapOf(
                        "companyName" to config.companyName.trim().take(60),
                        "brandDisplayName" to config.brandDisplayName.trim().take(60),
                        "adminContactEmail" to config.adminContactEmail.trim().take(120),
                        "minAmountBs" to config.minAmountBs,
                        "maxAmountBs" to config.maxAmountBs.coerceAtLeast(config.minAmountBs),
                        "weeklyCommissionPercent" to config.weeklyCommissionPercent.coerceIn(0.0, 100.0),
                        "moraDailyPercent" to config.moraDailyPercent.coerceIn(0.0, 100.0),
                        "lateFeePercent" to config.lateFeePercent.coerceIn(0.0, 100.0),
                        "graceDays" to config.graceDays.coerceIn(0L, 30L),
                        "tier1Percent" to config.tier1Percent.coerceIn(0.0, 200.0),
                        "tier2Percent" to config.tier2Percent.coerceIn(0.0, 200.0),
                        "tier3Percent" to config.tier3Percent.coerceIn(0.0, 200.0),
                        "tier4Percent" to config.tier4Percent.coerceIn(0.0, 200.0),
                        "tier6Percent" to config.tier6Percent.coerceIn(0.0, 200.0),
                        "tier8Percent" to config.tier8Percent.coerceIn(0.0, 200.0),
                        "tier12Percent" to config.tier12Percent.coerceIn(0.0, 200.0),
                        "pagoMovilBank" to config.pagoMovilBank.trim().take(80),
                        "pagoMovilPhone" to config.pagoMovilPhone.trim().take(30),
                        "pagoMovilId" to config.pagoMovilId.trim().take(30),
                        "contractFooterNote" to config.contractFooterNote.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "config/lending_settings")
            Result.failure(e)
        }
    }

    suspend fun adminUpdateBorrowerStatus(userId: String, status: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("users").document(userId)
                .update(
                    mapOf(
                        "status" to status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$userId")
            Result.failure(e)
        }
    }

    suspend fun adminUpdateLoanTerms(
        loan: Loan,
        newPrincipalBs: Double,
        newChargePercent: Double,
        newWeeklyCommissionPercent: Double,
        newMoraDailyPercent: Double,
        newLateFeePercent: Double,
        newStartDateEpochMs: Long,
        newStatus: LoanStatus
    ): Result<Unit> {
        return try {
            requireUserId()
            val newProfit = LoanCalculator.round2(newPrincipalBs * (newChargePercent / 100.0))
            val newTotal = LoanCalculator.round2(newPrincipalBs + newProfit)
            val newInstallmentAmt = LoanCalculator.round2(newTotal / loan.installmentCount.coerceAtLeast(1L))
            val newRemaining = LoanCalculator.round2((newTotal + loan.moraAccruedBs - loan.paidAmountBs).coerceAtLeast(0.0))

            db.collection("loans").document(loan.id)
                .update(
                    mapOf(
                        "principalBs" to LoanCalculator.round2(newPrincipalBs),
                        "chargePercent" to newChargePercent,
                        "weeklyCommissionPercent" to newWeeklyCommissionPercent,
                        "profitBs" to newProfit,
                        "totalPayableBs" to newTotal,
                        "installmentAmountBs" to newInstallmentAmt,
                        "remainingBalanceBs" to newRemaining,
                        "moraDailyPercent" to newMoraDailyPercent,
                        "lateFeePercent" to newLateFeePercent,
                        "startDateEpochMs" to newStartDateEpochMs,
                        "status" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "loans/${loan.id}")
            Result.failure(e)
        }
    }

    suspend fun adminSetInstallmentState(
        loan: Loan,
        installment: Installment,
        allInstallments: List<Installment>,
        newStatus: InstallmentStatus,
        newDueDateEpochMs: Long,
        newLateFeeBs: Double
    ): Result<Unit> {
        return try {
            requireUserId()
            val nowMs = System.currentTimeMillis()
            val expected = LoanCalculator.round2(installment.amountBs + newLateFeeBs)
            val newPaidForInst = if (newStatus == InstallmentStatus.PAID) expected else 0.0
            val newPaidAt = if (newStatus == InstallmentStatus.PAID) nowMs else 0L

            val updatedInstallments = allInstallments.map {
                if (it.id == installment.id) {
                    it.copy(
                        status = newStatus.name,
                        dueDateEpochMs = newDueDateEpochMs,
                        lateFeeBs = LoanCalculator.round2(newLateFeeBs),
                        paidAmountBs = newPaidForInst,
                        paidAtEpochMs = newPaidAt
                    )
                } else it
            }

            val totalMora = LoanCalculator.round2(updatedInstallments.sumOf { it.lateFeeBs })
            val totalPaid = LoanCalculator.round2(updatedInstallments.sumOf { it.paidAmountBs })
            val paidCount = updatedInstallments.count { it.status == InstallmentStatus.PAID.name }.toLong()
            val totalDueWithMora = LoanCalculator.round2(loan.totalPayableBs + totalMora)
            val rawRemaining = LoanCalculator.round2((totalDueWithMora - totalPaid).coerceAtLeast(0.0))
            val nextPending = updatedInstallments
                .filter { it.status != InstallmentStatus.PAID.name }
                .minByOrNull { it.installmentNumber }
            val loanStatus = when {
                loan.status == LoanStatus.CANCELLED.name -> LoanStatus.CANCELLED.name
                rawRemaining <= 0.05 || paidCount >= loan.installmentCount -> LoanStatus.PAID.name
                updatedInstallments.any { it.status == InstallmentStatus.OVERDUE.name } -> LoanStatus.OVERDUE.name
                else -> LoanStatus.ACTIVE.name
            }
            val newRemaining = if (loanStatus == LoanStatus.PAID.name) 0.0 else rawRemaining

            val batch = db.batch()
            batch.update(
                db.collection("loans").document(loan.id)
                    .collection("installments").document(installment.id),
                mapOf(
                    "status" to newStatus.name,
                    "dueDateEpochMs" to newDueDateEpochMs,
                    "lateFeeBs" to LoanCalculator.round2(newLateFeeBs),
                    "paidAmountBs" to newPaidForInst,
                    "paidAtEpochMs" to newPaidAt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("loans").document(loan.id),
                mapOf(
                    "moraAccruedBs" to totalMora,
                    "paidAmountBs" to totalPaid,
                    "remainingBalanceBs" to newRemaining,
                    "paidInstallments" to paidCount,
                    "nextDueDateEpochMs" to (nextPending?.dueDateEpochMs ?: 0L),
                    "status" to loanStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "loans/${loan.id}/installments/${installment.id}")
            Result.failure(e)
        }
    }

    suspend fun adminReviewPayment(
        payment: PaymentProof,
        approve: Boolean,
        notes: String
    ): Result<Unit> {
        return try {
            requireUserId()
            val loanSnap = db.collection("loans").document(payment.loanId).get().await()
            val loan = loanSnap.toObject(Loan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Préstamo no encontrado"))

            val instSnap = db.collection("loans").document(payment.loanId)
                .collection("installments").get().await()
            val allInstallments = instSnap.toObjects(
                Installment::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val targetInst = allInstallments.firstOrNull { it.id == payment.installmentId }
                ?: return Result.failure(IllegalStateException("Cuota no encontrada"))

            val nowMs = System.currentTimeMillis()
            val targetStatus = if (approve) InstallmentStatus.PAID else InstallmentStatus.PENDING
            val credited = if (approve) {
                if (payment.reportedAmountBs > 0.0) payment.reportedAmountBs else (targetInst.amountBs + targetInst.lateFeeBs)
            } else 0.0

            val updatedInstallments = allInstallments.map {
                if (it.id == targetInst.id) {
                    it.copy(
                        status = targetStatus.name,
                        paidAmountBs = LoanCalculator.round2(credited),
                        paidAtEpochMs = if (approve) nowMs else 0L
                    )
                } else it
            }

            val totalPaid = LoanCalculator.round2(updatedInstallments.sumOf { it.paidAmountBs })
            val totalMora = LoanCalculator.round2(updatedInstallments.sumOf { it.lateFeeBs })
            val paidCount = updatedInstallments.count { it.status == InstallmentStatus.PAID.name }.toLong()
            val rawRemaining = LoanCalculator.round2((loan.totalPayableBs + totalMora - totalPaid).coerceAtLeast(0.0))
            val nextPending = updatedInstallments
                .filter { it.status != InstallmentStatus.PAID.name }
                .minByOrNull { it.installmentNumber }
            val isFullyPaid = rawRemaining <= 0.05 || paidCount >= loan.installmentCount
            val newLoanStatus = if (isFullyPaid) LoanStatus.PAID.name else LoanStatus.ACTIVE.name
            val newRemaining = if (isFullyPaid) 0.0 else rawRemaining

            val batch = db.batch()
            batch.update(
                db.collection("payments").document(payment.id),
                mapOf(
                    "adminStatus" to if (approve) AdminPaymentStatus.APPROVED.name else AdminPaymentStatus.REJECTED.name,
                    "adminNotes" to notes.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("loans").document(payment.loanId)
                    .collection("installments").document(payment.installmentId),
                mapOf(
                    "status" to targetStatus.name,
                    "paidAmountBs" to LoanCalculator.round2(credited),
                    "paidAtEpochMs" to if (approve) nowMs else 0L,
                    "lastPaymentId" to payment.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("loans").document(payment.loanId),
                mapOf(
                    "paidAmountBs" to totalPaid,
                    "remainingBalanceBs" to newRemaining,
                    "paidInstallments" to paidCount,
                    "nextDueDateEpochMs" to (nextPending?.dueDateEpochMs ?: 0L),
                    "status" to newLoanStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "payments/${payment.id}")
            Result.failure(e)
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
