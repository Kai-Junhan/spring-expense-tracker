package edu.assignment.expense;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExpenseApplicationTest {
    @TempDir
    Path directory;

    @Test
    void springContextWiresRepositoryAndServiceAndClosesBetweenRuns() {
        String previous = System.getProperty("expense.data-dir");
        System.setProperty("expense.data-dir", directory.toString());
        try {
            assertEquals(0, ExpenseApplication.run(new String[]{"add", "--date", "2026-11-29",
                    "--category", "food", "--amount", "1"}));
            assertEquals(0, ExpenseApplication.run(new String[]{"summary", "--month", "2026-11"}));
        } finally {
            restore(previous);
        }
    }

    @Test
    void startupFailureReturnsOne() throws Exception {
        String previous = System.getProperty("expense.data-dir");
        Path file = Files.writeString(directory.resolve("not-directory"), "x");
        System.setProperty("expense.data-dir", file.toString());
        try {
            assertEquals(1, ExpenseApplication.run(new String[]{"list"}));
        } finally {
            restore(previous);
        }
    }

    private static void restore(String previous) {
        if (previous == null) {
            System.clearProperty("expense.data-dir");
        } else {
            System.setProperty("expense.data-dir", previous);
        }
    }
}
