package edu.assignment.expense

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.math.BigDecimal
import java.time.LocalDate

class ExpenseTest {
    @Test
    fun normalizesCategoryMoneyAndNote() {
        val expense = Expense.create(0, LocalDate.of(2026, 11, 29), " FOOD ", BigDecimal("12.5"), " lunch ")
        assertEquals("food", expense.category)
        assertEquals("lunch", expense.note)
        assertEquals(BigDecimal("12.50"), expense.amount)
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "-1", "0.001", "10000000000", "12.345"])
    fun rejectsInvalidMoney(value: String) {
        assertThrows<IllegalArgumentException> { Expense.create(0, LocalDate.now(), "food", BigDecimal(value), "") }
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "  ", "a\nb", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"])
    fun rejectsInvalidCategory(value: String) {
        assertThrows<IllegalArgumentException> { Expense.create(0, LocalDate.now(), value, BigDecimal.ONE, "") }
    }

    @Test
    fun validatesIdAndNote() {
        assertThrows<IllegalArgumentException> { Expense.create(-1, LocalDate.now(), "food", BigDecimal.ONE, "") }
        assertThrows<IllegalArgumentException> { Expense.create(0, LocalDate.now(), "food", BigDecimal.ONE, "x".repeat(201)) }
        assertThrows<IllegalArgumentException> { Expense.create(0, LocalDate.now(), "food", BigDecimal.ONE, "a\tb") }
    }

    @Test
    fun acceptsMaximumAmountAndUnicode() {
        val expense = Expense.create(1, LocalDate.of(2024, 2, 29), "餐饮", BigDecimal("9999999999.99"), "午餐")
        assertEquals("餐饮", expense.category)
    }
}
