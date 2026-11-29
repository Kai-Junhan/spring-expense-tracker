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
import picocli.CommandLine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DateRangeTest {
    @TempDir
    Path directory;
    private ExpenseService service;

    @BeforeEach
    void setUp() {
        service = new ExpenseService(new JdbcExpenseRepository(directory));
        service.add(LocalDate.of(2026, 10, 31), "food", BigDecimal.ONE, "october");
        service.add(LocalDate.of(2026, 11, 1), "food", BigDecimal.ONE, "november");
        service.add(LocalDate.of(2026, 12, 1), "travel", BigDecimal.ONE, "december");
    }

    @Test
    void inclusiveBoundsSupportCrossMonthAndSingleDay() {
        assertEquals(2, service.list(null, null, LocalDate.of(2026, 10, 31), LocalDate.of(2026, 11, 1)).size());
        assertEquals(1, service.list(null, null, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 1)).size());
    }

    @Test
    void openBoundsAndOtherFiltersIntersect() {
        assertEquals(2, service.list(null, null, LocalDate.of(2026, 11, 1), null).size());
        assertEquals(2, service.list(null, null, null, LocalDate.of(2026, 11, 1)).size());
        assertEquals(1, service.list(YearMonth.of(2026, 11), "FOOD", LocalDate.MIN, LocalDate.MAX).size());
        assertTrue(service.list(null, "food", LocalDate.of(2026, 12, 1), null).isEmpty());
    }

    @Test
    void reversedRangeFailsBeforeReadingData() {
        assertThrows(IllegalArgumentException.class,
                () -> service.list(null, null, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 11, 1)));
        assertEquals(3, service.list(null, null).size());
    }

    @Test
    void listAndExportAcceptRangesAndRejectInvalidInput() {
        for (String command : new String[]{"list", "export"}) {
            StringWriter output = new StringWriter();
            CommandLine line = ExpenseCommand.create(service);
            line.setOut(new PrintWriter(output));
            line.setErr(new PrintWriter(new StringWriter()));
            assertEquals(0, line.execute(command, "--from", "2026-11-01", "--to", "2026-11-01"));
            assertTrue(output.toString().contains("november"));
            assertEquals(2, line.execute(command, "--from", "2026-02-30"));
            assertEquals(2, line.execute(command, "--from", "2026-12-01", "--to", "2026-11-01"));
        }
    }
}
