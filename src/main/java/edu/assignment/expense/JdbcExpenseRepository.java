package edu.assignment.expense;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** H2 commits each single-statement mutation atomically. Connections are always closed. */
public final class JdbcExpenseRepository implements ExpenseRepository {
    private final String url;

    public JdbcExpenseRepository(Path directory) {
        try {
            Path absolute = directory.toAbsolutePath().normalize();
            if (absolute.toString().contains(";")) {
                throw new IllegalArgumentException("Data directory must not contain semicolons");
            }
            Files.createDirectories(absolute);
            url = "jdbc:h2:file:" + absolute.resolve("expenses").toString().replace('\\', '/')
                    + ";DB_CLOSE_ON_EXIT=FALSE;LOCK_TIMEOUT=5000";
            try (Connection connection = connect(); Statement statement = connection.createStatement()) {
                statement.executeUpdate("CREATE TABLE IF NOT EXISTS expenses ("
                        + "id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, expense_date DATE NOT NULL, "
                        + "category VARCHAR(40) NOT NULL, amount DECIMAL(12,2) NOT NULL CHECK (amount > 0), "
                        + "note VARCHAR(200) NOT NULL)");
            }
        } catch (java.io.IOException | SQLException exception) {
            throw new StorageException("Cannot open expense database; check the data directory", exception);
        }
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url, "sa", "");
    }

    @Override
    public Expense add(Expense expense) {
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO expenses(expense_date,category,amount,note) VALUES(?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
            bind(statement, expense);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No generated ID returned");
                }
                return new Expense(keys.getLong(1), expense.date(), expense.category(), expense.amount(), expense.note());
            }
        } catch (SQLException exception) {
            throw new StorageException("Cannot save expense", exception);
        }
    }

    @Override
    public void update(Expense expense) {
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(
                        "UPDATE expenses SET expense_date=?,category=?,amount=?,note=? WHERE id=?")) {
            bind(statement, expense);
            statement.setLong(5, expense.id());
            if (statement.executeUpdate() == 0) {
                throw new IllegalArgumentException("Expense not found: " + expense.id());
            }
        } catch (SQLException exception) {
            throw new StorageException("Cannot update expense", exception);
        }
    }

    private static void bind(PreparedStatement statement, Expense expense) throws SQLException {
        statement.setObject(1, expense.date());
        statement.setString(2, expense.category());
        statement.setBigDecimal(3, expense.amount());
        statement.setString(4, expense.note());
    }

    @Override
    public boolean delete(long id) {
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement("DELETE FROM expenses WHERE id=?")) {
            statement.setLong(1, id);
            return statement.executeUpdate() == 1;
        } catch (SQLException exception) {
            throw new StorageException("Cannot delete expense", exception);
        }
    }

    @Override
    public List<Expense> findAll() {
        try (Connection connection = connect(); Statement statement = connection.createStatement();
                ResultSet rows = statement.executeQuery("SELECT * FROM expenses ORDER BY expense_date,id")) {
            List<Expense> result = new ArrayList<>();
            while (rows.next()) {
                result.add(new Expense(rows.getLong("id"), rows.getDate("expense_date").toLocalDate(),
                        rows.getString("category"), rows.getBigDecimal("amount"), rows.getString("note")));
            }
            return List.copyOf(result);
        } catch (SQLException exception) {
            throw new StorageException("Cannot read expenses", exception);
        }
    }
}
