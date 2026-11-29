package edu.assignment.expense;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BudgetTest {
    @TempDir
    Path directory;
    private ExpenseService service;
    private final YearMonth month = YearMonth.of(2026, 11);

    @BeforeEach
    void setUp() {
        service = new ExpenseService(new JdbcExpenseRepository(directory));
    }

    @Test
    void emptyMonthHasFullBudgetRemaining() {
        var result = service.budget(month, new BigDecimal("5"));
        assertEquals(new BigDecimal("5.00"), result.remaining());
        assertEquals(new BigDecimal("0.00"), result.spent());
        assertEquals("WITHIN", result.status());
    }

    @Test
    void comparesExactDecimalTotalsAndExcludesOtherMonths() {
        service.add(LocalDate.of(2026, 11, 1), "food", new BigDecimal("0.10"), "");
        service.add(LocalDate.of(2026, 11, 2), "food", new BigDecimal("0.20"), "");
        service.add(LocalDate.of(2026, 12, 1), "food", new BigDecimal("99.00"), "");
        assertEquals("AT_LIMIT", service.budget(month, new BigDecimal("0.30")).status());
        assertEquals(new BigDecimal("0.70"), service.budget(month, new BigDecimal("1")).remaining());
        var over = service.budget(month, new BigDecimal("0.20"));
        assertEquals("OVER", over.status());
        assertEquals(new BigDecimal("-0.10"), over.remaining());
        assertEquals(3, service.list(null, null).size());
    }

    @Test
    void rejectsInvalidLimitsAndMissingMonth() {
        for (String value : new String[] {"0", "-1", "0.001", "10000000000"}) {
            assertThrows(IllegalArgumentException.class, () -> service.budget(month, new BigDecimal(value)));
        }
        assertThrows(IllegalArgumentException.class, () -> service.budget(month, null));
        assertThrows(IllegalArgumentException.class, () -> service.budget(null, BigDecimal.ONE));
        assertTrue(service.list(null, null).isEmpty());
    }

    @Test
    void commandShowsAmountsAndStatus() {
        StringWriter output = new StringWriter();
        var line = ExpenseCommand.create(service);
        line.setOut(new PrintWriter(output));
        assertEquals(0, line.execute("budget", "--month", "2026-11", "--limit", "5"));
        assertTrue(output.toString().contains("BUDGET 5.00 | SPENT 0.00 | REMAINING 5.00 CNY"));
        assertTrue(output.toString().contains("STATUS WITHIN"));
    }

    @Test
    void commandRejectsMalformedOrMissingArguments() {
        var line = ExpenseCommand.create(service);
        line.setErr(new PrintWriter(new StringWriter()));
        assertEquals(2, line.execute("budget", "--month", "2026-13", "--limit", "5"));
        assertEquals(2, line.execute("budget", "--month", "2026-11", "--limit", "0"));
        assertEquals(2, line.execute("budget", "--month", "2026-11", "--limit", "oops"));
        assertEquals(2, line.execute("budget", "--month", "2026-11"));
        assertEquals(2, line.execute("budget", "--limit", "5"));
    }
}
