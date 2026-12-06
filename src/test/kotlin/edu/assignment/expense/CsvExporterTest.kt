package edu.assignment.expense

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import picocli.CommandLine
import java.io.PrintWriter
import java.io.StringWriter
import java.math.BigDecimal
import java.nio.file.Path
import java.time.LocalDate

class CsvExporterTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun escapesCommasQuotesUnicodeAndFormulaPrefixes() {
        val result = StringWriter()
        CsvExporter.write(
            listOf(
                Expense.create(1, LocalDate.of(2026, 11, 29), "餐饮,午餐", BigDecimal("12.50"), "say \"hi\""),
                Expense.create(2, LocalDate.of(2026, 11, 29), "=sum(1)", BigDecimal.ONE, "@formula"),
                Expense.create(3, LocalDate.of(2026, 11, 29), "travel", BigDecimal.ONE, ""),
            ),
            PrintWriter(result),
        )
        assertEquals(
            "id,date,category,amount_cny,note\r\n" +
                "1,2026-11-29,\"餐饮,午餐\",12.50,\"say \"\"hi\"\"\"\r\n" +
                "2,2026-11-29,\"'=sum(1)\",1.00,\"'@formula\"\r\n" +
                "3,2026-11-29,\"travel\",1.00,\"\"\r\n",
            result.toString(),
        )
    }

    @Test
    fun commandExportsOnlyRequestedMonthAndCategory() {
        val service = ExpenseService(JdbcExpenseRepository(directory))
        service.add(LocalDate.of(2026, 11, 29), "food", BigDecimal.TEN, "lunch")
        service.add(LocalDate.of(2026, 12, 1), "food", BigDecimal.ONE, "next month")
        val result = StringWriter()
        val line = ExpenseCommand.create(service)
        line.setOut(PrintWriter(result))
        assertEquals(0, line.execute("export", "--month", "2026-11", "--category", "FOOD"))
        assertEquals(
            2,
            result
                .toString()
                .trimEnd()
                .split("\r\n")
                .size,
        )
        assertTrue(result.toString().contains("lunch"))
    }

    @Test
    fun emptyExportContainsOnlyHeader() {
        val result = StringWriter()
        CsvExporter.write(listOf(), PrintWriter(result))
        assertEquals("id,date,category,amount_cny,note\r\n", result.toString())
    }
}
