package edu.assignment.expense

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.io.PrintWriter
import java.io.StringWriter
import java.math.BigDecimal
import java.nio.file.Path
import java.time.LocalDate
import java.time.YearMonth

class BudgetTest {
    @TempDir
    lateinit var directory: Path
    private lateinit var service: ExpenseService
    private val month = YearMonth.of(2026, 11)

    @BeforeEach
    fun setUp() {
        service = ExpenseService(JdbcExpenseRepository(directory))
    }

    @Test
    fun emptyMonthHasFullBudgetRemaining() {
        val result = service.budget(month, BigDecimal("5"))
        assertEquals(BigDecimal("5.00"), result.remaining)
        assertEquals(BigDecimal("0.00"), result.spent)
        assertEquals(ExpenseService.BudgetStatus.WITHIN, result.status)
    }

    @Test
    fun comparesExactDecimalTotalsAndExcludesOtherMonths() {
        service.add(LocalDate.of(2026, 11, 1), "food", BigDecimal("0.10"), "")
        service.add(LocalDate.of(2026, 11, 2), "food", BigDecimal("0.20"), "")
        service.add(LocalDate.of(2026, 12, 1), "food", BigDecimal("99.00"), "")
        assertEquals(ExpenseService.BudgetStatus.AT_LIMIT, service.budget(month, BigDecimal("0.30")).status)
        assertEquals(BigDecimal("0.70"), service.budget(month, BigDecimal("1")).remaining)
        val over = service.budget(month, BigDecimal("0.20"))
        assertEquals(ExpenseService.BudgetStatus.OVER, over.status)
        assertEquals(BigDecimal("-0.10"), over.remaining)
        assertEquals(3, service.list().size)
    }

    @Test
    fun rejectsInvalidLimitsAndMissingMonth() {
        for (value in listOf("0", "-1", "0.001", "10000000000")) {
            assertThrows<IllegalArgumentException> { service.budget(month, BigDecimal(value)) }
        }
        assertThrows<IllegalArgumentException> { service.budget(month, null) }
        assertThrows<IllegalArgumentException> { service.budget(null, BigDecimal.ONE) }
        assertTrue(service.list().isEmpty())
    }

    @Test
    fun commandShowsAmountsAndStatus() {
        val output = StringWriter()
        val line = ExpenseCommand.create(service)
        line.setOut(PrintWriter(output))
        assertEquals(0, line.execute("budget", "--month", "2026-11", "--limit", "5"))
        assertTrue(output.toString().contains("BUDGET 5.00 | SPENT 0.00 | REMAINING 5.00 CNY"))
        assertTrue(output.toString().contains("STATUS WITHIN"))
    }

    @Test
    fun commandRejectsMalformedOrMissingArguments() {
        val line = ExpenseCommand.create(service)
        line.setErr(PrintWriter(StringWriter()))
        assertEquals(2, line.execute("budget", "--month", "2026-13", "--limit", "5"))
        assertEquals(2, line.execute("budget", "--month", "2026-11", "--limit", "0"))
        assertEquals(2, line.execute("budget", "--month", "2026-11", "--limit", "oops"))
        assertEquals(2, line.execute("budget", "--month", "2026-11"))
        assertEquals(2, line.execute("budget", "--limit", "5"))
    }
}
