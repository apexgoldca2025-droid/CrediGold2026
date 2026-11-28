package com.example.ui.admin

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.model.AdminPaymentStatus
import com.example.model.BorrowerProfile
import com.example.model.Installment
import com.example.model.InstallmentStatus
import com.example.model.LendingConfig
import com.example.model.Loan
import com.example.model.LoanStatus
import com.example.model.PaymentProof
import com.example.ui.auth.ApexBlueBackground
import com.example.ui.auth.DeveloperFooter
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.theme.ApexAmber
import com.example.ui.theme.ApexAmberContainer
import com.example.ui.theme.ApexCrimson
import com.example.ui.theme.ApexCrimsonContainer
import com.example.ui.theme.ApexEmerald
import com.example.ui.theme.ApexEmeraldContainer
import com.example.ui.theme.ApexGoldBright
import com.example.ui.theme.ApexObsidian
import com.example.util.ContractPdfHelper
import com.example.util.FormatUtils
import com.example.util.MediaUtils
import com.example.viewmodel.ApexGoldViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    isAdminVerified: Boolean,
    currentUserEmail: String,
    config: LendingConfig,
    borrowers: List<BorrowerProfile>,
    loans: List<Loan>,
    payments: List<PaymentProof>,
    selectedLoanInstallments: List<Installment>,
    isSubmitting: Boolean,
    actionMessage: String?,
    onSelectLoan: (String?) -> Unit,
    onSaveConfig: (LendingConfig) -> Unit,
    onToggleBorrowerStatus: (BorrowerProfile) -> Unit,
    onUpdateLoanTerms: (Loan, Double, Double, Double, Double, Double, Long, LoanStatus) -> Unit,
    onSetInstallmentState: (Loan, Installment, List<Installment>, InstallmentStatus, Long, Double) -> Unit,
    onReviewPayment: (PaymentProof, Boolean, String) -> Unit,
    onConfirmDisbursement: (Loan, String) -> Unit,
    onDismissActionMessage: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    if (!isAdminVerified) {
        AdminAccessGateScreen(
            currentUserEmail = currentUserEmail,
            onClose = onClose
        )
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedLoan by remember { mutableStateOf<Loan?>(null) }
    var selectedPaymentForImage by remember { mutableStateOf<PaymentProof?>(null) }
    var disbursementTarget by remember { mutableStateOf<Loan?>(null) }

    // Keep selectedLoan refreshed when loans list updates
    val liveSelectedLoan = remember(loans, selectedLoan?.id) {
        selectedLoan?.let { sel -> loans.firstOrNull { it.id == sel.id } ?: sel }
    }

    ApexBlueBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ApexObsidian.copy(alpha = 0.85f),
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White
                    ),
                    title = {
                        Column {
                            Text(
                                text = if (liveSelectedLoan != null) "Detalle de Préstamo" else "Panel Admin • ${config.companyName}",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = currentUserEmail,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                if (liveSelectedLoan != null) {
                                    selectedLoan = null
                                    onSelectLoan(null)
                                } else {
                                    onClose()
                                }
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                        }
                    }
                )
            },
            bottomBar = {
                Surface(
                    color = ApexObsidian.copy(alpha = 0.92f),
                    modifier = Modifier.navigationBarsPadding()
                ) {
                    DeveloperFooter(lightOnDark = true)
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (!actionMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onDismissActionMessage() }
                    ) {
                        Text(
                            text = actionMessage,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (liveSelectedLoan != null) {
                    val borrower = borrowers.firstOrNull { it.userId == liveSelectedLoan.userId }
                    val loanPayments = payments.filter { it.loanId == liveSelectedLoan.id }
                    AdminLoanDetailView(
                        loan = liveSelectedLoan,
                        borrower = borrower,
                        installments = selectedLoanInstallments,
                        loanPayments = loanPayments,
                        isSubmitting = isSubmitting,
                        onToggleBorrowerStatus = onToggleBorrowerStatus,
                        onUpdateLoanTerms = onUpdateLoanTerms,
                        onSetInstallmentState = onSetInstallmentState,
                        onInspectPayment = { selectedPaymentForImage = it },
                        onRequestDisbursement = { disbursementTarget = it }
                    )
                } else {
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = Color(0xFF0E1D38),
                        contentColor = ApexGoldBright
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("Resumen") },
                            icon = { Icon(Icons.Rounded.TrendingUp, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("Clientes") },
                            icon = { Icon(Icons.Rounded.People, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            text = { Text("Pagos") },
                            icon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                        Tab(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            text = { Text("Config") },
                            icon = { Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }

                when (selectedTab) {
                    0 -> AdminSummaryTab(
                        borrowers = borrowers,
                        loans = loans,
                        payments = payments,
                        onInspectPayment = { selectedPaymentForImage = it },
                        onRequestDisbursement = { disbursementTarget = it },
                        onOpenLoan = { loan ->
                            selectedLoan = loan
                            onSelectLoan(loan.id)
                        }
                    )

                    1 -> AdminBorrowersAndLoansTab(
                        borrowers = borrowers,
                        loans = loans,
                        onOpenLoan = { loan ->
                            selectedLoan = loan
                            onSelectLoan(loan.id)
                        }
                    )

                    2 -> AdminPaymentsTab(
                        payments = payments,
                        onInspectPayment = { selectedPaymentForImage = it }
                    )

                    3 -> AdminConfigTab(
                        config = config,
                        isSubmitting = isSubmitting,
                        onSaveConfig = onSaveConfig
                    )
                }
            }
        }
    }
    }

    selectedPaymentForImage?.let { payment ->
        AdminPaymentInspectDialog(
            payment = payment,
            isSubmitting = isSubmitting,
            onApprove = { notes ->
                onReviewPayment(payment, true, notes)
                selectedPaymentForImage = null
            },
            onReject = { notes ->
                onReviewPayment(payment, false, notes)
                selectedPaymentForImage = null
            },
            onDismiss = { selectedPaymentForImage = null }
        )
    }

    disbursementTarget?.let { loanToDisburse ->
        var refInput by remember(loanToDisburse.id) { mutableStateOf("") }
        val targetBank = loanToDisburse.borrowerBank.ifBlank {
            borrowers.firstOrNull { it.userId == loanToDisburse.userId }?.bankName.orEmpty()
        }
        AlertDialog(
            onDismissRequest = { disbursementTarget = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = ApexEmerald,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = { Text("Confirmar desembolso") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Confirma solo cuando ya hayas transferido el dinero al solicitante:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text("Solicitante: ${loanToDisburse.borrowerName}", fontWeight = FontWeight.Bold)
                    Text("Cédula: ${loanToDisburse.borrowerCedula} • Tel: ${loanToDisburse.borrowerPhone}")
                    if (targetBank.isNotBlank()) {
                        Text("Banco: $targetBank", fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = "Monto a transferir: ${FormatUtils.formatBs(loanToDisburse.principalBs)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = ApexEmerald,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = refInput,
                        onValueChange = { if (it.length <= 40) refInput = it },
                        label = { Text("Referencia de envío (opcional)") },
                        placeholder = { Text("Ej: Pago Móvil #123456") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onConfirmDisbursement(loanToDisburse, refInput)
                        disbursementTarget = null
                    },
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = ApexEmerald),
                    modifier = Modifier.testTag("dialog_confirm_disbursement_button")
                ) {
                    Text("Confirmar dinero desembolsado")
                }
            },
            dismissButton = {
                TextButton(onClick = { disbursementTarget = null }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminAccessGateScreen(
    currentUserEmail: String,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ApexBlueBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ApexObsidian.copy(alpha = 0.85f),
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White
                    ),
                    title = { Text("Candado de Administrador", color = Color.White) },
                    navigationIcon = {
                        IconButton(onClick = onClose) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.AdminPanelSettings,
                    contentDescription = null,
                    tint = ApexGoldBright,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Acceso exclusivo del propietario",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "La sesión actual ($currentUserEmail) no tiene permisos de administrador. Inicia sesión con la cuenta Google autorizada del propietario para entrar al panel.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFCBD5E1),
                    textAlign = TextAlign.Center
                )
                if (errorMsg != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error)
                }
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = {
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = { errorMsg = null },
                            onAuthError = { errorMsg = it },
                            scope = scope
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text("Verificar cuenta Google de Administrador")
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onClose,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Volver")
                }
            }
        }
    }
}

@Composable
private fun AdminSummaryTab(
    borrowers: List<BorrowerProfile>,
    loans: List<Loan>,
    payments: List<PaymentProof>,
    onInspectPayment: (PaymentProof) -> Unit,
    onRequestDisbursement: (Loan) -> Unit,
    onOpenLoan: (Loan) -> Unit
) {
    val totalLent = loans.sumOf { it.principalBs }
    val totalReceivable = loans.sumOf { it.remainingBalanceBs }
    val totalProfit = loans.sumOf { it.profitBs }
    val pendingDisbursements = loans.filter { it.status == LoanStatus.PENDING_DISBURSEMENT.name }
    val pendingPayments = payments.filter { it.adminStatus == AdminPaymentStatus.PENDING.name }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (pendingDisbursements.isNotEmpty()) {
            item {
                Text(
                    text = "Solicitudes por desembolsar (${pendingDisbursements.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = ApexAmber
                )
            }
            items(pendingDisbursements, key = { "disb_${it.id}" }) { loan ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = ApexAmberContainer,
                        contentColor = Color.Black
                    ),
                    border = BorderStroke(1.dp, ApexAmber),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenLoan(loan) }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val resolvedBank = loan.borrowerBank.ifBlank {
                                    borrowers.firstOrNull { it.userId == loan.userId }?.bankName.orEmpty()
                                }
                                Text(
                                    text = loan.borrowerName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                                Text(
                                    text = "${loan.borrowerCedula} • Tel: ${loan.borrowerPhone}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.Black
                                )
                                if (resolvedBank.isNotBlank()) {
                                    Text(
                                        text = "Banco: $resolvedBank",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.Black
                                    )
                                }
                            }
                            Text(
                                text = FormatUtils.formatBs(loan.principalBs),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }
                        Text(
                            text = "${loan.installmentCount} ${if (loan.installmentCount == 1L) "cuota" else "cuotas"} • Total a cobrar: ${FormatUtils.formatBs(loan.totalPayableBs)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.Black
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onRequestDisbursement(loan) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ApexEmerald,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("confirm_disbursement_button_${loan.id}")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Confirmar dinero desembolsado", color = Color.White)
                            }
                            OutlinedButton(
                                onClick = { onOpenLoan(loan) },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Black),
                                border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Ver", color = Color.Black)
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricBox("Capital prestado", FormatUtils.formatBs(totalLent), Modifier.weight(1f))
                MetricBox("Ganancia ApexGold", FormatUtils.formatBs(totalProfit), Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricBox("Por cobrar", FormatUtils.formatBs(totalReceivable), Modifier.weight(1f))
                MetricBox("Clientes / Créditos", "${borrowers.size} / ${loans.size}", Modifier.weight(1f))
            }
        }

        item {
            Text(
                text = "Pagos en revisión (${pendingPayments.size})",
                style = MaterialTheme.typography.titleLarge
            )
        }
        if (pendingPayments.isEmpty()) {
            item {
                Text(
                    text = "No hay pagos en revisión por validar en este momento.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(pendingPayments, key = { "sum_pay_${it.id}" }) { pay ->
                PaymentAdminCard(pay = pay, onClick = { onInspectPayment(pay) })
            }
        }

        item {
            Text("Préstamos recientes", style = MaterialTheme.typography.titleLarge)
        }
        items(loans.take(10), key = { "sum_loan_${it.id}" }) { loan ->
            LoanAdminCard(loan = loan, onClick = { onOpenLoan(loan) })
        }
    }
}

@Composable
private fun MetricBox(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun AdminBorrowersAndLoansTab(
    borrowers: List<BorrowerProfile>,
    loans: List<Loan>,
    onOpenLoan: (Loan) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filteredLoans = remember(loans, query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) loans
        else loans.filter {
            it.borrowerName.lowercase().contains(q) ||
                it.borrowerCedula.lowercase().contains(q) ||
                it.borrowerEmail.lowercase().contains(q) ||
                it.borrowerBank.lowercase().contains(q) ||
                it.contractNumber.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                label = { Text("Buscar por nombre, cédula, correo o contrato") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        items(filteredLoans, key = { it.id }) { loan ->
            LoanAdminCard(loan = loan, onClick = { onOpenLoan(loan) })
        }
        if (filteredLoans.isEmpty()) {
            item {
                Text(
                    text = "Sin préstamos registrados (${borrowers.size} clientes).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LoanAdminCard(loan: Loan, onClick: () -> Unit) {
    val status = LoanStatus.fromRaw(loan.status)
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(loan.borrowerName, style = MaterialTheme.typography.titleMedium)
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = status.labelEs,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = "${loan.borrowerCedula} • ${loan.borrowerPhone}${if (loan.borrowerBank.isNotBlank()) " • ${loan.borrowerBank}" else ""}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Prestado: ${FormatUtils.formatBs(loan.principalBs)}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "Ganancia: ${FormatUtils.formatBs(loan.profitBs)} (${loan.chargePercent}%)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ApexEmerald,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Inicio: ${FormatUtils.formatDateShort(loan.startDateEpochMs)}", style = MaterialTheme.typography.labelMedium)
                Text("Saldo: ${FormatUtils.formatBs(loan.remainingBalanceBs)}", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun AdminPaymentsTab(
    payments: List<PaymentProof>,
    onInspectPayment: (PaymentProof) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (payments.isEmpty()) {
            item {
                Text(
                    text = "Aún no se han reportado pagos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(payments, key = { it.id }) { pay ->
                PaymentAdminCard(pay = pay, onClick = { onInspectPayment(pay) })
            }
        }
    }
}

@Composable
private fun PaymentAdminCard(pay: PaymentProof, onClick: () -> Unit) {
    val adminStatus = AdminPaymentStatus.fromRaw(pay.adminStatus)
    val (bg, fg) = when (adminStatus) {
        AdminPaymentStatus.APPROVED -> ApexEmeraldContainer to ApexEmerald
        AdminPaymentStatus.REJECTED -> ApexCrimsonContainer to ApexCrimson
        AdminPaymentStatus.PENDING -> ApexAmberContainer to ApexAmber
    }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${pay.borrowerName} (${pay.borrowerCedula})", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Cuota #${pay.installmentNumber} • Monto: ${FormatUtils.formatBs(pay.reportedAmountBs)} • Ref (4 dígitos): ${pay.referenceNumber.ifBlank { "N/A" }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = pay.aiSummary,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
                Text(
                    text = adminStatus.labelEs,
                    color = fg,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun AdminLoanDetailView(
    loan: Loan,
    borrower: BorrowerProfile?,
    installments: List<Installment>,
    loanPayments: List<PaymentProof>,
    isSubmitting: Boolean,
    onToggleBorrowerStatus: (BorrowerProfile) -> Unit,
    onUpdateLoanTerms: (Loan, Double, Double, Double, Double, Double, Long, LoanStatus) -> Unit,
    onSetInstallmentState: (Loan, Installment, List<Installment>, InstallmentStatus, Long, Double) -> Unit,
    onInspectPayment: (PaymentProof) -> Unit,
    onRequestDisbursement: (Loan) -> Unit
) {
    val context = LocalContext.current
    var showEditTermsDialog by remember { mutableStateOf(false) }
    var showContractDialog by remember { mutableStateOf(false) }
    var editingInstallment by remember { mutableStateOf<Installment?>(null) }
    val saveAdminPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val ok = ContractPdfHelper.writeContractPdfToUri(
                context = context,
                uri = uri,
                contractNumber = loan.contractNumber,
                contractText = loan.contractText
            )
            Toast.makeText(
                context,
                if (ok) "Contrato PDF completo guardado." else "No se pudo guardar el PDF.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (loan.status == LoanStatus.PENDING_DISBURSEMENT.name) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = ApexAmberContainer,
                        contentColor = Color.Black
                    ),
                    border = BorderStroke(1.dp, ApexAmber)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.HourglassTop, contentDescription = null, tint = Color.Black)
                            Text(
                                text = "Esperando tu confirmación de desembolso",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }
                        Text(
                            text = "Verifica el monto (${FormatUtils.formatBs(loan.principalBs)}) y realiza la transferencia a ${loan.borrowerName}. Cuando envíes el dinero, presiona el botón para activarle sus fechas de pago.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.Black
                        )
                        Button(
                            onClick = { onRequestDisbursement(loan) },
                            enabled = !isSubmitting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ApexEmerald,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("confirm_disbursement_button")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Confirmar dinero desembolsado", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Datos del solicitante", style = MaterialTheme.typography.titleLarge)
                        if (borrower != null) {
                            FilterChip(
                                selected = borrower.status == "ACTIVE",
                                onClick = { onToggleBorrowerStatus(borrower) },
                                label = { Text(if (borrower.status == "ACTIVE") "Activo" else "Suspendido") }
                            )
                        }
                    }
                    val resolvedBank = loan.borrowerBank.ifBlank { borrower?.bankName.orEmpty() }
                    Text("Nombre: ${loan.borrowerName}")
                    Text("Cédula: ${loan.borrowerCedula}")
                    Text("Teléfono: ${loan.borrowerPhone}")
                    if (resolvedBank.isNotBlank()) {
                        Text("Banco receptor: $resolvedBank", fontWeight = FontWeight.SemiBold)
                    }
                    Text("Correo: ${loan.borrowerEmail}")
                    if (borrower != null) {
                        Text("Usuario: @${borrower.username}")
                        if (borrower.address.isNotBlank()) Text("Dirección: ${borrower.address}")
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Condiciones & Ganancia", style = MaterialTheme.typography.titleLarge)
                        IconButton(onClick = { showEditTermsDialog = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Editar préstamo")
                        }
                    }
                    Text("Fecha inicio: ${FormatUtils.formatDateTime(loan.startDateEpochMs)}")
                    Text("Próximo cobro: ${FormatUtils.formatDateShort(loan.nextDueDateEpochMs)}")
                    Text("Capital prestado: ${FormatUtils.formatBs(loan.principalBs)}")
                    Text("Comisión semanal: ${loan.weeklyCommissionPercent}% | Plan: ${loan.chargePercent}%")
                    Text("Mora diaria: ${loan.moraDailyPercent}% | Atraso: ${loan.lateFeePercent}%")
                    Text(
                        text = "Ganancia ApexGold: ${FormatUtils.formatBs(loan.profitBs)}",
                        fontWeight = FontWeight.Bold
                    )
                    Text("Total a pagar: ${FormatUtils.formatBs(loan.totalPayableBs)}")
                    Text("Saldo pendiente: ${FormatUtils.formatBs(loan.remainingBalanceBs)}", fontWeight = FontWeight.Bold)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { showContractDialog = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ver contrato")
                        }
                        OutlinedButton(onClick = { showEditTermsDialog = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Modificar")
                        }
                    }
                }
            }
        }

        item {
            Text("Aplicar o modificar cuotas (${installments.size})", style = MaterialTheme.typography.titleLarge)
        }
        items(installments, key = { "adm_inst_${it.id}" }) { inst ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cuota #${inst.installmentNumber} • ${FormatUtils.formatBs(inst.amountBs + inst.lateFeeBs)}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Cobro: ${FormatUtils.formatDateShort(inst.dueDateEpochMs)} • ${InstallmentStatus.fromRaw(inst.status).labelEs}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = {
                                val next = if (inst.status == InstallmentStatus.PAID.name) {
                                    InstallmentStatus.PENDING
                                } else {
                                    InstallmentStatus.PAID
                                }
                                onSetInstallmentState(loan, inst, installments, next, inst.dueDateEpochMs, inst.lateFeeBs)
                            },
                            enabled = !isSubmitting
                        ) {
                            Text(if (inst.status == InstallmentStatus.PAID.name) "Revertir" else "Aplicar")
                        }
                        IconButton(onClick = { editingInstallment = inst }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Editar cuota")
                        }
                    }
                }
            }
        }

        item {
            Text("Pagos reportados (${loanPayments.size})", style = MaterialTheme.typography.titleLarge)
        }
        items(loanPayments, key = { "adm_pay_${it.id}" }) { pay ->
            PaymentAdminCard(pay = pay, onClick = { onInspectPayment(pay) })
        }
    }

    if (showContractDialog) {
        val isPendingValidation = loan.status == LoanStatus.PENDING_DISBURSEMENT.name
        AlertDialog(
            onDismissRequest = { showContractDialog = false },
            title = { Text(if (isPendingValidation) "Contrato pendiente" else "Contrato ${loan.contractNumber}") },
            text = {
                Column(
                    modifier = Modifier.height(340.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(loan.contractText, style = MaterialTheme.typography.bodyMedium)
                    if (!isPendingValidation) {
                        OutlinedButton(
                            onClick = { saveAdminPdfLauncher.launch("Contrato_${loan.contractNumber}.pdf") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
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
                    Button(onClick = {
                        ContractPdfHelper.generatePdfAndOpenEmail(
                            context = context,
                            contractNumber = loan.contractNumber,
                            borrowerEmail = loan.borrowerEmail,
                            borrowerName = loan.borrowerName,
                            contractText = loan.contractText
                        )
                    }) {
                        Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Enviar PDF")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showContractDialog = false }) { Text("Cerrar") }
            }
        )
    }

    if (showEditTermsDialog) {
        var principalStr by remember(loan.id) { mutableStateOf(loan.principalBs.toString()) }
        var chargeStr by remember(loan.id) { mutableStateOf(loan.chargePercent.toString()) }
        var weeklyStr by remember(loan.id) { mutableStateOf(loan.weeklyCommissionPercent.toString()) }
        var moraStr by remember(loan.id) { mutableStateOf(loan.moraDailyPercent.toString()) }
        var lateStr by remember(loan.id) { mutableStateOf(loan.lateFeePercent.toString()) }
        var status by remember(loan.id) { mutableStateOf(LoanStatus.fromRaw(loan.status)) }

        AlertDialog(
            onDismissRequest = { showEditTermsDialog = false },
            title = { Text("Modificar préstamo") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = principalStr,
                        onValueChange = { principalStr = it },
                        label = { Text("Capital (Bs.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    OutlinedTextField(
                        value = chargeStr,
                        onValueChange = { chargeStr = it },
                        label = { Text("% Cobro / Ganancia total") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    OutlinedTextField(
                        value = weeklyStr,
                        onValueChange = { weeklyStr = it },
                        label = { Text("% Comisión semanal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    OutlinedTextField(
                        value = moraStr,
                        onValueChange = { moraStr = it },
                        label = { Text("% Mora diaria") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    OutlinedTextField(
                        value = lateStr,
                        onValueChange = { lateStr = it },
                        label = { Text("% Recargo por atraso") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Text("Estado del préstamo", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(LoanStatus.ACTIVE, LoanStatus.OVERDUE, LoanStatus.PAID).forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st.labelEs) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = principalStr.trim().replace(',', '.').toDoubleOrNull() ?: loan.principalBs
                    val c = chargeStr.trim().replace(',', '.').toDoubleOrNull() ?: loan.chargePercent
                    val w = weeklyStr.trim().replace(',', '.').toDoubleOrNull() ?: loan.weeklyCommissionPercent
                    val m = moraStr.trim().replace(',', '.').toDoubleOrNull() ?: loan.moraDailyPercent
                    val l = lateStr.trim().replace(',', '.').toDoubleOrNull() ?: loan.lateFeePercent
                    onUpdateLoanTerms(loan, p, c, w, m, l, loan.startDateEpochMs, status)
                    showEditTermsDialog = false
                }) {
                    Text("Guardar cambios")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditTermsDialog = false }) { Text("Cancelar") }
            }
        )
    }

    editingInstallment?.let { inst ->
        var lateFeeStr by remember(inst.id) { mutableStateOf(inst.lateFeeBs.toString()) }
        var daysShiftStr by remember(inst.id) { mutableStateOf("0") }
        var status by remember(inst.id) { mutableStateOf(InstallmentStatus.fromRaw(inst.status)) }

        AlertDialog(
            onDismissRequest = { editingInstallment = null },
            title = { Text("Editar Cuota #${inst.installmentNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = lateFeeStr,
                        onValueChange = { lateFeeStr = it },
                        label = { Text("Mora / recargo aplicado (Bs.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    OutlinedTextField(
                        value = daysShiftStr,
                        onValueChange = { daysShiftStr = it },
                        label = { Text("Mover fecha de cobro (+/- días)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Text("Estado", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(InstallmentStatus.PENDING, InstallmentStatus.OVERDUE, InstallmentStatus.PAID).forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st.labelEs) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val fee = lateFeeStr.trim().replace(',', '.').toDoubleOrNull() ?: inst.lateFeeBs
                    val shift = daysShiftStr.trim().toLongOrNull() ?: 0L
                    val newDue = inst.dueDateEpochMs + shift * 86_400_000L
                    onSetInstallmentState(loan, inst, installments, status, newDue, fee)
                    editingInstallment = null
                }) {
                    Text("Aplicar")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingInstallment = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun AdminPaymentInspectDialog(
    payment: PaymentProof,
    isSubmitting: Boolean,
    onApprove: (String) -> Unit,
    onReject: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val bitmap = remember(payment.id, payment.receiptImageBase64) {
        if (payment.receiptImageBase64.isNotBlank()) MediaUtils.decodeBase64Bitmap(payment.receiptImageBase64) else null
    }
    var notes by remember(payment.id) { mutableStateOf(payment.adminNotes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Pago reportado • Cuota #${payment.installmentNumber}")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("${payment.borrowerName} (${payment.borrowerCedula})", fontWeight = FontWeight.Bold)
                Text("Monto de la cuota: ${FormatUtils.formatBs(payment.expectedAmountBs)}")
                Text("Últimos 4 dígitos ref.: ${payment.referenceNumber.ifBlank { "N/A" }}", fontWeight = FontWeight.Bold)
                if (payment.aiSummary.isNotBlank()) {
                    Text(payment.aiSummary, style = MaterialTheme.typography.bodyMedium)
                }

                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Imagen de comprobante",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Nota de validación") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onApprove(notes) },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = ApexEmerald)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Validar pago")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(
                    onClick = { onReject(notes) },
                    enabled = !isSubmitting
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = ApexCrimson, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Rechazar", color = ApexCrimson)
                }
                TextButton(onClick = onDismiss) { Text("Cerrar") }
            }
        }
    )
}

@Composable
private fun AdminConfigTab(
    config: LendingConfig,
    isSubmitting: Boolean,
    onSaveConfig: (LendingConfig) -> Unit
) {
    var minBs by remember(config) { mutableStateOf(config.minAmountBs.toString()) }
    var maxBs by remember(config) { mutableStateOf(config.maxAmountBs.toString()) }
    var weeklyPct by remember(config) { mutableStateOf(config.weeklyCommissionPercent.toString()) }
    var moraPct by remember(config) { mutableStateOf(config.moraDailyPercent.toString()) }
    var latePct by remember(config) { mutableStateOf(config.lateFeePercent.toString()) }
    var graceDays by remember(config) { mutableStateOf(config.graceDays.toString()) }
    var t1 by remember(config) { mutableStateOf(config.tier1Percent.toString()) }
    var t2 by remember(config) { mutableStateOf(config.tier2Percent.toString()) }
    var t3 by remember(config) { mutableStateOf(config.tier3Percent.toString()) }
    var bank by remember(config) { mutableStateOf(config.pagoMovilBank) }
    var phone by remember(config) { mutableStateOf(config.pagoMovilPhone) }
    var rif by remember(config) { mutableStateOf(config.pagoMovilId) }
    var footerNote by remember(config) { mutableStateOf(config.contractFooterNote) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .widthIn(max = 600.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Parámetros del programa ApexGold", style = MaterialTheme.typography.titleLarge)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = minBs,
                onValueChange = { minBs = it },
                label = { Text("Monto Mín (Bs.)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = maxBs,
                onValueChange = { maxBs = it },
                label = { Text("Monto Máx (Bs.)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = weeklyPct,
                onValueChange = { weeklyPct = it },
                label = { Text("Comisión semanal %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = moraPct,
                onValueChange = { moraPct = it },
                label = { Text("Mora diaria %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = latePct,
                onValueChange = { latePct = it },
                label = { Text("Atraso %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = graceDays,
                onValueChange = { graceDays = it },
                label = { Text("Días de gracia") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        Text("Porcentaje base (15 días) • 30 días ajusta x1.5", style = MaterialTheme.typography.titleMedium)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = t1,
                onValueChange = { t1 = it },
                label = { Text("1 cuota %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = t2,
                onValueChange = { t2 = it },
                label = { Text("2 cuotas %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = t3,
                onValueChange = { t3 = it },
                label = { Text("3 cuotas %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        Text("Cuenta receptora (Pago Móvil)", style = MaterialTheme.typography.titleMedium)

        OutlinedTextField(value = bank, onValueChange = { bank = it }, label = { Text("Banco") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Teléfono") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = rif, onValueChange = { rif = it }, label = { Text("RIF / Cédula") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = footerNote, onValueChange = { footerNote = it }, label = { Text("Cláusula final del contrato") }, modifier = Modifier.fillMaxWidth())

        Button(
            onClick = {
                onSaveConfig(
                    config.copy(
                        minAmountBs = minBs.trim().replace(',', '.').toDoubleOrNull() ?: config.minAmountBs,
                        maxAmountBs = maxBs.trim().replace(',', '.').toDoubleOrNull() ?: config.maxAmountBs,
                        weeklyCommissionPercent = weeklyPct.trim().replace(',', '.').toDoubleOrNull() ?: config.weeklyCommissionPercent,
                        moraDailyPercent = moraPct.trim().replace(',', '.').toDoubleOrNull() ?: config.moraDailyPercent,
                        lateFeePercent = latePct.trim().replace(',', '.').toDoubleOrNull() ?: config.lateFeePercent,
                        graceDays = graceDays.trim().toLongOrNull() ?: config.graceDays,
                        tier1Percent = t1.trim().replace(',', '.').toDoubleOrNull() ?: config.tier1Percent,
                        tier2Percent = t2.trim().replace(',', '.').toDoubleOrNull() ?: config.tier2Percent,
                        tier3Percent = t3.trim().replace(',', '.').toDoubleOrNull() ?: config.tier3Percent,
                        pagoMovilBank = bank,
                        pagoMovilPhone = phone,
                        pagoMovilId = rif,
                        contractFooterNote = footerNote
                    )
                )
            },
            enabled = !isSubmitting,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("admin_save_config_button")
        ) {
            Icon(Icons.Rounded.Save, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Guardar toda la configuración")
        }
    }
}
