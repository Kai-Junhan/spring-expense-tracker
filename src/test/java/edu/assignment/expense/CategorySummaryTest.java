package edu.assignment.expense;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CategorySummaryTest {
    @TempDir
    Path directory;
    private ExpenseService service;

    @BeforeEach
    void setUp() {
        service = new ExpenseService(new JdbcExpenseRepository(directory));
    }

    private void seed() {
        service.add(LocalDate.of(2026, 11, 29), "Travel", new BigDecimal("3.00"), "");
        service.add(LocalDate.of(2026, 11, 29), "Food", new BigDecimal("0.10"), "");
        service.add(LocalDate.of(2026, 11, 1), " FOOD ", new BigDecimal("0.20"), "");
        service.add(LocalDate.of(2026, 12, 1), "food", new BigDecimal("1.00"), "");
    }

    @Test
    void countsAndTotalsAcrossAllMonthsUseNormalizedCategories() {
        seed();
        var categories = service.categories(null);
        assertEquals(List.of("food", "travel"), List.copyOf(categories.keySet()));
        assertEquals(3, categories.get("food").count());
        assertEquals(new BigDecimal("1.30"), categories.get("food").total());
        assertEquals(new BigDecimal("3.00"), categories.get("travel").total());
    }

    @Test
    void monthFilterExcludesOtherMonths() {
        seed();
        var categories = service.categories(YearMonth.of(2026, 11));
        assertEquals(2, categories.get("food").count());
        assertEquals(new BigDecimal("0.30"), categories.get("food").total());
    }

    @Test
    void emptyAndImmutableResultsAreDefined() {
        assertTrue(service.categories(null).isEmpty());
        seed();
        assertThrows(UnsupportedOperationException.class, () -> service.categories(null).clear());
    }

    @Test
    void commandOutputsSortedRowsAndRejectsMalformedMonth() {
        seed();
        StringWriter output = new StringWriter();
        CommandLine line = ExpenseCommand.create(service);
        line.setOut(new PrintWriter(output));
        line.setErr(new PrintWriter(new StringWriter()));
        assertEquals(0, line.execute("categories", "--month", "2026-11"));
        assertTrue(output.toString().contains("food\t2\t0.30"));
        assertTrue(output.toString().indexOf("food") < output.toString().indexOf("travel"));
        assertEquals(2, line.execute("categories", "--month", "2026-13"));
    }

    @Test
    void emptyCommandHasExplicitCategoryCount() {
        StringWriter output = new StringWriter();
        CommandLine line = ExpenseCommand.create(service);
        line.setOut(new PrintWriter(output));
        assertEquals(0, line.execute("categories"));
        assertTrue(output.toString().contains("CATEGORIES 0"));
    }
}
