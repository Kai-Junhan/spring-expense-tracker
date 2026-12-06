package edu.assignment.expense

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.math.BigDecimal
import java.nio.file.Path
import java.time.LocalDate
import java.time.YearMonth

class ExpenseServiceTest {
    @TempDir
    lateinit var directory: Path
    private lateinit var service: ExpenseService

    @BeforeEach
    fun setUp() {
        service = ExpenseService(JdbcExpenseRepository(directory))
    }

    @Test
    fun summarySeparatesMonthsAndAccumulatesExactDecimalsInDateOrder() {
        service.add(LocalDate.of(2026, 11, 29), "Food", BigDecimal("0.10"), "")
        service.add(LocalDate.of(2026, 11, 1), "food", BigDecimal("0.20"), "")
        service.add(LocalDate.of(2026, 11, 29), "travel", BigDecimal("3.00"), "")
        service.add(LocalDate.of(2026, 12, 1), "food", BigDecimal("99.00"), "")
        val result = service.summarize(YearMonth.of(2026, 11))
        assertEquals(3, result.count)
        assertEquals(BigDecimal("3.30"), result.total)
        assertEquals(BigDecimal("0.30"), result.byCategory.getValue("food"))
        assertEquals(BigDecimal("3.10"), result.byDate.get(LocalDate.of(2026, 11, 29)))
        assertEquals(LocalDate.of(2026, 11, 1), result.byDate.firstKey())
        assertThrows<UnsupportedOperationException> { (result.byCategory as MutableMap<String, BigDecimal>).clear() }
        assertThrows<UnsupportedOperationException> { result.byDate.clear() }
    }

    @Test
    fun filtersNormalizeCategoryAndHandleEmptyResults() {
        service.add(LocalDate.of(2026, 11, 1), "Food", BigDecimal.ONE, "")
        assertEquals(1, service.list(null, " FOOD ").size)
        assertTrue(service.list(null, "travel").isEmpty())
        assertEquals(BigDecimal("0.00"), service.summarize(YearMonth.of(2026, 12)).total)
        assertThrows<IllegalArgumentException> { service.list(null, " ") }
        assertThrows<IllegalArgumentException> { service.summarize(null) }
    }

    @Test
    fun updatesDeletesAndRejectsMissingIds() {
        val expense = service.add(LocalDate.of(2026, 11, 1), "food", BigDecimal.ONE, "old")
        service.update(expense.id, LocalDate.of(2026, 11, 2), "travel", BigDecimal.TEN, "new")
        assertEquals("new", service.list()[0].note)
        assertEquals("travel", service.list()[0].category)
        service.delete(expense.id)
        assertTrue(service.list().isEmpty())
        assertThrows<IllegalArgumentException> { service.delete(expense.id) }
        assertThrows<IllegalArgumentException> { service.delete(0) }
        assertThrows<IllegalArgumentException> { service.update(0, LocalDate.now(), "food", BigDecimal.ONE, "") }
        assertThrows<IllegalArgumentException> { service.update(999, LocalDate.now(), "food", BigDecimal.ONE, "") }
    }

    @Test
    fun preservesDataAcrossRepositoryReopenAndDoesNotReuseDeletedIds() {
        val first = service.add(LocalDate.of(2026, 11, 1), "餐饮", BigDecimal.TEN, "午餐 'quoted'")
        val reopened = ExpenseService(JdbcExpenseRepository(directory))
        assertEquals(listOf(first), reopened.list(null, null))
        reopened.delete(first.id)
        val next = reopened.add(LocalDate.of(2026, 11, 2), "food", BigDecimal.ONE, "")
        assertTrue(next.id > first.id)
    }

    @Test
    fun invalidMutationDoesNotChangeExistingData() {
        service.add(LocalDate.of(2026, 11, 1), "food", BigDecimal.ONE, "original")
        assertThrows<IllegalArgumentException> { service.update(1, LocalDate.now(), "food", BigDecimal("-1"), "bad") }
        assertEquals("original", service.list()[0].note)
    }
}
