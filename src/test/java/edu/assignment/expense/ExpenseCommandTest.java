package edu.assignment.expense;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import picocli.CommandLine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExpenseCommandTest {
    @TempDir
    Path directory;
    private ExpenseService service;
    private StringWriter output;
    private StringWriter errors;

    @BeforeEach
    void setUp() {
        service = new ExpenseService(new JdbcExpenseRepository(directory));
        output = new StringWriter();
        errors = new StringWriter();
    }

    private int execute(String... args) {
        CommandLine command = ExpenseCommand.create(service);
        command.setOut(new PrintWriter(output, true));
        command.setErr(new PrintWriter(errors, true));
        return command.execute(args);
    }

    @Test
    void completeWorkflow() {
        assertEquals(0, execute("add", "--date", "2026-11-29", "--category", "Food", "--amount", "12.50", "--note", "lunch"));
        assertTrue(output.toString().contains("Added expense #1"));
        assertEquals(0, execute("list", "--month", "2026-11", "--category", "food"));
        assertTrue(output.toString().contains("lunch"));
        assertEquals(0, execute("update", "1", "--date", "2026-11-29", "--category", "travel", "--amount", "15"));
        assertEquals(0, execute("summary", "--month", "2026-11"));
        assertTrue(output.toString().contains("TOTAL 15.00 CNY"));
        assertEquals(0, execute("delete", "1"));
        assertTrue(service.list(null, null).isEmpty());
    }

    @Test
    void helpVersionAndEmptyInvocation() {
        assertEquals(0, execute("--help"));
        assertTrue(output.toString().contains("summary"));
        assertEquals(0, execute("--version"));
        assertTrue(output.toString().contains("1.0.0"));
        assertEquals(0, execute());
        assertEquals(0, execute("add", "--help"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-02-30", "2026-13-01", "yesterday"})
    void rejectsInvalidDates(String date) {
        assertEquals(2, execute("add", "--date", date, "--category", "food", "--amount", "1"));
        assertTrue(service.list(null, null).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "0", "1.001", "abc", "10000000000"})
    void rejectsInvalidAmounts(String amount) {
        assertEquals(2, execute("add", "--date", "2026-11-29", "--category", "food", "--amount", amount));
        assertTrue(service.list(null, null).isEmpty());
        assertFalse(errors.toString().isBlank());
    }

    @Test
    void rejectsMissingUnknownAndMalformedArguments() {
        assertEquals(2, execute("add"));
        assertEquals(2, execute("unknown"));
        assertEquals(2, execute("summary", "--month", "2026-99"));
        assertEquals(2, execute("summary"));
        assertEquals(2, execute("list", "--other"));
        assertEquals(2, execute("delete", "abc"));
        assertEquals(2, execute("delete", "999"));
        assertEquals(2, execute("list", "--category", " "));
    }

    @Test
    void emptySummaryIsWellDefined() {
        assertEquals(0, execute("summary", "--month", "2026-11"));
        assertTrue(output.toString().contains("COUNT 0 | TOTAL 0.00"));
    }

    @Test
    void storageErrorsHaveExitOne() {
        service = new ExpenseService(new ExpenseRepository() {
            @Override
            public Expense add(Expense expense) { throw new StorageException("disk unavailable", new Exception()); }
            @Override
            public void update(Expense expense) { throw new UnsupportedOperationException(); }
            @Override
            public boolean delete(long id) { throw new UnsupportedOperationException(); }
            @Override
            public List<Expense> findAll() { throw new StorageException("disk unavailable", new Exception()); }
        });
        assertEquals(1, execute("list"));
        assertTrue(errors.toString().contains("disk unavailable"));
    }
}
