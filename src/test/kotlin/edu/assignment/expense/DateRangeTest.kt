package edu.assignment.expense

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import picocli.CommandLine
import java.io.PrintWriter
import java.io.StringWriter
import java.math.BigDecimal
import java.nio.file.Path
import java.time.LocalDate
import java.time.YearMonth

class DateRangeTest {
    @TempDir
    lateinit var directory: Path
    private lateinit var service: ExpenseService

    @BeforeEach
    fun setUp() {
        service = ExpenseService(JdbcExpenseRepository(directory))
        service.add(LocalDate.of(2026, 10, 31), "food", BigDecimal.ONE, "october")
        service.add(LocalDate.of(2026, 11, 1), "food", BigDecimal.ONE, "november")
        service.add(LocalDate.of(2026, 12, 1), "travel", BigDecimal.ONE, "december")
    }

    @Test
    fun inclusiveBoundsSupportCrossMonthAndSingleDay() {
        assertEquals(2, service.list(null, null, LocalDate.of(2026, 10, 31), LocalDate.of(2026, 11, 1)).size)
        assertEquals(1, service.list(null, null, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 1)).size)
    }

    @Test
    fun openBoundsAndOtherFiltersIntersect() {
        assertEquals(2, service.list(null, null, LocalDate.of(2026, 11, 1), null).size)
        assertEquals(2, service.list(null, null, null, LocalDate.of(2026, 11, 1)).size)
        assertEquals(1, service.list(YearMonth.of(2026, 11), "FOOD", LocalDate.MIN, LocalDate.MAX).size)
        assertTrue(service.list(null, "food", LocalDate.of(2026, 12, 1), null).isEmpty())
    }

    @Test
    fun reversedRangeFailsBeforeReadingData() {
        assertThrows<IllegalArgumentException> { service.list(null, null, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 11, 1)) }
        assertEquals(3, service.list().size)
    }

    @Test
    fun listAndExportAcceptRangesAndRejectInvalidInput() {
        for (command in listOf("list", "export")) {
            val output = StringWriter()
            val line = ExpenseCommand.create(service)
            line.setOut(PrintWriter(output))
            line.setErr(PrintWriter(StringWriter()))
            assertEquals(0, line.execute(command, "--from", "2026-11-01", "--to", "2026-11-01"))
            assertTrue(output.toString().contains("november"))
            assertEquals(2, line.execute(command, "--from", "2026-02-30"))
            assertEquals(2, line.execute(command, "--from", "2026-12-01", "--to", "2026-11-01"))
        }
    }
}
