package com.example.ui.registration

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BorrowerProfile
import com.example.model.LendingConfig
import com.example.model.LoanCalculator
import com.example.model.LoanFrequency
import com.example.model.LoanQuote
import com.example.model.VenezuelanBanks
import com.example.ui.auth.AdminLockIconButton
import com.example.ui.auth.ApexBlueBackground
import com.example.ui.auth.DeveloperFooter
import com.example.ui.theme.ApexGoldBright
import com.example.ui.theme.ApexObsidian
import com.example.util.FormatUtils
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingRegistrationScreen(
    defaultEmail: String,
    defaultName: String,
    config: LendingConfig,
    isSubmitting: Boolean,
    errorMessage: String?,
    pendingAdminCount: Int = 0,
    onOpenAdminLock: () -> Unit,
    onSignOut: () -> Unit,
    onSubmitRegistration: (
        fullName: String,
        username: String,
        cedula: String,
        email: String,
        phone: String,
        bankName: String,
        address: String,
        pin: String,
        biometricEnabled: Boolean,
        quote: LoanQuote
    ) -> Unit
) {
    // Step 0: Mandatory Terms & Conditions BEFORE registration
    // Step 1: Unique User, Email, Cedula, Bank, PIN & Biometric setup
    // Step 2: Bolívares Loan Calculator & Contract Confirmation
    var step by remember { mutableIntStateOf(0) }
    var acceptedTerms by remember { mutableStateOf(false) }

    var fullName by remember { mutableStateOf(defaultName) }
    var username by remember { mutableStateOf("") }
    var cedula by remember { mutableStateOf("") }
    var email by remember { mutableStateOf(defaultEmail) }
    var phone by remember { mutableStateOf("") }
    var bankName by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var biometricEnabled by remember { mutableStateOf(true) }
    var localError by remember { mutableStateOf<String?>(null) }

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

    ApexBlueBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ApexObsidian.copy(alpha = 0.85f),
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White,
                        actionIconContentColor = ApexGoldBright
                    ),
                    title = {
                        Column {
                            Text(
                                text = "${config.companyName} • ${config.brandDisplayName}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = when (step) {
                                    0 -> "Paso 1 de 3: Términos y Condiciones"
                                    1 -> "Paso 2 de 3: Registro único y clave"
                                    else -> "Paso 3 de 3: Monto en Bolívares"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                    },
                    navigationIcon = {
                        if (step > 0) {
                            IconButton(onClick = { step -= 1 }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Volver"
                                )
                            }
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
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            if (!errorMessage.isNullOrBlank() || !localError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = localError ?: errorMessage.orEmpty(),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            AnimatedContent(targetState = step, label = "registration_step") { currentStep ->
                when (currentStep) {
                    0 -> TermsAndConditionsGateStep(
                        config = config,
                        accepted = acceptedTerms,
                        onAcceptedChange = {
                            acceptedTerms = it
                            localError = null
                        },
                        onContinue = {
                            if (acceptedTerms) {
                                step = 1
                            } else {
                                localError = "Debes aceptar obligatoriamente los Términos y Condiciones para continuar."
                            }
                        },
                        onSignOut = onSignOut
                    )

                    1 -> AccountRegistrationStep(
                        fullName = fullName,
                        onFullNameChange = { fullName = it; localError = null },
                        username = username,
                        onUsernameChange = { username = it.filter { c -> c.isLetterOrDigit() || c == '_' }; localError = null },
                        cedula = cedula,
                        onCedulaChange = { cedula = it; localError = null },
                        email = email,
                        onEmailChange = { email = it; localError = null },
                        phone = phone,
                        onPhoneChange = { phone = it; localError = null },
                        bankName = bankName,
                        onBankNameChange = { bankName = it; localError = null },
                        address = address,
                        onAddressChange = { address = it },
                        pin = pin,
                        onPinChange = { if (it.length <= 6 && it.all(Char::isDigit)) { pin = it; localError = null } },
                        confirmPin = confirmPin,
                        onConfirmPinChange = { if (it.length <= 6 && it.all(Char::isDigit)) { confirmPin = it; localError = null } },
                        biometricEnabled = biometricEnabled,
                        onBiometricChange = { biometricEnabled = it },
                        onNext = {
                            val err = validateAccountFields(
                                fullName, username, cedula, email, phone, bankName, pin, confirmPin
                            )
                            if (err != null) {
                                localError = err
                            } else {
                                localError = null
                                step = 2
                            }
                        }
                    )

                    else -> LoanSimulatorStep(
                        config = config,
                        amountBs = amountBs,
                        onAmountChange = { amountBs = it },
                        installmentCount = installmentCount,
                        onInstallmentCountChange = { installmentCount = it },
                        frequency = frequency,
                        onFrequencyChange = { frequency = it },
                        quote = quote,
                        isSubmitting = isSubmitting,
                        submitLabel = "Completar registro y solicitar crédito",
                        onSubmit = {
                            onSubmitRegistration(
                                fullName,
                                username,
                                cedula,
                                email,
                                phone,
                                bankName,
                                address,
                                pin,
                                biometricEnabled,
                                quote
                            )
                        }
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun TermsAndConditionsGateStep(
    config: LendingConfig,
    accepted: Boolean,
    onAcceptedChange: (Boolean) -> Unit,
    onContinue: () -> Unit,
    onSignOut: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Gavel,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "Términos y Condiciones de Uso",
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                HorizontalDivider()

                val termsText = """
                    1. ACEPTACIÓN OBLIGATORIA: Antes de crear su usuario y clave en ${config.companyName} (${config.brandDisplayName}), el solicitante declara haber leído y aceptado íntegramente estas condiciones de financiamiento en bolívares.

                    2. REGISTRO ÚNICO E INTRANSFERIBLE: Cada persona natural puede mantener únicamente una cuenta asociada a su cédula de identidad, correo electrónico, usuario y número telefónico. El sistema bloquea registros duplicados con la misma información de contacto.

                    3. COMISIONES, CUOTAS Y MORA:
                    • Comisión semanal base vigente: ${config.weeklyCommissionPercent}%.
                    • Porcentaje variable según plan elegido (1 a 3 cuotas cada 15 o 30 días): desde ${config.tier1Percent}%.
                    • Días de gracia: ${config.graceDays} días continuos.
                    • Mora diaria por atraso: ${config.moraDailyPercent}% y recargo administrativo por atraso de ${config.lateFeePercent}%.

                    4. CONTRATO AUTOMÁTICO Y PAGOS: Al completar su registro se genera automáticamente un contrato digital enviado a su correo electrónico. Los pagos de cuotas requieren reportar los últimos 4 dígitos de la referencia bancaria para su validación.

                    5. PRIVACIDAD Y SEGURIDAD BIOMÉTRICA: Su clave de acceso y huella digital protegen el ingreso al programa. Sus datos se almacenan de forma cifrada en la nube para la gestión exclusiva de su crédito.
                """.trimIndent()

                Text(
                    text = termsText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (accepted) MaterialTheme.colorScheme.tertiaryContainer
                else MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onAcceptedChange(!accepted) }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Checkbox(
                    checked = accepted,
                    onCheckedChange = onAcceptedChange,
                    modifier = Modifier.testTag("accept_terms_checkbox")
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "He leído y acepto obligatoriamente los Términos y Condiciones de ApexGold / CREDIGOLD.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Button(
            onClick = onContinue,
            enabled = accepted,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("terms_continue_button")
        ) {
            Icon(imageVector = Icons.Rounded.CheckCircle, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Aceptar y continuar al registro")
        }

        OutlinedButton(
            onClick = onSignOut,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Cambiar cuenta Google")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountRegistrationStep(
    fullName: String,
    onFullNameChange: (String) -> Unit,
    username: String,
    onUsernameChange: (String) -> Unit,
    cedula: String,
    onCedulaChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    phone: String,
    onPhoneChange: (String) -> Unit,
    bankName: String,
    onBankNameChange: (String) -> Unit,
    address: String,
    onAddressChange: (String) -> Unit,
    pin: String,
    onPinChange: (String) -> Unit,
    confirmPin: String,
    onConfirmPinChange: (String) -> Unit,
    biometricEnabled: Boolean,
    onBiometricChange: (Boolean) -> Unit,
    onNext: () -> Unit
) {
    var bankMenuExpanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Datos personales (Registro único)",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = "No se permiten dos cuentas con la misma cédula, correo, usuario o teléfono.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = fullName,
            onValueChange = onFullNameChange,
            label = { Text("Nombre y apellido *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("reg_fullname_input")
        )
        OutlinedTextField(
            value = username,
            onValueChange = onUsernameChange,
            label = { Text("Usuario único *") },
            placeholder = { Text("ej. mariaperez24") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("reg_username_input")
        )
        OutlinedTextField(
            value = email,
            onValueChange = onEmailChange,
            label = { Text("Correo electrónico *") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("reg_email_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = cedula,
                onValueChange = onCedulaChange,
                label = { Text("Cédula *") },
                placeholder = { Text("V-24567890") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("reg_cedula_input")
            )
            OutlinedTextField(
                value = phone,
                onValueChange = onPhoneChange,
                label = { Text("Teléfono *") },
                placeholder = { Text("04141234567") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("reg_phone_input")
            )
        }

        ExposedDropdownMenuBox(
            expanded = bankMenuExpanded,
            onExpandedChange = { bankMenuExpanded = !bankMenuExpanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = bankName,
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                label = { Text("Banco receptor (Venezuela) *") },
                placeholder = { Text("Selecciona tu banco") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalance,
                        contentDescription = null,
                        tint = ApexGoldBright
                    )
                },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = bankMenuExpanded)
                },
                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .testTag("reg_bank_dropdown")
            )
            ExposedDropdownMenu(
                expanded = bankMenuExpanded,
                onDismissRequest = { bankMenuExpanded = false }
            ) {
                VenezuelanBanks.activeBanks.forEach { bankOption ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = bankOption,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        onClick = {
                            onBankNameChange(bankOption)
                            bankMenuExpanded = false
                        }
                    )
                }
            }
        }

        OutlinedTextField(
            value = address,
            onValueChange = onAddressChange,
            label = { Text("Dirección de habitación") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        Text(
            text = "Seguridad de acceso",
            style = MaterialTheme.typography.titleMedium
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = pin,
                onValueChange = onPinChange,
                label = { Text("Clave PIN (4-6 dígitos) *") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("reg_pin_input")
            )
            OutlinedTextField(
                value = confirmPin,
                onValueChange = onConfirmPinChange,
                label = { Text("Confirmar clave *") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("reg_confirm_pin_input")
            )
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Fingerprint,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Desbloqueo con huella digital",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Actívalo para ingresar rápido con tu huella en CREDIGOLD",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = biometricEnabled,
                    onCheckedChange = onBiometricChange,
                    modifier = Modifier.testTag("reg_biometric_switch")
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Button(
            onClick = onNext,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("reg_next_loan_button")
        ) {
            Text("Continuar al monto del préstamo")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoanSimulatorStep(
    config: LendingConfig,
    amountBs: Double,
    onAmountChange: (Double) -> Unit,
    installmentCount: Int,
    onInstallmentCountChange: (Int) -> Unit,
    frequency: LoanFrequency,
    onFrequencyChange: (LoanFrequency) -> Unit,
    quote: LoanQuote,
    isSubmitting: Boolean,
    submitLabel: String,
    onSubmit: () -> Unit
) {
    val installmentOptions = listOf(1, 2, 3)
    val quickAmounts = listOf(
        config.minAmountBs,
        (config.minAmountBs + (config.maxAmountBs - config.minAmountBs) * 0.15).roundToInt().toDouble(),
        (config.minAmountBs + (config.maxAmountBs - config.minAmountBs) * 0.35).roundToInt().toDouble(),
        (config.minAmountBs + (config.maxAmountBs - config.minAmountBs) * 0.65).roundToInt().toDouble()
    ).distinct()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "¿Cuánto necesitas en Bolívares?",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = FormatUtils.formatBs(amountBs),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                val minF = config.minAmountBs.toFloat()
                val maxF = config.maxAmountBs.toFloat().coerceAtLeast(minF + 100f)
                Slider(
                    value = amountBs.toFloat().coerceIn(minF, maxF),
                    onValueChange = { raw ->
                        val stepped = ((raw / 100f).roundToInt() * 100).toDouble()
                            .coerceIn(config.minAmountBs, config.maxAmountBs)
                        onAmountChange(stepped)
                    },
                    valueRange = minF..maxF,
                    modifier = Modifier.testTag("loan_amount_slider")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickAmounts.forEach { preset ->
                        FilterChip(
                            selected = kotlin.math.abs(amountBs - preset) < 1.0,
                            onClick = { onAmountChange(preset) },
                            label = { Text(FormatUtils.formatBs(preset)) }
                        )
                    }
                }

                HorizontalDivider()

                Text(
                    text = "Frecuencia de pago (15 o 30 días)",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LoanFrequency.selectableFrequencies.forEach { freq ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = { onFrequencyChange(freq) },
                            label = { Text(freq.labelEs) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text(
                    text = "Cantidad de cuotas (1 a máximo 3 • el % varía)",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    installmentOptions.forEach { count ->
                        val pct = config.chargePercentForInstallments(count, frequency)
                        val labelText = if (count == 1) "1 cuota ($pct%)" else "$count cuotas ($pct%)"
                        FilterChip(
                            selected = installmentCount == count,
                            onClick = { onInstallmentCountChange(count) },
                            label = { Text(labelText) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cuotas_chip_$count")
                        )
                    }
                }
            }
        }

        // Breakdown card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Resumen transparente del crédito",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                SummaryRow("Monto solicitado", FormatUtils.formatBs(quote.principalBs))
                SummaryRow("Comisión semanal base", "${quote.weeklyCommissionPercent}%")
                SummaryRow(
                    "Cargo del plan (${quote.installmentCount} ${if (quote.installmentCount == 1) "cuota" else "cuotas"} • ${quote.frequency.labelEs})",
                    "${quote.chargePercent}%"
                )
                SummaryRow("Mora diaria por atraso", "${quote.moraDailyPercent}% (${quote.graceDays}d gracia)")
                SummaryRow("Recargo por atraso", "${quote.lateFeePercent}%")
                HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))
                SummaryRow("Total a pagar", FormatUtils.formatBs(quote.totalPayableBs), bold = true)
                SummaryRow(
                    "Valor por cuota (${quote.frequency.labelEs})",
                    FormatUtils.formatBs(quote.installmentAmountBs),
                    bold = true
                )
                Text(
                    text = "Tus fechas exactas de pago aparecerán al confirmarse el desembolso a tu cuenta.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        Button(
            onClick = onSubmit,
            enabled = !isSubmitting,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("submit_loan_button")
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.5.dp
                )
            } else {
                Icon(imageVector = Icons.Rounded.Description, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(submitLabel)
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

private fun validateAccountFields(
    fullName: String,
    username: String,
    cedula: String,
    email: String,
    phone: String,
    bankName: String,
    pin: String,
    confirmPin: String
): String? {
    if (fullName.trim().length < 3) return "Ingresa tu nombre y apellido completo."
    if (username.trim().length < 3) return "El usuario debe tener al menos 3 caracteres."
    if (cedula.trim().length < 5) return "Ingresa un número de cédula válido."
    if (!email.contains("@") || email.trim().length < 5) return "Ingresa un correo electrónico válido."
    if (phone.trim().length < 7) return "Ingresa un número de teléfono válido."
    if (bankName.isBlank()) return "Selecciona tu banco de la lista."
    if (pin.length < 4) return "La clave PIN debe tener entre 4 y 6 dígitos."
    if (pin != confirmPin) return "Las claves PIN no coinciden."
    return null
}
