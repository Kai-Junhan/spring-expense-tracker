package edu.assignment.expense;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ExpenseTest {
    @Test
    void normalizesCategoryMoneyAndNote() {
        Expense expense = new Expense(0, LocalDate.of(2026, 11, 29), " FOOD ", new BigDecimal("12.5"), " lunch ");
        assertEquals("food", expense.category());
        assertEquals("lunch", expense.note());
        assertEquals(new BigDecimal("12.50"), expense.amount());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "0.001", "10000000000", "12.345"})
    void rejectsInvalidMoney(String value) {
        assertThrows(IllegalArgumentException.class,
                () -> new Expense(0, LocalDate.now(), "food", new BigDecimal(value), ""));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "a\nb", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"})
    void rejectsInvalidCategory(String value) {
        assertThrows(IllegalArgumentException.class,
                () -> new Expense(0, LocalDate.now(), value, BigDecimal.ONE, ""));
    }

    @Test
    void validatesIdAndNote() {
        assertThrows(IllegalArgumentException.class,
                () -> new Expense(-1, LocalDate.now(), "food", BigDecimal.ONE, ""));
        assertThrows(IllegalArgumentException.class,
                () -> new Expense(0, LocalDate.now(), "food", BigDecimal.ONE, "x".repeat(201)));
        assertThrows(IllegalArgumentException.class,
                () -> new Expense(0, LocalDate.now(), "food", BigDecimal.ONE, "a\tb"));
    }

    @Test
    void acceptsMaximumAmountAndUnicode() {
        Expense expense = new Expense(1, LocalDate.of(2024, 2, 29), "餐饮", new BigDecimal("9999999999.99"), "午餐");
        assertEquals("餐饮", expense.category());
    }
}
