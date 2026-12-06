package edu.assignment.expense

import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.sql.Connection
import java.sql.DriverManager
import java.sql.PreparedStatement
import java.sql.SQLException
import java.sql.Statement

/** The JDBC URL, schema and per-command autocommit behaviour match the previous release. */
class JdbcExpenseRepository(
    directory: Path,
) : ExpenseRepository {
    private val url: String

    init {
        val absolute = directory.toAbsolutePath().normalize()
        require(';' !in absolute.toString()) { "Data directory must not contain semicolons" }
        val path = absolute.resolve("expenses").toString().replace('\\', '/')
        url = "jdbc:h2:file:$path;DB_CLOSE_ON_EXIT=FALSE;LOCK_TIMEOUT=5000"
        try {
            Files.createDirectories(absolute)
            withConnection("Cannot open expense database; check the data directory") { connection ->
                connection.createStatement().use { statement ->
                    statement.executeUpdate(
                        """
                        CREATE TABLE IF NOT EXISTS expenses (
                            id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, expense_date DATE NOT NULL,
                            category VARCHAR(40) NOT NULL, amount DECIMAL(12,2) NOT NULL CHECK (amount > 0),
                            note VARCHAR(200) NOT NULL
                        )
                        """.trimIndent(),
                    )
                }
            }
        } catch (error: IOException) {
            throw StorageException("Cannot open expense database; check the data directory", error)
        }
    }

    private inline fun <T> withConnection(
        message: String,
        work: (Connection) -> T,
    ): T =
        try {
            DriverManager.getConnection(url, "sa", "").use(work)
        } catch (error: SQLException) {
            throw StorageException(message, error)
        }

    override fun add(expense: Expense): Expense =
        withConnection("Cannot save expense") { connection ->
            connection
                .prepareStatement(
                    "INSERT INTO expenses(expense_date,category,amount,note) VALUES(?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS,
                ).use { statement ->
                    bind(statement, expense)
                    statement.executeUpdate()
                    statement.generatedKeys.use { keys ->
                        if (!keys.next()) throw SQLException("No generated ID returned")
                        expense.withId(keys.getLong(1))
                    }
                }
        }

    override fun update(expense: Expense): Unit =
        withConnection("Cannot update expense") { connection ->
            connection
                .prepareStatement(
                    "UPDATE expenses SET expense_date=?,category=?,amount=?,note=? WHERE id=?",
                ).use { statement ->
                    bind(statement, expense)
                    statement.setLong(5, expense.id)
                    require(statement.executeUpdate() != 0) { "Expense not found: ${expense.id}" }
                }
        }

    private fun bind(
        statement: PreparedStatement,
        expense: Expense,
    ) {
        statement.setObject(1, expense.date)
        statement.setString(2, expense.category)
        statement.setBigDecimal(3, expense.amount)
        statement.setString(4, expense.note)
    }

    override fun delete(id: Long): Boolean =
        withConnection("Cannot delete expense") { connection ->
            connection.prepareStatement("DELETE FROM expenses WHERE id=?").use { statement ->
                statement.setLong(1, id)
                statement.executeUpdate() == 1
            }
        }

    override fun findAll(): List<Expense> =
        withConnection("Cannot read expenses") { connection ->
            connection.createStatement().use { statement ->
                statement.executeQuery("SELECT * FROM expenses ORDER BY expense_date,id").use { rows ->
                    buildList {
                        while (rows.next()) {
                            add(
                                Expense.create(
                                    rows.getLong("id"),
                                    rows.getDate("expense_date").toLocalDate(),
                                    rows.getString("category"),
                                    rows.getBigDecimal("amount"),
                                    rows.getString("note"),
                                ),
                            )
                        }
                    }
                }
            }
        }
}
