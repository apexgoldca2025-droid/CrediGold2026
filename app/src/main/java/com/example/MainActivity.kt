package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.ReceiptValidationService
import com.example.data.ApexGoldRepository
import com.example.firebase.configureAppCheck
import com.example.model.LoanStatus
import com.example.ui.admin.AdminPanelScreen
import com.example.ui.auth.ApexBlueBackground
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.BiometricLockScreen
import com.example.ui.auth.WelcomeScreen
import com.example.ui.auth.signOutUser
import com.example.ui.borrower.BorrowerDashboardScreen
import com.example.ui.registration.OnboardingRegistrationScreen
import com.example.ui.theme.ApexGoldTheme
import com.example.util.ContractPdfHelper
import com.example.util.NotificationHelper
import com.example.viewmodel.ApexGoldViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : FragmentActivity() {
    private var openAdminTrigger by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before rendering UI or creating ViewModels
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        if (intent?.getBooleanExtra(NotificationHelper.EXTRA_OPEN_ADMIN_PANEL, false) == true) {
            openAdminTrigger = true
        }

        setContent {
            ApexGoldTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppContent(
                        openAdminRequested = openAdminTrigger,
                        onOpenAdminConsumed = { openAdminTrigger = false }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(NotificationHelper.EXTRA_OPEN_ADMIN_PANEL, false)) {
            openAdminTrigger = true
        }
    }
}

@Composable
fun AppContent(
    openAdminRequested: Boolean = false,
    onOpenAdminConsumed: () -> Unit = {}
) {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        key(user.uid) {
            AuthenticatedSessionHost(
                user = user,
                openAdminRequested = openAdminRequested,
                onOpenAdminConsumed = onOpenAdminConsumed
            )
        }
    }
}

@Composable
private fun AuthenticatedSessionHost(
    user: FirebaseUser,
    openAdminRequested: Boolean = false,
    onOpenAdminConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: ApexGoldViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ApexGoldViewModel(
                    repository = ApexGoldRepository(db),
                    receiptValidator = ReceiptValidationService(),
                    currentUserId = user.uid,
                    currentUserEmail = user.email.orEmpty(),
                    isEmailVerified = user.isEmailVerified
                )
            }
        }
    )

    val config by viewModel.lendingConfig.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val loansState by viewModel.loansState.collectAsStateWithLifecycle()
    val installments by viewModel.activeLoanInstallments.collectAsStateWithLifecycle()
    val userPayments by viewModel.userPayments.collectAsStateWithLifecycle()
    val selectedLoanId by viewModel.selectedLoanId.collectAsStateWithLifecycle()

    val isAppUnlocked by viewModel.isAppUnlocked.collectAsStateWithLifecycle()
    val showWelcome by viewModel.showWelcomeBanner.collectAsStateWithLifecycle()
    val isAdminOpen by viewModel.isAdminPanelActive.collectAsStateWithLifecycle()

    val pendingDisbursementAlerts by viewModel.pendingDisbursementAlerts.collectAsStateWithLifecycle()
    val adminBorrowers by viewModel.adminBorrowers.collectAsStateWithLifecycle()
    val adminLoans by viewModel.adminLoans.collectAsStateWithLifecycle()
    val adminPayments by viewModel.adminPayments.collectAsStateWithLifecycle()
    val adminInstallments by viewModel.adminSelectedLoanInstallments.collectAsStateWithLifecycle()

    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val pendingContract by viewModel.pendingContractDispatch.collectAsStateWithLifecycle()
    val paymentFeedback by viewModel.paymentFeedback.collectAsStateWithLifecycle()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* notification channel ready either way */ }
    )

    LaunchedEffect(Unit) {
        NotificationHelper.ensureBorrowerChannel(context)
        if (viewModel.isAdminVerified) {
            NotificationHelper.ensureAdminChannel(context)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(openAdminRequested, viewModel.isAdminVerified) {
        if (openAdminRequested && viewModel.isAdminVerified) {
            viewModel.openAdminPanel()
            onOpenAdminConsumed()
        } else if (openAdminRequested) {
            onOpenAdminConsumed()
        }
    }

    // Automatic Admin notifications ONLY for the verified Admin account
    val seenAdminRequestIds = remember { mutableSetOf<String>() }
    LaunchedEffect(pendingDisbursementAlerts, viewModel.isAdminVerified) {
        if (!viewModel.isAdminVerified) return@LaunchedEffect
        pendingDisbursementAlerts.forEach { loan ->
            if (seenAdminRequestIds.add(loan.id)) {
                NotificationHelper.notifyAdminNewLoanRequest(context, loan)
            }
        }
    }

    // Automatic Borrower notification once Admin confirms disbursement
    val seenBorrowerDisbursedIds = remember { mutableSetOf<String>() }
    LaunchedEffect(loansState) {
        val currentLoans = (loansState as? UiState.Success)?.data.orEmpty()
        currentLoans.forEach { loan ->
            if (loan.status == LoanStatus.ACTIVE.name &&
                loan.disbursedAtEpochMs > 0L &&
                !loan.disbursementNotified &&
                seenBorrowerDisbursedIds.add(loan.id)
            ) {
                NotificationHelper.notifyBorrowerDisbursed(context, loan)
            }
        }
    }

    // Automatically launch email contract PDF dispatch only after Admin approves disbursement
    LaunchedEffect(pendingContract?.id, pendingContract?.status) {
        val contractLoan = pendingContract ?: return@LaunchedEffect
        if (contractLoan.status != LoanStatus.PENDING_DISBURSEMENT.name) {
            ContractPdfHelper.generatePdfAndOpenEmail(
                context = context,
                contractNumber = contractLoan.contractNumber,
                borrowerEmail = contractLoan.borrowerEmail,
                borrowerName = contractLoan.borrowerName,
                contractText = contractLoan.contractText
            )
            viewModel.clearPendingContractDispatch()
        } else {
            viewModel.clearPendingContractDispatch()
        }
    }

    val handleSignOut: () -> Unit = {
        signOutUser(credentialManager = credentialManager, scope = scope)
    }

    if (isAdminOpen) {
        AdminPanelScreen(
            isAdminVerified = viewModel.isAdminVerified,
            currentUserEmail = user.email.orEmpty(),
            config = config,
            borrowers = adminBorrowers,
            loans = adminLoans,
            payments = adminPayments,
            selectedLoanInstallments = adminInstallments,
            isSubmitting = isSubmitting,
            actionMessage = actionMessage,
            onSelectLoan = viewModel::selectAdminLoan,
            onSaveConfig = viewModel::adminSaveConfig,
            onToggleBorrowerStatus = viewModel::adminToggleBorrowerStatus,
            onUpdateLoanTerms = viewModel::adminUpdateLoanTerms,
            onSetInstallmentState = viewModel::adminSetInstallmentState,
            onReviewPayment = viewModel::adminReviewPayment,
            onConfirmDisbursement = viewModel::adminConfirmDisbursement,
            onDismissActionMessage = viewModel::clearActionMessage,
            onClose = viewModel::closeAdminPanel
        )
        return
    }

    when (val state = profileState) {
        is UiState.Loading -> {
            ApexBlueBackground {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = com.example.ui.theme.ApexGoldBright)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Conectando con ApexGold...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = androidx.compose.ui.graphics.Color.White
                        )
                    }
                }
            }
        }

        is UiState.Error -> {
            ApexBlueBackground {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = handleSignOut) {
                            Text("Cerrar sesión")
                        }
                    }
                }
            }
        }

        is UiState.Success -> {
            val adminBadgeCount = if (viewModel.isAdminVerified) pendingDisbursementAlerts.size else 0
            val profile = state.data
            if (profile == null) {
                OnboardingRegistrationScreen(
                    defaultEmail = user.email.orEmpty(),
                    defaultName = user.displayName.orEmpty(),
                    config = config,
                    isSubmitting = isSubmitting,
                    errorMessage = actionMessage,
                    pendingAdminCount = adminBadgeCount,
                    onOpenAdminLock = viewModel::openAdminPanel,
                    onSignOut = handleSignOut,
                    onSubmitRegistration = { fullName, username, cedula, email, phone, address, pin, biometric, quote ->
                        viewModel.registerAndCreateInitialLoan(
                            fullName = fullName,
                            username = username,
                            cedula = cedula,
                            email = email,
                            phone = phone,
                            address = address,
                            pin = pin,
                            biometricEnabled = biometric,
                            quote = quote,
                            config = config
                        )
                    }
                )
            } else if (!isAppUnlocked) {
                BiometricLockScreen(
                    profile = profile,
                    pendingAdminCount = adminBadgeCount,
                    onUnlockSuccess = viewModel::unlockWithBiometric,
                    onVerifyPin = { pin -> viewModel.unlockWithPin(pin, profile) },
                    onOpenAdminLock = viewModel::openAdminPanel,
                    onSignOut = handleSignOut
                )
            } else if (showWelcome) {
                val loansCount = (loansState as? UiState.Success)?.data?.size ?: 0
                WelcomeScreen(
                    borrowerName = profile.fullName,
                    activeLoansCount = loansCount,
                    pendingAdminCount = adminBadgeCount,
                    onContinue = viewModel::dismissWelcomeScreen,
                    onOpenAdminLock = viewModel::openAdminPanel
                )
            } else {
                val loans = (loansState as? UiState.Success)?.data.orEmpty()
                BorrowerDashboardScreen(
                    profile = profile,
                    config = config,
                    loans = loans,
                    selectedLoanId = selectedLoanId,
                    installments = installments,
                    payments = userPayments,
                    isSubmitting = isSubmitting,
                    actionMessage = actionMessage,
                    paymentFeedback = paymentFeedback,
                    pendingAdminCount = adminBadgeCount,
                    onSelectLoan = viewModel::selectLoan,
                    onRequestNewLoan = { quote, onDone ->
                        viewModel.requestNewLoan(profile, quote, config, onDone)
                    },
                    onSubmitPaymentCapture = { loan, inst, bitmap, base64, ref, onDone ->
                        viewModel.submitPaymentCapture(
                            loan = loan,
                            installment = inst,
                            allInstallments = installments,
                            receiptBitmap = bitmap,
                            receiptBase64 = base64,
                            manualReference = ref,
                            config = config,
                            onComplete = onDone
                        )
                    },
                    onToggleBiometric = viewModel::toggleBiometricPreference,
                    onAcknowledgeDisbursement = viewModel::acknowledgeDisbursement,
                    onOpenAdminLock = viewModel::openAdminPanel,
                    onSignOut = handleSignOut,
                    onDismissActionMessage = viewModel::clearActionMessage,
                    onDismissPaymentFeedback = viewModel::clearPaymentFeedback
                )
            }
        }
    }
}
