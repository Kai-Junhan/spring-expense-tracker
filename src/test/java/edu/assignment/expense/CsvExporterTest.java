package edu.assignment.expense;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvExporterTest {
    @TempDir
    Path directory;

    @Test
    void escapesCommasQuotesUnicodeAndFormulaPrefixes() {
        StringWriter result = new StringWriter();
        CsvExporter.write(List.of(
                new Expense(1, LocalDate.of(2026, 11, 29), "餐饮,午餐", new BigDecimal("12.50"), "say \"hi\""),
                new Expense(2, LocalDate.of(2026, 11, 29), "=sum(1)", BigDecimal.ONE, "@formula"),
                new Expense(3, LocalDate.of(2026, 11, 29), "travel", BigDecimal.ONE, "")),
                new PrintWriter(result));
        assertEquals("id,date,category,amount_cny,note\r\n"
                + "1,2026-11-29,\"餐饮,午餐\",12.50,\"say \"\"hi\"\"\"\r\n"
                + "2,2026-11-29,\"'=sum(1)\",1.00,\"'@formula\"\r\n"
                + "3,2026-11-29,\"travel\",1.00,\"\"\r\n", result.toString());
    }

    @Test
    void commandExportsOnlyRequestedMonthAndCategory() {
        ExpenseService service = new ExpenseService(new JdbcExpenseRepository(directory));
        service.add(LocalDate.of(2026, 11, 29), "food", BigDecimal.TEN, "lunch");
        service.add(LocalDate.of(2026, 12, 1), "food", BigDecimal.ONE, "next month");
        StringWriter result = new StringWriter();
        CommandLine line = ExpenseCommand.create(service);
        line.setOut(new PrintWriter(result));
        assertEquals(0, line.execute("export", "--month", "2026-11", "--category", "FOOD"));
        assertEquals(2, result.toString().split("\r\n").length);
        assertTrue(result.toString().contains("lunch"));
    }

    @Test
    void emptyExportContainsOnlyHeader() {
        StringWriter result = new StringWriter();
        CsvExporter.write(List.of(), new PrintWriter(result));
        assertEquals("id,date,category,amount_cny,note\r\n", result.toString());
    }
}
