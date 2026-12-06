package edu.assignment.expense

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class StorageFailureTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun failsClearlyWhenDirectoryIsAFile() {
        val file = Files.writeString(directory.resolve("file"), "not a directory")
        assertThrows<StorageException> { JdbcExpenseRepository(file) }
    }

    @Test
    fun rejectsJdbcOptionsInDirectory() {
        assertThrows<IllegalArgumentException> { JdbcExpenseRepository(directory.resolve("bad;options")) }
    }
}
