package com.example

import com.example.model.LendingConfig
import com.example.model.Loan
import com.example.model.LoanCalculator
import com.example.model.LoanFrequency
import com.example.model.LoanStatus
import com.example.model.canRequestNewLoan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun `loan quote varies percentage by installment count 1 to 3 and frequency 15 vs 30 days`() {
        val config = LendingConfig()
        val startMs = 1_700_000_000_000L
        val dayMs = 86_400_000L

        val q15_1 = LoanCalculator.computeQuote(1000.0, 1, LoanFrequency.BIWEEKLY, config, startMs)
        val q15_2 = LoanCalculator.computeQuote(1000.0, 2, LoanFrequency.BIWEEKLY, config, startMs)
        val q15_3 = LoanCalculator.computeQuote(1000.0, 3, LoanFrequency.BIWEEKLY, config, startMs)

        assertEquals(8.0, q15_1.chargePercent, 0.001)
        assertEquals(15.0, q15_2.chargePercent, 0.001)
        assertEquals(22.0, q15_3.chargePercent, 0.001)
        assertEquals(1, q15_1.scheduleDatesMs.size)
        assertEquals(startMs + 15L * dayMs, q15_1.scheduleDatesMs[0])
        assertEquals(startMs + 30L * dayMs, q15_2.scheduleDatesMs[1])

        val q30_1 = LoanCalculator.computeQuote(1000.0, 1, LoanFrequency.MONTHLY, config, startMs)
        val q30_2 = LoanCalculator.computeQuote(1000.0, 2, LoanFrequency.MONTHLY, config, startMs)
        val q30_3 = LoanCalculator.computeQuote(1000.0, 3, LoanFrequency.MONTHLY, config, startMs)

        assertEquals(12.0, q30_1.chargePercent, 0.001)
        assertEquals(22.5, q30_2.chargePercent, 0.001)
        assertEquals(33.0, q30_3.chargePercent, 0.001)
        assertTrue(q30_2.profitBs > q15_2.profitBs)
        assertEquals(startMs + 30L * dayMs, q30_3.scheduleDatesMs[0])
        assertEquals(startMs + 60L * dayMs, q30_3.scheduleDatesMs[1])
        assertEquals(startMs + 90L * dayMs, q30_3.scheduleDatesMs[2])
    }

    @Test
    fun `only one active or pending loan is allowed until all payments are completed`() {
        val pendingDisbursement = Loan(
            id = "l1",
            status = LoanStatus.PENDING_DISBURSEMENT.name,
            installmentCount = 2,
            paidInstallments = 0,
            remainingBalanceBs = 1150.0
        )
        assertTrue(pendingDisbursement.isInProgress())
        assertFalse(listOf(pendingDisbursement).canRequestNewLoan())

        val activeLoan = Loan(
            id = "l2",
            status = LoanStatus.ACTIVE.name,
            installmentCount = 2,
            paidInstallments = 1,
            remainingBalanceBs = 575.0
        )
        assertTrue(activeLoan.isInProgress())
        assertFalse(listOf(activeLoan).canRequestNewLoan())

        val overdueLoan = Loan(
            id = "l3",
            status = LoanStatus.OVERDUE.name,
            installmentCount = 2,
            paidInstallments = 1,
            remainingBalanceBs = 600.0
        )
        assertTrue(overdueLoan.isInProgress())
        assertFalse(listOf(overdueLoan).canRequestNewLoan())

        val paidLoan = Loan(
            id = "l4",
            status = LoanStatus.PAID.name,
            installmentCount = 2,
            paidInstallments = 2,
            remainingBalanceBs = 0.0
        )
        val cancelledLoan = Loan(
            id = "l5",
            status = LoanStatus.CANCELLED.name,
            installmentCount = 2,
            paidInstallments = 0,
            remainingBalanceBs = 0.0
        )
        assertFalse(paidLoan.isInProgress())
        assertFalse(cancelledLoan.isInProgress())
        assertTrue(listOf(paidLoan, cancelledLoan).canRequestNewLoan())
        assertFalse(listOf(paidLoan, activeLoan).canRequestNewLoan())
    }

    @Test
    fun `currency formatting omits trailing 00 decimals on whole amounts`() {
        val zeroFormatted = com.example.util.FormatUtils.formatBs(0.0)
        val wholeFormatted = com.example.util.FormatUtils.formatBs(5000.0)
        val contractWhole = LoanCalculator.formatBsClean(10000.0)
        val centsFormatted = com.example.util.FormatUtils.formatBs(1150.5)

        assertFalse(zeroFormatted.endsWith(",00"))
        assertFalse(zeroFormatted.endsWith(".00"))
        assertFalse(wholeFormatted.endsWith(",00"))
        assertFalse(wholeFormatted.endsWith(".00"))
        assertFalse(contractWhole.endsWith(",00"))
        assertFalse(contractWhole.endsWith(".00"))
        assertTrue(centsFormatted.contains("50"))
    }

    @Test
    fun `venezuelan active banks list includes major SUDEBAN banks and contract prints borrowerBank`() {
        val banks = com.example.model.VenezuelanBanks.activeBanks
        assertEquals(27, banks.size)
        assertTrue(banks.any { it.contains("Banco de Venezuela") && it.startsWith("0102") })
        assertTrue(banks.any { it.contains("Banesco") && it.startsWith("0134") })
        assertTrue(banks.any { it.contains("Bancamiga") && it.startsWith("0172") })
        assertTrue(banks.any { it.contains("Banco Nacional de Crédito") && it.startsWith("0191") })

        val config = LendingConfig()
        val quote = LoanCalculator.computeQuote(2000.0, 2, LoanFrequency.BIWEEKLY, config)
        val contract = LoanCalculator.buildDigitalContract(
            contractNumber = "AG-TEST-0001",
            borrowerName = "Ana Perez",
            borrowerCedula = "V-20111222",
            borrowerEmail = "ana@example.com",
            borrowerPhone = "04141112233",
            borrowerAddress = "",
            quote = quote,
            config = config,
            borrowerBank = "0134 - Banesco"
        )
        assertTrue(contract.contains("Banco receptor: 0134 - Banesco"))
    }
}
