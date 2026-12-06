package edu.assignment.expense

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import picocli.CommandLine
import java.io.PrintWriter
import java.io.StringWriter
import java.nio.file.Path

class ExpenseCommandTest {
    @TempDir
    lateinit var directory: Path
    private lateinit var service: ExpenseService
    private lateinit var output: StringWriter
    private lateinit var errors: StringWriter

    @BeforeEach
    fun setUp() {
        service = ExpenseService(JdbcExpenseRepository(directory))
        output = StringWriter()
        errors = StringWriter()
    }

    private fun execute(vararg args: String): Int {
        val command = ExpenseCommand.create(service)
        command.setOut(PrintWriter(output, true))
        command.setErr(PrintWriter(errors, true))
        return command.execute(*args)
    }

    @Test
    fun completeWorkflow() {
        assertEquals(0, execute("add", "--date", "2026-11-29", "--category", "Food", "--amount", "12.50", "--note", "lunch"))
        assertTrue(output.toString().contains("Added expense #1"))
        assertEquals(0, execute("list", "--month", "2026-11", "--category", "food"))
        assertTrue(output.toString().contains("lunch"))
        assertEquals(0, execute("update", "1", "--date", "2026-11-29", "--category", "travel", "--amount", "15"))
        assertEquals(0, execute("summary", "--month", "2026-11"))
        assertTrue(output.toString().contains("TOTAL 15.00 CNY"))
        assertEquals(0, execute("delete", "1"))
        assertTrue(service.list().isEmpty())
    }

    @Test
    fun helpVersionAndEmptyInvocation() {
        assertEquals(0, execute("--help"))
        assertTrue(output.toString().contains("summary"))
        assertEquals(0, execute("--version"))
        assertTrue(output.toString().contains("expense 1.1.0"))
        assertEquals(0, execute())
        assertEquals(0, execute("add", "--help"))
    }

    @ParameterizedTest
    @ValueSource(strings = ["2026-02-30", "2026-13-01", "yesterday"])
    fun rejectsInvalidDates(date: String) {
        assertEquals(2, execute("add", "--date", date, "--category", "food", "--amount", "1"))
        assertTrue(service.list().isEmpty())
    }

    @ParameterizedTest
    @ValueSource(strings = ["-1", "0", "1.001", "abc", "10000000000"])
    fun rejectsInvalidAmounts(amount: String) {
        assertEquals(2, execute("add", "--date", "2026-11-29", "--category", "food", "--amount", amount))
        assertTrue(service.list().isEmpty())
        assertFalse(errors.toString().isBlank())
    }

    @Test
    fun rejectsMissingUnknownAndMalformedArguments() {
        assertEquals(2, execute("add"))
        assertEquals(2, execute("unknown"))
        assertEquals(2, execute("summary", "--month", "2026-99"))
        assertEquals(2, execute("summary"))
        assertEquals(2, execute("list", "--other"))
        assertEquals(2, execute("delete", "abc"))
        assertEquals(2, execute("delete", "999"))
        assertEquals(2, execute("list", "--category", " "))
    }

    @Test
    fun emptySummaryIsWellDefined() {
        assertEquals(0, execute("summary", "--month", "2026-11"))
        assertTrue(output.toString().contains("COUNT 0 | TOTAL 0.00"))
    }

    @Test
    fun storageErrorsHaveExitOne() {
        service =
            ExpenseService(
                object : ExpenseRepository {
                    override fun add(expense: Expense): Expense = throw StorageException("disk unavailable", Exception())

                    override fun update(expense: Expense): Unit = throw UnsupportedOperationException()

                    override fun delete(id: Long): Boolean = throw UnsupportedOperationException()

                    override fun findAll(): List<Expense> = throw StorageException("disk unavailable", Exception())
                },
            )
        assertEquals(1, execute("list"))
        assertTrue(errors.toString().contains("disk unavailable"))
    }
}
