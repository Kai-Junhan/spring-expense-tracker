package edu.assignment.expense;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExpenseServiceTest {
    @TempDir
    Path directory;
    private ExpenseService service;

    @BeforeEach
    void setUp() {
        service = new ExpenseService(new JdbcExpenseRepository(directory));
    }

    @Test
    void summarySeparatesMonthsAndAccumulatesExactDecimalsInDateOrder() {
        service.add(LocalDate.of(2026, 11, 29), "Food", new BigDecimal("0.10"), "");
        service.add(LocalDate.of(2026, 11, 1), "food", new BigDecimal("0.20"), "");
        service.add(LocalDate.of(2026, 11, 29), "travel", new BigDecimal("3.00"), "");
        service.add(LocalDate.of(2026, 12, 1), "food", new BigDecimal("99.00"), "");
        ExpenseService.Summary result = service.summarize(YearMonth.of(2026, 11));
        assertEquals(3, result.count());
        assertEquals(new BigDecimal("3.30"), result.total());
        assertEquals(new BigDecimal("0.30"), result.byCategory().get("food"));
        assertEquals(new BigDecimal("3.10"), result.byDate().get(LocalDate.of(2026, 11, 29)));
        assertEquals(LocalDate.of(2026, 11, 1), result.byDate().firstKey());
        assertThrows(UnsupportedOperationException.class, () -> result.byCategory().clear());
        assertThrows(UnsupportedOperationException.class, () -> result.byDate().clear());
    }

    @Test
    void filtersNormalizeCategoryAndHandleEmptyResults() {
        service.add(LocalDate.of(2026, 11, 1), "Food", BigDecimal.ONE, "");
        assertEquals(1, service.list(null, " FOOD ").size());
        assertTrue(service.list(null, "travel").isEmpty());
        assertEquals(new BigDecimal("0.00"), service.summarize(YearMonth.of(2026, 12)).total());
        assertThrows(IllegalArgumentException.class, () -> service.list(null, " "));
        assertThrows(IllegalArgumentException.class, () -> service.summarize(null));
    }

    @Test
    void updatesDeletesAndRejectsMissingIds() {
        Expense expense = service.add(LocalDate.of(2026, 11, 1), "food", BigDecimal.ONE, "old");
        service.update(expense.id(), LocalDate.of(2026, 11, 2), "travel", BigDecimal.TEN, "new");
        assertEquals("new", service.list(null, null).get(0).note());
        assertEquals("travel", service.list(null, null).get(0).category());
        service.delete(expense.id());
        assertTrue(service.list(null, null).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> service.delete(expense.id()));
        assertThrows(IllegalArgumentException.class, () -> service.delete(0));
        assertThrows(IllegalArgumentException.class,
                () -> service.update(0, LocalDate.now(), "food", BigDecimal.ONE, ""));
        assertThrows(IllegalArgumentException.class,
                () -> service.update(999, LocalDate.now(), "food", BigDecimal.ONE, ""));
    }

    @Test
    void preservesDataAcrossRepositoryReopenAndDoesNotReuseDeletedIds() {
        Expense first = service.add(LocalDate.of(2026, 11, 1), "餐饮", BigDecimal.TEN, "午餐 'quoted'");
        ExpenseService reopened = new ExpenseService(new JdbcExpenseRepository(directory));
        assertEquals(List.of(first), reopened.list(null, null));
        reopened.delete(first.id());
        Expense next = reopened.add(LocalDate.of(2026, 11, 2), "food", BigDecimal.ONE, "");
        assertTrue(next.id() > first.id());
    }

    @Test
    void invalidMutationDoesNotChangeExistingData() {
        service.add(LocalDate.of(2026, 11, 1), "food", BigDecimal.ONE, "original");
        assertThrows(IllegalArgumentException.class,
                () -> service.update(1, LocalDate.now(), "food", new BigDecimal("-1"), "bad"));
        assertEquals("original", service.list(null, null).get(0).note());
    }
}
