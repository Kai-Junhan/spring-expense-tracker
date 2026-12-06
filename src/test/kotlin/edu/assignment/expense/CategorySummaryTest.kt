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

class CategorySummaryTest {
    @TempDir
    lateinit var directory: Path
    private lateinit var service: ExpenseService

    @BeforeEach
    fun setUp() {
        service = ExpenseService(JdbcExpenseRepository(directory))
    }

    private fun seed() {
        service.add(LocalDate.of(2026, 11, 29), "Travel", BigDecimal("3.00"), "")
        service.add(LocalDate.of(2026, 11, 29), "Food", BigDecimal("0.10"), "")
        service.add(LocalDate.of(2026, 11, 1), " FOOD ", BigDecimal("0.20"), "")
        service.add(LocalDate.of(2026, 12, 1), "food", BigDecimal("1.00"), "")
    }

    @Test
    fun countsAndTotalsAcrossAllMonthsUseNormalizedCategories() {
        seed()
        val categories = service.categories(null)
        assertEquals(listOf("food", "travel"), categories.keys.toList())
        assertEquals(3, categories.getValue("food").count)
        assertEquals(BigDecimal("1.30"), categories.getValue("food").total)
        assertEquals(BigDecimal("3.00"), categories.getValue("travel").total)
    }

    @Test
    fun monthFilterExcludesOtherMonths() {
        seed()
        val categories = service.categories(YearMonth.of(2026, 11))
        assertEquals(2, categories.getValue("food").count)
        assertEquals(BigDecimal("0.30"), categories.getValue("food").total)
    }

    @Test
    fun emptyAndImmutableResultsAreDefined() {
        assertTrue(service.categories(null).isEmpty())
        seed()
        assertThrows<UnsupportedOperationException> { service.categories(null).clear() }
    }

    @Test
    fun commandOutputsSortedRowsAndRejectsMalformedMonth() {
        seed()
        val output = StringWriter()
        val line = ExpenseCommand.create(service)
        line.setOut(PrintWriter(output))
        line.setErr(PrintWriter(StringWriter()))
        assertEquals(0, line.execute("categories", "--month", "2026-11"))
        assertTrue(output.toString().contains("food\t2\t0.30"))
        assertTrue(output.toString().indexOf("food") < output.toString().indexOf("travel"))
        assertEquals(2, line.execute("categories", "--month", "2026-13"))
    }

    @Test
    fun emptyCommandHasExplicitCategoryCount() {
        val output = StringWriter()
        val line = ExpenseCommand.create(service)
        line.setOut(PrintWriter(output))
        assertEquals(0, line.execute("categories"))
        assertTrue(output.toString().contains("CATEGORIES 0"))
    }
}
