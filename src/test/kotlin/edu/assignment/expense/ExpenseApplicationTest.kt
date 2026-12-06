package edu.assignment.expense

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class ExpenseApplicationTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun springContextWiresRepositoryAndServiceAndClosesBetweenRuns() {
        val previous = System.getProperty("expense.data-dir")
        System.setProperty("expense.data-dir", directory.toString())
        try {
            assertEquals(
                0,
                ExpenseApplication.run(
                    arrayOf(
                        "add",
                        "--date",
                        "2026-11-29",
                        "--category",
                        "food",
                        "--amount",
                        "1",
                    ),
                ),
            )
            assertEquals(0, ExpenseApplication.run(arrayOf("summary", "--month", "2026-11")))
        } finally {
            restore(previous)
        }
    }

    @Test
    fun startupFailureReturnsOne() {
        val previous = System.getProperty("expense.data-dir")
        val file = Files.writeString(directory.resolve("not-directory"), "x")
        System.setProperty("expense.data-dir", file.toString())
        try {
            assertEquals(1, ExpenseApplication.run(arrayOf("list")))
        } finally {
            restore(previous)
        }
    }

    private fun restore(previous: String?) {
        if (previous == null) {
            System.clearProperty("expense.data-dir")
        } else {
            System.setProperty("expense.data-dir", previous)
        }
    }
}
