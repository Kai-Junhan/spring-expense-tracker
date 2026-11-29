package edu.assignment.expense;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertThrows;

class StorageFailureTest {
    @TempDir
    Path directory;

    @Test
    void failsClearlyWhenDirectoryIsAFile() throws Exception {
        Path file = Files.writeString(directory.resolve("file"), "not a directory");
        assertThrows(StorageException.class, () -> new JdbcExpenseRepository(file));
    }

    @Test
    void rejectsJdbcOptionsInDirectory() {
        assertThrows(IllegalArgumentException.class,
                () -> new JdbcExpenseRepository(directory.resolve("bad;options")));
    }
}
