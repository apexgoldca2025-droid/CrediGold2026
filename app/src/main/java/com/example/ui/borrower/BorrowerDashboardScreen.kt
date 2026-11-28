package com.example.ui.borrower

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AdminPaymentStatus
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
import com.example.ui.auth.AdminLockIconButton
import com.example.ui.auth.ApexBlueBackground
import com.example.ui.auth.DeveloperFooter
import com.example.ui.registration.LoanSimulatorStep
import com.example.ui.theme.ApexAmber
import com.example.ui.theme.ApexAmberContainer
import com.example.ui.theme.ApexCrimson
import com.example.ui.theme.ApexCrimsonContainer
import com.example.ui.theme.ApexEmerald
import com.example.ui.theme.ApexEmeraldContainer
import com.example.ui.theme.ApexGoldBright
import com.example.ui.theme.ApexGoldDark
import com.example.ui.theme.ApexObsidian
import com.example.util.ContractPdfHelper
import com.example.util.FormatUtils
import com.example.util.MediaUtils
import com.example.viewmodel.PaymentFeedback
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BorrowerDashboardScreen(
    profile: BorrowerProfile,
    config: LendingConfig,
    loans: List<Loan>,
    selectedLoanId: String?,
    installments: List<Installment>,
    payments: List<PaymentProof>,
    isSubmitting: Boolean,
    actionMessage: String?,
    paymentFeedback: PaymentFeedback?,
    pendingAdminCount: Int = 0,
    onSelectLoan: (String) -> Unit,
    onRequestNewLoan: (LoanQuote, () -> Unit) -> Unit,
    onSubmitPaymentCapture: (Loan, Installment, Bitmap, String, String, () -> Unit) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onAcknowledgeDisbursement: (Loan) -> Unit,
    onOpenAdminLock: () -> Unit,
    onSignOut: () -> Unit,
    onDismissActionMessage: () -> Unit,
    onDismissPaymentFeedback: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var contractLoan by remember { mutableStateOf<Loan?>(null) }
    var pdfExportLoan by remember { mutableStateOf<Loan?>(null) }
    var paymentTarget by remember { mutableStateOf<Pair<Loan, Installment>?>(null) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val exportLoan = pdfExportLoan
        pdfExportLoan = null
        if (uri != null && exportLoan != null) {
            val ok = ContractPdfHelper.writeContractPdfToUri(
                context = context,
                uri = uri,
                contractNumber = exportLoan.contractNumber,
                contractText = exportLoan.contractText
            )
            Toast.makeText(
                context,
                if (ok) "Contrato PDF completo guardado." else "No se pudo guardar el PDF.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val blockingLoan = remember(loans) { loans.activeBlockingLoan() }
    val activeLoan = blockingLoan

    val unnotifiedDisbursedLoan = remember(loans) {
        loans.firstOrNull {
            it.status == LoanStatus.ACTIVE.name &&
                it.disbursedAtEpochMs > 0L &&
                !it.disbursementNotified
        }
    }

    LaunchedEffect(activeLoan?.id) {
        if (activeLoan != null && activeLoan.id != selectedLoanId) {
            onSelectLoan(activeLoan.id)
        }
    }

    if (selectedTab != 0) {
        BackHandler { selectedTab = 0 }
    }

    ApexBlueBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ApexObsidian.copy(alpha = 0.85f),
                        titleContentColor = Color.White,
                        actionIconContentColor = ApexGoldBright
                    ),
                    title = {
                        Column {
                            Text(
                                text = "${config.companyName} • ${config.brandDisplayName}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 21.sp,
                                color = Color.White
                            )
                            Text(
                                text = "Hola, ${profile.fullName.substringBefore(" ")}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                    },
                    actions = {
                        AdminLockIconButton(
                            pendingCount = pendingAdminCount,
                            tint = ApexGoldBright,
                            onClick = onOpenAdminLock
                        )
                    }
                )
            },
            bottomBar = {
                Surface(
                    color = Color(0xFF0E1D38),
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        NavigationBar(
                            containerColor = Color(0xFF0E1D38),
                            contentColor = Color.White,
                            windowInsets = WindowInsets(0, 0, 0, 0)
                        ) {
                            val navColors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ApexObsidian,
                                selectedTextColor = ApexGoldBright,
                                indicatorColor = ApexGoldBright,
                                unselectedIconColor = Color(0xFF94A3B8),
                                unselectedTextColor = Color(0xFF94A3B8)
                            )
                            NavigationBarItem(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                icon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null) },
                                label = { Text("Mi Crédito") },
                                colors = navColors,
                                modifier = Modifier.testTag("tab_credit")
                            )
                            NavigationBarItem(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                icon = { Icon(Icons.Rounded.AddCircle, contentDescription = null) },
                                label = { Text("Solicitar") },
                                colors = navColors,
                                modifier = Modifier.testTag("tab_request")
                            )
                            NavigationBarItem(
                                selected = selectedTab == 2,
                                onClick = { selectedTab = 2 },
                                icon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                label = { Text("Perfil") },
                                colors = navColors,
                                modifier = Modifier.testTag("tab_profile")
                            )
                        }
                        DeveloperFooter(
                            lightOnDark = true,
                            verticalPadding = 4.dp,
                            modifier = Modifier
                                .padding(bottom = 4.dp)
                                .testTag("fixed_developer_footer")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
            when (selectedTab) {
                0 -> CreditOverviewTab(
                    loans = loans,
                    activeLoan = activeLoan,
                    blockingLoan = blockingLoan,
                    installments = installments,
                    actionMessage = actionMessage,
                    onSelectLoan = onSelectLoan,
                    onOpenContract = { contractLoan = it },
                    onPayInstallment = { loan, inst -> paymentTarget = loan to inst },
                    onRequestTab = { selectedTab = 1 },
                    onDismissActionMessage = onDismissActionMessage
                )

                1 -> RequestNewLoanTab(
                    config = config,
                    blockingLoan = blockingLoan,
                    isSubmitting = isSubmitting,
                    onGoToActiveLoan = { loanId ->
                        onSelectLoan(loanId)
                        selectedTab = 0
                    },
                    onSubmitLoan = { quote ->
                        onRequestNewLoan(quote) { selectedTab = 0 }
                    }
                )

                2 -> ProfileTab(
                    profile = profile,
                    loans = loans,
                    payments = payments,
                    onToggleBiometric = onToggleBiometric,
                    onOpenContract = { contractLoan = it },
                    onSignOut = onSignOut
                )
            }
        }
    }
    }

    // Contract viewer dialog
    contractLoan?.let { loan ->
        val isPendingValidation = loan.status == LoanStatus.PENDING_DISBURSEMENT.name
        val displayText = if (isPendingValidation) {
            "CONTRATO PENDIENTE DE VALIDACIÓN Y APROBACIÓN\n" +
                "N° de Referencia: ${loan.contractNumber}\n\n" +
                "Tu solicitud está en espera de validación por el administrador. " +
                "El contrato definitivo y las fechas de cobro aparecerán únicamente cuando tu crédito sea aprobado y desembolsado."
        } else {
            loan.contractText
        }
        AlertDialog(
            onDismissRequest = { contractLoan = null },
            title = {
                Text(
                    text = if (isPendingValidation) "Contrato pendiente" else "Contrato ${loan.contractNumber}",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .height(340.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = displayText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (!isPendingValidation) {
                        OutlinedButton(
                            onClick = {
                                pdfExportLoan = loan
                                savePdfLauncher.launch("Contrato_${loan.contractNumber}.pdf")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_contract_pdf_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Guardar PDF completo")
                        }
                    }
                }
            },
            confirmButton = {
                if (!isPendingValidation) {
                    Button(
                        onClick = {
                            ContractPdfHelper.generatePdfAndOpenEmail(
                                context = context,
                                contractNumber = loan.contractNumber,
                                borrowerEmail = loan.borrowerEmail,
                                borrowerName = loan.borrowerName,
                                contractText = loan.contractText
                            )
                        }
                    ) {
                        Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Enviar por correo")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { contractLoan = null }) {
                    Text("Cerrar")
                }
            }
        )
    }

    // Payment capture modal sheet
    paymentTarget?.let { (loan, inst) ->
        PaymentCaptureBottomSheet(
            loan = loan,
            installment = inst,
            config = config,
            isSubmitting = isSubmitting,
            onDismiss = { if (!isSubmitting) paymentTarget = null },
            onSubmit = { bitmap, base64, ref ->
                onSubmitPaymentCapture(loan, inst, bitmap, base64, ref) {
                    paymentTarget = null
                }
            }
        )
    }

    // Automatic payment validation feedback dialog
    paymentFeedback?.let { feedback ->
        AlertDialog(
            onDismissRequest = onDismissPaymentFeedback,
            icon = {
                Icon(
                    imageVector = if (feedback.autoApproved) Icons.Rounded.CloudDone else Icons.Rounded.HourglassTop,
                    contentDescription = null,
                    tint = if (feedback.autoApproved) ApexEmerald else ApexAmber,
                    modifier = Modifier.size(40.dp)
                )
            },
            title = { Text(feedback.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(feedback.message, style = MaterialTheme.typography.bodyMedium)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Saldo actualizado:", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = FormatUtils.formatBs(feedback.updatedBalanceBs),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = onDismissPaymentFeedback) {
                    Text("Entendido")
                }
            }
        )
    }

    // Disbursement confirmation dialog ("El dinero fue desembolsado a su cuenta exitosamente")
    unnotifiedDisbursedLoan?.let { disbursedLoan ->
        AlertDialog(
            onDismissRequest = { onAcknowledgeDisbursement(disbursedLoan) },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = ApexEmerald,
                    modifier = Modifier.size(44.dp)
                )
            },
            title = { Text("¡Desembolso confirmado!") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "El dinero fue desembolsado a su cuenta exitosamente.",
                        style = MaterialTheme.typography.titleMedium,
                        color = ApexEmerald,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Monto acreditado: ${FormatUtils.formatBs(disbursedLoan.principalBs)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (disbursedLoan.disbursementRef.isNotBlank()) {
                        Text(
                            text = "Referencia de transferencia: ${disbursedLoan.disbursementRef}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (disbursedLoan.nextDueDateEpochMs > 0L) {
                        Text(
                            text = "Primera fecha de cobro: ${FormatUtils.formatDateWithDay(disbursedLoan.nextDueDateEpochMs)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onAcknowledgeDisbursement(disbursedLoan) },
                    modifier = Modifier.testTag("acknowledge_disbursement_button")
                ) {
                    Text("Ver mis fechas de pago")
                }
            }
        )
    }
}

@Composable
private fun CreditOverviewTab(
    loans: List<Loan>,
    activeLoan: Loan?,
    blockingLoan: Loan?,
    installments: List<Installment>,
    actionMessage: String?,
    onSelectLoan: (String) -> Unit,
    onOpenContract: (Loan) -> Unit,
    onPayInstallment: (Loan, Installment) -> Unit,
    onRequestTab: () -> Unit,
    onDismissActionMessage: () -> Unit
) {
    val hasCompletedLoans = remember(loans) { loans.any { it.status == LoanStatus.PAID.name } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!actionMessage.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onDismissActionMessage() }
                ) {
                    Text(
                        text = actionMessage,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        if (activeLoan == null) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1B345E)),
                    border = BorderStroke(1.5.dp, ApexGoldBright.copy(alpha = 0.50f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF213F73),
                                        Color(0xFF162B4F)
                                    )
                                )
                            )
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "SALDO PENDIENTE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexGoldBright
                                )
                                Text(
                                    text = FormatUtils.formatBs(0.0),
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontSize = 34.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            Surface(
                                color = ApexGoldBright.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "Disponible",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ApexGoldBright,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { 0f },
                            color = ApexGoldBright,
                            trackColor = Color.White.copy(alpha = 0.18f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Capital: ${FormatUtils.formatBs(0.0)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFCBD5E1)
                            )
                            Text(
                                text = "Cuotas: 0 de 0",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                        Text(
                            text = if (hasCompletedLoans) {
                                "Sin fechas de pago activas. Tu crédito anterior fue saldado y tu panel se reinició a cero."
                            } else {
                                "Aún no tienes créditos activos. Solicita tu financiamiento en bolívares con cuotas claras."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFCBD5E1)
                        )
                        Button(
                            onClick = onRequestTab,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ApexGoldBright,
                                contentColor = ApexObsidian
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("request_another_loan_button")
                        ) {
                            Text(
                                text = if (hasCompletedLoans) "Solicitar nuevo crédito" else "Solicitar financiamiento",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            if (hasCompletedLoans) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = ApexEmeraldContainer,
                            contentColor = Color.Black
                        ),
                        border = BorderStroke(1.dp, ApexEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("loan_paid_next_eligible_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ApexEmerald)
                                Text(
                                    text = "¡Cumpliste todos tus pagos!",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                            }
                            Text(
                                text = "Tu tabla y fechas de cobro se reiniciaron a ${FormatUtils.formatBs(0.0)}. Ya puedes optar por un nuevo financiamiento.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Black
                            )
                        }
                    }
                }
            }
        } else if (activeLoan.status == LoanStatus.PENDING_DISBURSEMENT.name) {
            item {
                PendingDisbursementCard(
                    loan = activeLoan,
                    onViewContract = { onOpenContract(activeLoan) }
                )
            }
        } else {
            val recentOrPending = installments.firstOrNull {
                it.status == InstallmentStatus.OVERDUE.name ||
                    it.status == InstallmentStatus.PENDING.name ||
                    it.status == InstallmentStatus.IN_REVIEW.name
            } ?: installments.lastOrNull()

            val otherInstallments = installments.filter { it.id != recentOrPending?.id }

            // Krece-inspired Hero Credit Card
            item {
                KreceHeroCreditCard(
                    loan = activeLoan,
                    nextInstallment = installments.firstOrNull {
                        it.status == InstallmentStatus.PENDING.name || it.status == InstallmentStatus.OVERDUE.name
                    },
                    onPayNext = { inst -> onPayInstallment(activeLoan, inst) },
                    onViewContract = { onOpenContract(activeLoan) }
                )
            }

            if (activeLoan.status == LoanStatus.PAID.name && blockingLoan == null) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = ApexEmeraldContainer,
                            contentColor = Color.Black
                        ),
                        border = BorderStroke(1.dp, ApexEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("loan_paid_next_eligible_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ApexEmerald)
                                Text(
                                    text = "¡Cumpliste todos tus pagos!",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                            }
                            Text(
                                text = "Ya no tienes deudas pendientes y puedes optar por un nuevo financiamiento en CREDIGOLD.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Black
                            )
                            Button(
                                onClick = onRequestTab,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ApexEmerald,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("request_another_loan_button")
                            ) {
                                Text("Solicitar nuevo crédito", fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }

            if (recentOrPending != null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (recentOrPending.status == InstallmentStatus.PAID.name) {
                                "Última cuota registrada"
                            } else {
                                "Cuota pendiente más reciente"
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${activeLoan.paidInstallments} de ${activeLoan.installmentCount} pagadas",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                item(key = "featured_${recentOrPending.id}") {
                    InstallmentTimelineCard(
                        installment = recentOrPending,
                        totalInstallments = activeLoan.installmentCount.toInt(),
                        onPayClick = { onPayInstallment(activeLoan, recentOrPending) }
                    )
                }
            }

            if (otherInstallments.isNotEmpty()) {
                item {
                    CollapsibleScheduleSection(
                        otherInstallments = otherInstallments,
                        totalInstallments = activeLoan.installmentCount.toInt(),
                        onPayClick = { inst -> onPayInstallment(activeLoan, inst) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PendingDisbursementCard(
    loan: Loan,
    onViewContract: () -> Unit
) {
    val freq = LoanFrequency.fromRaw(loan.frequency)
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B345E)),
        border = BorderStroke(1.5.dp, ApexGoldBright.copy(alpha = 0.50f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_disbursement_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF213F73),
                            Color(0xFF162B4F)
                        )
                    )
                )
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = ApexGoldBright.copy(alpha = 0.16f),
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.HourglassTop,
                        contentDescription = null,
                        tint = ApexGoldBright,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Text(
                text = "Esperando para procesar su crédito",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "ApexGold está verificando el monto solicitado (${FormatUtils.formatBs(loan.principalBs)}) para transferir el dinero a tu cuenta. Apenas se realice el desembolso, verás la confirmación aquí y se habilitarán tus fechas de pago.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFCBD5E1)
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Monto solicitado", color = Color(0xFFCBD5E1), style = MaterialTheme.typography.bodyMedium)
                        Text(FormatUtils.formatBs(loan.principalBs), color = ApexGoldBright, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Plan elegido", color = Color(0xFFCBD5E1), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${loan.installmentCount} ${if (loan.installmentCount == 1L) "cuota" else "cuotas"} • ${freq.labelEs}",
                            color = Color.White
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Valor por cuota", color = Color(0xFFCBD5E1), style = MaterialTheme.typography.bodyMedium)
                        Text(FormatUtils.formatBs(loan.installmentAmountBs), color = Color.White)
                    }
                }
            }

            Button(
                onClick = onViewContract,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ApexCrimson,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("view_contract_button")
            ) {
                Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Ver contrato digital", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CollapsibleScheduleSection(
    otherInstallments: List<Installment>,
    totalInstallments: Int,
    onPayClick: (Installment) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .testTag("toggle_schedule_dropdown")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = if (expanded) "Ocultar calendario de pagos" else "Ver calendario de pagos completo",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${otherInstallments.size} ${if (otherInstallments.size == 1) "cuota restante" else "cuotas restantes"} en lista desplegable",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "Contraer calendario" else "Desplegar calendario"
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                otherInstallments.forEach { inst ->
                    InstallmentTimelineCard(
                        installment = inst,
                        totalInstallments = totalInstallments,
                        onPayClick = { onPayClick(inst) }
                    )
                }
            }
        }
    }
}

@Composable
private fun KreceHeroCreditCard(
    loan: Loan,
    nextInstallment: Installment?,
    onPayNext: (Installment) -> Unit,
    onViewContract: () -> Unit
) {
    val status = LoanStatus.fromRaw(loan.status)
    val progress = if (loan.installmentCount > 0L) {
        (loan.paidInstallments.toFloat() / loan.installmentCount.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B345E)),
        border = BorderStroke(1.5.dp, ApexGoldBright.copy(alpha = 0.52f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_apex_card_bg),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.24f,
                modifier = Modifier.matchParentSize()
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF224278).copy(alpha = 0.84f),
                                Color(0xFF172E56).copy(alpha = 0.94f)
                            )
                        )
                    )
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "SALDO PENDIENTE",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApexGoldBright
                        )
                        Text(
                            text = FormatUtils.formatBs(loan.remainingBalanceBs),
                            style = MaterialTheme.typography.headlineLarge,
                            fontSize = 34.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Surface(
                        color = when (status) {
                            LoanStatus.PAID -> ApexEmeraldContainer
                            LoanStatus.OVERDUE -> ApexCrimsonContainer
                            else -> ApexGoldBright.copy(alpha = 0.2f)
                        },
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = status.labelEs,
                            style = MaterialTheme.typography.labelMedium,
                            color = when (status) {
                                LoanStatus.PAID -> ApexEmerald
                                LoanStatus.OVERDUE -> ApexCrimson
                                else -> ApexGoldBright
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { progress },
                    color = ApexGoldBright,
                    trackColor = Color.White.copy(alpha = 0.18f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Capital: ${FormatUtils.formatBs(loan.principalBs)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1)
                    )
                    Text(
                        text = "Pagado: ${FormatUtils.formatBs(loan.paidAmountBs)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1)
                    )
                }

                if (nextInstallment != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.10f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = ApexGoldBright
                                )
                                Column {
                                    Text(
                                        text = "Próximo pago • Cuota #${nextInstallment.installmentNumber}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFFCBD5E1)
                                    )
                                    Text(
                                        text = "${FormatUtils.formatDateWithDay(nextInstallment.dueDateEpochMs)} • ${FormatUtils.formatBs(nextInstallment.amountBs + nextInstallment.lateFeeBs)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (nextInstallment != null) {
                        Button(
                            onClick = { onPayNext(nextInstallment) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ApexEmerald,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("hero_pay_next_button")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pagar cuota", fontWeight = FontWeight.Bold)
                        }
                    }
                    Button(
                        onClick = onViewContract,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ApexCrimson,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("view_contract_button")
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Contrato", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun InstallmentTimelineCard(
    installment: Installment,
    totalInstallments: Int,
    onPayClick: () -> Unit
) {
    val status = InstallmentStatus.fromRaw(installment.status)
    val totalDue = installment.amountBs + installment.lateFeeBs
    val (bgColor, fgColor, icon) = when (status) {
        InstallmentStatus.PAID -> Triple(ApexEmeraldContainer, ApexEmerald, Icons.Rounded.CheckCircle)
        InstallmentStatus.IN_REVIEW -> Triple(ApexAmberContainer, ApexAmber, Icons.Rounded.HourglassTop)
        InstallmentStatus.OVERDUE -> Triple(ApexCrimsonContainer, ApexCrimson, Icons.Rounded.WarningAmber)
        InstallmentStatus.PENDING -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.primary,
            Icons.Rounded.CalendarMonth
        )
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = bgColor,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(imageVector = icon, contentDescription = null, tint = fgColor)
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Cuota ${installment.installmentNumber} de $totalInstallments",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Vence: ${FormatUtils.formatDateShort(installment.dueDateEpochMs)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (installment.lateFeeBs > 0.0) {
                    Text(
                        text = "Incluye mora: ${FormatUtils.formatBs(installment.lateFeeBs)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ApexCrimson
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = FormatUtils.formatBs(totalDue),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                when (status) {
                    InstallmentStatus.PENDING, InstallmentStatus.OVERDUE -> {
                        Button(
                            onClick = onPayClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ApexEmerald,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("pay_installment_${installment.installmentNumber}")
                        ) {
                            Text("Subir capture", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }

                    else -> {
                        Surface(color = bgColor, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = status.labelEs,
                                style = MaterialTheme.typography.labelMedium,
                                color = fgColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PaymentCaptureBottomSheet(
    loan: Loan,
    installment: Installment,
    config: LendingConfig,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (Bitmap, String, String) -> Unit
) {
    val context = LocalContext.current
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selectedBase64 by remember { mutableStateOf<String?>(null) }
    var referenceInput by remember { mutableStateOf("") }
    var pickError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                val decoded = MediaUtils.decodeAndCompressReceipt(context, uri)
                if (decoded != null) {
                    selectedBitmap = decoded.first
                    selectedBase64 = decoded.second
                    pickError = null
                } else {
                    pickError = "No se pudo leer la imagen seleccionada."
                }
            }
        }
    )

    val expectedAmount = installment.amountBs + installment.lateFeeBs

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Reportar pago • Cuota #${installment.installmentNumber}",
                style = MaterialTheme.typography.titleLarge
            )

            var copiedBankData by remember { mutableStateOf(false) }

            LaunchedEffect(copiedBankData) {
                if (copiedBankData) {
                    delay(2500L)
                    copiedBankData = false
                }
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Datos Pago Móvil ${config.companyName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = {
                                val textToCopy = buildString {
                                    appendLine("Pago Móvil ${config.companyName}")
                                    appendLine("Banco: ${config.pagoMovilBank}")
                                    appendLine("Teléfono: ${config.pagoMovilPhone}")
                                    appendLine("RIF/Cédula: ${config.pagoMovilId}")
                                    append("Monto: ${FormatUtils.formatBs(expectedAmount)}")
                                }
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Datos Pago Móvil", textToCopy))
                                copiedBankData = true
                                Toast.makeText(context, "Datos bancarios copiados", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (copiedBankData) ApexEmeraldContainer else ApexGoldBright,
                            contentColor = Color.Black,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (copiedBankData) ApexEmerald else ApexGoldDark
                            ),
                            modifier = Modifier.testTag("copy_bank_data_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (copiedBankData) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                    contentDescription = "Copiar todos los datos del banco",
                                    tint = Color.Black,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (copiedBankData) "Copiado" else "Copiar datos",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.Black
                                )
                            }
                        }
                    }
                    Text("Banco: ${config.pagoMovilBank}", style = MaterialTheme.typography.bodyMedium)
                    Text("Teléfono: ${config.pagoMovilPhone}", style = MaterialTheme.typography.bodyMedium)
                    Text("RIF / Cédula: ${config.pagoMovilId}", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "Monto exacto: ${FormatUtils.formatBs(expectedAmount)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            OutlinedTextField(
                value = referenceInput,
                onValueChange = { if (it.length <= 30) referenceInput = it },
                label = { Text("N° de referencia (opcional)") },
                placeholder = { Text("Últimos dígitos o referencia completa") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("payment_reference_input")
            )

            OutlinedButton(
                onClick = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("pick_receipt_gallery_button")
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (selectedBitmap == null) "Cargar capture desde galería" else "Cambiar imagen de comprobante")
            }

            if (pickError != null) {
                Text(
                    text = pickError.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            selectedBitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Vista previa del comprobante",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }

            Button(
                onClick = {
                    val bmp = selectedBitmap
                    val b64 = selectedBase64
                    if (bmp != null && b64 != null) {
                        onSubmit(bmp, b64, referenceInput)
                    }
                },
                enabled = selectedBitmap != null && selectedBase64 != null && !isSubmitting,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("submit_payment_capture_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Validando comprobante automáticamente...")
                } else {
                    Text("Enviar y validar pago")
                }
            }
        }
    }
}

@Composable
private fun RequestNewLoanTab(
    config: LendingConfig,
    blockingLoan: Loan?,
    isSubmitting: Boolean,
    onGoToActiveLoan: (String) -> Unit,
    onSubmitLoan: (LoanQuote) -> Unit
) {
    if (blockingLoan != null) {
        val status = LoanStatus.fromRaw(blockingLoan.status)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Solicitar nuevo financiamiento",
                style = MaterialTheme.typography.headlineMedium
            )
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("active_loan_restriction_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ApexAmberContainer,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = ApexAmber,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Text(
                        text = if (status == LoanStatus.PENDING_DISBURSEMENT) {
                            "Tienes una solicitud en proceso"
                        } else {
                            "Ya tienes un crédito activo"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Solo se permite un crédito activo por persona. Al cumplir todos los pagos de tu crédito actual podrás optar por otro financiamiento.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ProfileInfoRow("Estado actual", status.labelEs)
                            ProfileInfoRow("Capital", FormatUtils.formatBs(blockingLoan.principalBs))
                            ProfileInfoRow(
                                "Cuotas pagadas",
                                "${blockingLoan.paidInstallments} de ${blockingLoan.installmentCount}"
                            )
                            ProfileInfoRow(
                                "Saldo pendiente",
                                FormatUtils.formatBs(blockingLoan.remainingBalanceBs)
                            )
                        }
                    }
                    Button(
                        onClick = { onGoToActiveLoan(blockingLoan.id) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("go_to_active_credit_button")
                    ) {
                        Text("Ir a Mi Crédito")
                    }
                }
            }
        }
        return
    }

    val initialAmount = ((config.minAmountBs + config.maxAmountBs) / 4.0)
        .coerceIn(config.minAmountBs, config.maxAmountBs)
    var amountBs by remember(config.minAmountBs, config.maxAmountBs) {
        mutableDoubleStateOf(LoanCalculator.round2(initialAmount))
    }
    var installmentCount by remember { mutableIntStateOf(2) }
    var frequency by remember { mutableStateOf(LoanFrequency.BIWEEKLY) }

    val quote = remember(amountBs, installmentCount, frequency, config) {
        LoanCalculator.computeQuote(
            principalBs = amountBs,
            installmentCount = installmentCount,
            frequency = frequency,
            config = config
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .widthIn(max = 600.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Solicitar nuevo financiamiento",
            style = MaterialTheme.typography.headlineMedium
        )
        LoanSimulatorStep(
            config = config,
            amountBs = amountBs,
            onAmountChange = { amountBs = it },
            installmentCount = installmentCount,
            onInstallmentCountChange = { installmentCount = it },
            frequency = frequency,
            onFrequencyChange = { frequency = it },
            quote = quote,
            isSubmitting = isSubmitting,
            submitLabel = "Solicitar préstamo y generar contrato",
            onSubmit = { onSubmitLoan(quote) }
        )
    }
}

@Composable
private fun ProfileTab(
    profile: BorrowerProfile,
    loans: List<Loan>,
    payments: List<PaymentProof>,
    onToggleBiometric: (Boolean) -> Unit,
    onOpenContract: (Loan) -> Unit,
    onSignOut: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Datos del titular", style = MaterialTheme.typography.titleLarge)
                    HorizontalDivider()
                    ProfileInfoRow("Nombre", profile.fullName)
                    ProfileInfoRow("Usuario", "@${profile.username}")
                    ProfileInfoRow("Cédula", profile.cedula)
                    ProfileInfoRow("Correo", profile.email)
                    ProfileInfoRow("Teléfono", profile.phone)
                    if (profile.address.isNotBlank()) {
                        ProfileInfoRow("Dirección", profile.address)
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Huella digital al entrar", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Desbloqueo biométrico CREDIGOLD",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = profile.biometricEnabled,
                        onCheckedChange = onToggleBiometric
                    )
                }
            }
        }

        if (loans.isNotEmpty()) {
            item {
                Text("Contratos digitales", style = MaterialTheme.typography.titleLarge)
            }
            items(loans, key = { "contract_${it.id}" }) { loan ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.clickable { onOpenContract(loan) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Column {
                                val isPending = loan.status == LoanStatus.PENDING_DISBURSEMENT.name
                                Text(loan.contractNumber, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (isPending) {
                                        "${FormatUtils.formatBs(loan.principalBs)} • Pendiente de aprobación"
                                    } else {
                                        "${FormatUtils.formatBs(loan.principalBs)} • ${FormatUtils.formatDateShort(loan.startDateEpochMs)}"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = if (loan.status == LoanStatus.PENDING_DISBURSEMENT.name) "En espera" else "Ver PDF",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        if (payments.isNotEmpty()) {
            item {
                Text("Comprobantes enviados", style = MaterialTheme.typography.titleLarge)
            }
            items(payments, key = { "pay_${it.id}" }) { pay ->
                val adminStatus = AdminPaymentStatus.fromRaw(pay.adminStatus)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null)
                            Column {
                                Text(
                                    text = "Cuota #${pay.installmentNumber} • ${FormatUtils.formatBs(pay.reportedAmountBs)}",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = pay.aiSummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = adminStatus.labelEs,
                            style = MaterialTheme.typography.labelMedium,
                            color = when (adminStatus) {
                                AdminPaymentStatus.APPROVED -> ApexEmerald
                                AdminPaymentStatus.REJECTED -> ApexCrimson
                                AdminPaymentStatus.PENDING -> ApexAmber
                            }
                        )
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Cerrar sesión")
            }
        }
    }
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}
