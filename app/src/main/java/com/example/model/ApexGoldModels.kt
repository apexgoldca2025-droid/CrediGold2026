package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

enum class LoanFrequency(val labelEs: String, val daysPerStep: Long) {
    BIWEEKLY("Cada 15 días", 15L),
    MONTHLY("Cada 30 días", 30L),
    WEEKLY("Semanal", 7L);

    companion object {
        val selectableFrequencies: List<LoanFrequency> = listOf(BIWEEKLY, MONTHLY)

        fun fromRaw(raw: String): LoanFrequency =
            entries.firstOrNull { it.name == raw } ?: BIWEEKLY
    }
}

enum class LoanStatus(val labelEs: String) {
    PENDING_DISBURSEMENT("Esperando desembolso"),
    ACTIVE("Activo"),
    IN_REVIEW("En revisión"),
    PAID("Pagado"),
    OVERDUE("En mora"),
    CANCELLED("Anulado");

    companion object {
        fun fromRaw(raw: String): LoanStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class InstallmentStatus(val labelEs: String) {
    PENDING("Pendiente"),
    IN_REVIEW("En revisión"),
    PAID("Pagada"),
    OVERDUE("Atrasada");

    companion object {
        fun fromRaw(raw: String): InstallmentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class AiValidationStatus(val labelEs: String) {
    AUTO_APPROVED("Validado automáticamente"),
    NEEDS_REVIEW("En revisión manual"),
    FAILED("Requiere verificación");

    companion object {
        fun fromRaw(raw: String): AiValidationStatus =
            entries.firstOrNull { it.name == raw } ?: NEEDS_REVIEW
    }
}

enum class AdminPaymentStatus(val labelEs: String) {
    APPROVED("Aprobado"),
    PENDING("En revisión"),
    REJECTED("Rechazado");

    companion object {
        fun fromRaw(raw: String): AdminPaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class LendingConfig(
    @DocumentId val id: String = "lending_settings",
    val companyName: String = "ApexGold",
    val brandDisplayName: String = "CREDIGOLD",
    val adminContactEmail: String = "belandrialfredo@gmail.com",
    val minAmountBs: Double = 500.0,
    val maxAmountBs: Double = 50000.0,
    val weeklyCommissionPercent: Double = 5.0,
    val moraDailyPercent: Double = 2.5,
    val lateFeePercent: Double = 5.0,
    val graceDays: Long = 2L,
    val tier1Percent: Double = 8.0,
    val tier2Percent: Double = 15.0,
    val tier3Percent: Double = 22.0,
    val tier4Percent: Double = 15.0,
    val tier6Percent: Double = 22.0,
    val tier8Percent: Double = 30.0,
    val tier12Percent: Double = 42.0,
    val pagoMovilBank: String = "Banco de Venezuela (0102)",
    val pagoMovilPhone: String = "0414-1234567",
    val pagoMovilId: String = "J-50123456-0",
    val contractFooterNote: String = "Este contrato digital tiene validez entre las partes conforme al acuerdo de financiamiento en bolívares con ApexGold / CREDIGOLD.",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun chargePercentForInstallments(count: Int, frequency: LoanFrequency): Double {
        val base = when (count) {
            1 -> tier1Percent
            2 -> tier2Percent
            3 -> tier3Percent
            4 -> tier4Percent
            6 -> tier6Percent
            8 -> tier8Percent
            12 -> tier12Percent
            else -> weeklyCommissionPercent * count
        }
        return when (frequency) {
            LoanFrequency.MONTHLY -> ((base * 1.50) * 100.0).roundToLong() / 100.0
            LoanFrequency.WEEKLY -> ((base * 0.80) * 100.0).roundToLong() / 100.0
            LoanFrequency.BIWEEKLY -> base
        }
    }
}

object VenezuelanBanks {
    val activeBanks: List<String> = listOf(
        "0102 - Banco de Venezuela",
        "0104 - Banco Venezolano de Crédito",
        "0105 - Banco Mercantil",
        "0108 - BBVA Provincial",
        "0114 - Bancaribe",
        "0115 - Banco Exterior",
        "0128 - Banco Caroní",
        "0134 - Banesco",
        "0137 - Banco Sofitasa",
        "0138 - Banco Plaza",
        "0146 - Bangente",
        "0151 - BFC Banco Fondo Común",
        "0156 - 100% Banco",
        "0157 - Delsur Banco Universal",
        "0163 - Banco del Tesoro",
        "0166 - Banco Agrícola de Venezuela",
        "0168 - Bancrecer",
        "0169 - R4 Banco Microfinanciero",
        "0171 - Banco Activo",
        "0172 - Bancamiga",
        "0173 - Banco Internacional de Desarrollo",
        "0174 - Banplus",
        "0175 - Banco Digital de los Trabajadores (BDT)",
        "0177 - BANFANB",
        "0178 - N58 Banco Digital",
        "0191 - Banco Nacional de Crédito (BNC)",
        "0601 - Instituto Municipal de Crédito Popular (IMCP)"
    )
}

@Keep
@IgnoreExtraProperties
data class BorrowerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val username: String = "",
    val cedula: String = "",
    val email: String = "",
    val phone: String = "",
    val bankName: String = "",
    val address: String = "",
    val pinHash: String = "",
    val pinSalt: String = "",
    val biometricEnabled: Boolean = false,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Loan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val borrowerName: String = "",
    val borrowerCedula: String = "",
    val borrowerEmail: String = "",
    val borrowerPhone: String = "",
    val borrowerBank: String = "",
    val principalBs: Double = 0.0,
    val installmentCount: Long = 2L,
    val frequency: String = LoanFrequency.BIWEEKLY.name,
    val weeklyCommissionPercent: Double = 5.0,
    val chargePercent: Double = 15.0,
    val profitBs: Double = 0.0,
    val totalPayableBs: Double = 0.0,
    val installmentAmountBs: Double = 0.0,
    val paidAmountBs: Double = 0.0,
    val remainingBalanceBs: Double = 0.0,
    val paidInstallments: Long = 0L,
    val moraDailyPercent: Double = 2.5,
    val lateFeePercent: Double = 5.0,
    val moraAccruedBs: Double = 0.0,
    val status: String = LoanStatus.PENDING_DISBURSEMENT.name,
    val startDateEpochMs: Long = 0L,
    val nextDueDateEpochMs: Long = 0L,
    val disbursedAtEpochMs: Long = 0L,
    val disbursementRef: String = "",
    val disbursementNotified: Boolean = false,
    val contractNumber: String = "",
    val contractText: String = "",
    val contractEmailSentAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isInProgress(): Boolean {
        return when (LoanStatus.fromRaw(status)) {
            LoanStatus.PAID, LoanStatus.CANCELLED -> false
            LoanStatus.PENDING_DISBURSEMENT -> true
            LoanStatus.ACTIVE, LoanStatus.IN_REVIEW, LoanStatus.OVERDUE ->
                remainingBalanceBs > 0.05 || paidInstallments < installmentCount
        }
    }
}

fun List<Loan>.activeBlockingLoan(): Loan? = firstOrNull { it.isInProgress() }

fun List<Loan>.canRequestNewLoan(): Boolean = activeBlockingLoan() == null

@Keep
@IgnoreExtraProperties
data class Installment(
    @DocumentId val id: String = "",
    val loanId: String = "",
    val userId: String = "",
    val installmentNumber: Long = 1L,
    val dueDateEpochMs: Long = 0L,
    val amountBs: Double = 0.0,
    val lateFeeBs: Double = 0.0,
    val paidAmountBs: Double = 0.0,
    val status: String = InstallmentStatus.PENDING.name,
    val paidAtEpochMs: Long = 0L,
    val lastPaymentId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentProof(
    @DocumentId val id: String = "",
    val loanId: String = "",
    val installmentId: String = "",
    val installmentNumber: Long = 1L,
    val userId: String = "",
    val borrowerName: String = "",
    val borrowerCedula: String = "",
    val expectedAmountBs: Double = 0.0,
    val reportedAmountBs: Double = 0.0,
    val referenceNumber: String = "",
    val bankName: String = "",
    val receiptImageBase64: String = "",
    val aiValidationStatus: String = AiValidationStatus.NEEDS_REVIEW.name,
    val aiSummary: String = "",
    val aiConfidence: Double = 0.0,
    val adminStatus: String = AdminPaymentStatus.PENDING.name,
    val adminNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class LoanQuote(
    val principalBs: Double,
    val installmentCount: Int,
    val frequency: LoanFrequency,
    val weeklyCommissionPercent: Double,
    val chargePercent: Double,
    val profitBs: Double,
    val totalPayableBs: Double,
    val installmentAmountBs: Double,
    val moraDailyPercent: Double,
    val lateFeePercent: Double,
    val graceDays: Long,
    val scheduleDatesMs: List<Long>
)

object LoanCalculator {
    private const val DAY_MS = 86_400_000L

    fun round2(value: Double): Double = (value * 100.0).roundToLong() / 100.0

    fun computeQuote(
        principalBs: Double,
        installmentCount: Int,
        frequency: LoanFrequency,
        config: LendingConfig,
        startEpochMs: Long = System.currentTimeMillis(),
        customChargePercent: Double? = null
    ): LoanQuote {
        val chargePct = customChargePercent ?: config.chargePercentForInstallments(installmentCount, frequency)
        val profitBs = round2(principalBs * (chargePct / 100.0))
        val totalPayableBs = round2(principalBs + profitBs)
        val installmentAmountBs = round2(totalPayableBs / installmentCount.coerceAtLeast(1))
        val dates = (1..installmentCount).map { idx ->
            startEpochMs + (idx * frequency.daysPerStep * DAY_MS)
        }
        return LoanQuote(
            principalBs = round2(principalBs),
            installmentCount = installmentCount,
            frequency = frequency,
            weeklyCommissionPercent = config.weeklyCommissionPercent,
            chargePercent = chargePct,
            profitBs = profitBs,
            totalPayableBs = totalPayableBs,
            installmentAmountBs = installmentAmountBs,
            moraDailyPercent = config.moraDailyPercent,
            lateFeePercent = config.lateFeePercent,
            graceDays = config.graceDays,
            scheduleDatesMs = dates
        )
    }

    fun generateContractNumber(nowMs: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyyMMdd", Locale.US)
        val suffix = (nowMs % 10000L).toString().padStart(4, '0')
        return "AG-${sdf.format(Date(nowMs))}-$suffix"
    }

    fun formatBsClean(amount: Double): String {
        val veLocale = Locale("es", "VE")
        val rounded = kotlin.math.round(amount * 100.0) / 100.0
        val whole = kotlin.math.round(rounded)
        val hasCents = kotlin.math.abs(rounded - whole) >= 0.005
        val fmt = NumberFormat.getNumberInstance(veLocale).apply {
            minimumFractionDigits = if (hasCents) 2 else 0
            maximumFractionDigits = if (hasCents) 2 else 0
        }
        return "Bs. ${if (hasCents) fmt.format(rounded) else fmt.format(whole.toLong())}"
    }

    fun buildPendingContractNotice(
        contractNumber: String,
        borrowerName: String,
        borrowerCedula: String,
        principalBs: Double,
        config: LendingConfig
    ): String {
        return buildString {
            appendLine("CONTRATO PENDIENTE DE VALIDACIÓN Y APROBACIÓN")
            appendLine("${config.companyName.uppercase()} • ${config.brandDisplayName.uppercase()}")
            appendLine("N° de Referencia: $contractNumber")
            appendLine("----------------------------------------")
            appendLine("Solicitante: $borrowerName ($borrowerCedula)")
            appendLine("Monto solicitado: ${formatBsClean(principalBs)}")
            appendLine()
            appendLine("Tu solicitud está en espera de validación y confirmación de desembolso por el administrador.")
            appendLine("Este contrato y las fechas de cobro se emitirán únicamente cuando el administrador apruebe y valide tu crédito.")
        }
    }

    fun buildDigitalContract(
        contractNumber: String,
        borrowerName: String,
        borrowerCedula: String,
        borrowerEmail: String,
        borrowerPhone: String,
        borrowerAddress: String,
        quote: LoanQuote,
        config: LendingConfig,
        startEpochMs: Long = System.currentTimeMillis(),
        borrowerBank: String = ""
    ): String {
        val dateFmt = SimpleDateFormat("dd/MM/yyyy", Locale("es", "VE"))
        val sb = StringBuilder()
        sb.appendLine("CONTRATO DIGITAL DE FINANCIAMIENTO")
        sb.appendLine("${config.companyName.uppercase()} • ${config.brandDisplayName.uppercase()}")
        sb.appendLine("N° de Contrato: $contractNumber")
        sb.appendLine("Fecha de emisión: ${dateFmt.format(Date(startEpochMs))}")
        sb.appendLine("----------------------------------------")
        sb.appendLine("1. PARTES CONTRATANTES")
        sb.appendLine("ACREEDOR: ${config.companyName} (${config.brandDisplayName}), correo ${config.adminContactEmail}.")
        sb.appendLine("DEUDOR: $borrowerName")
        sb.appendLine("Cédula de Identidad: $borrowerCedula")
        sb.appendLine("Correo electrónico: $borrowerEmail")
        sb.appendLine("Teléfono: $borrowerPhone")
        if (borrowerBank.isNotBlank()) {
            sb.appendLine("Banco receptor: $borrowerBank")
        }
        if (borrowerAddress.isNotBlank()) {
            sb.appendLine("Dirección: $borrowerAddress")
        }
        sb.appendLine()
        sb.appendLine("2. CONDICIONES DEL FINANCIAMIENTO EN BOLÍVARES")
        sb.appendLine("• Capital otorgado: ${formatBsClean(quote.principalBs)}")
        sb.appendLine("• Comisión semanal base: ${quote.weeklyCommissionPercent}%")
        sb.appendLine("• Plan seleccionado: ${quote.installmentCount} cuotas (${quote.frequency.labelEs})")
        sb.appendLine("• Porcentaje de servicio por plan (${quote.installmentCount} cuotas): ${quote.chargePercent}%")
        sb.appendLine("• Total a pagar: ${formatBsClean(quote.totalPayableBs)}")
        sb.appendLine("• Valor por cuota: ${formatBsClean(quote.installmentAmountBs)}")
        sb.appendLine()
        sb.appendLine("3. MORA Y RECARGO POR ATRASO")
        sb.appendLine("• Días de gracia: ${quote.graceDays} días continuos")
        sb.appendLine("• Mora diaria por atraso: ${quote.moraDailyPercent}% sobre cuota vencida")
        sb.appendLine("• Recargo administrativo por atraso: ${quote.lateFeePercent}%")
        sb.appendLine()
        sb.appendLine("4. CRONOGRAMA DE FECHAS DE PAGO")
        quote.scheduleDatesMs.forEachIndexed { idx, dueMs ->
            sb.appendLine("• Cuota ${idx + 1}/${quote.installmentCount}: ${dateFmt.format(Date(dueMs))} — ${formatBsClean(quote.installmentAmountBs)}")
        }
        sb.appendLine()
        sb.appendLine("5. MÉTODO DE PAGO AUTORIZADO")
        sb.appendLine("Pago Móvil ${config.pagoMovilBank} | Tel: ${config.pagoMovilPhone} | ID: ${config.pagoMovilId}")
        sb.appendLine("El deudor se compromete a reportar los últimos 4 dígitos de la referencia de pago en la aplicación tras cada pago.")
        sb.appendLine()
        sb.appendLine("6. ACEPTACIÓN DIGITAL")
        sb.appendLine(config.contractFooterNote)
        sb.appendLine("Aceptado digitalmente por $borrowerName ($borrowerCedula) el ${dateFmt.format(Date(startEpochMs))}.")
        return sb.toString()
    }
}
