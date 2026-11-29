package edu.assignment.expense;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

public final class ExpenseService {
    private final ExpenseRepository repository;

    public ExpenseService(ExpenseRepository repository) {
        this.repository = repository;
    }

    public Expense add(LocalDate date, String category, BigDecimal amount, String note) {
        return repository.add(new Expense(0, date, category, amount, note));
    }

    public void update(long id, LocalDate date, String category, BigDecimal amount, String note) {
        requireId(id);
        repository.update(new Expense(id, date, category, amount, note));
    }

    public void delete(long id) {
        requireId(id);
        if (!repository.delete(id)) {
            throw new IllegalArgumentException("Expense not found: " + id);
        }
    }

    private static void requireId(long id) {
        if (id <= 0) {
            throw new IllegalArgumentException("ID must be positive");
        }
    }

    public List<Expense> list(YearMonth month, String category) {
        return list(month, category, null, null);
    }

    public List<Expense> list(YearMonth month, String category, LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("Start date must not be after end date");
        }
        String normalized = category == null ? null : category.strip().toLowerCase(Locale.ROOT);
        if (normalized != null && normalized.isEmpty()) {
            throw new IllegalArgumentException("Category filter must not be blank");
        }
        return repository.findAll().stream()
                .filter(expense -> month == null || YearMonth.from(expense.date()).equals(month))
                .filter(expense -> normalized == null || expense.category().equals(normalized))
                .filter(expense -> from == null || !expense.date().isBefore(from))
                .filter(expense -> to == null || !expense.date().isAfter(to))
                .toList();
    }

    public NavigableMap<String, CategoryTotal> categories(YearMonth month) {
        NavigableMap<String, CategoryTotal> totals = new TreeMap<>();
        for (Expense expense : list(month, null)) {
            CategoryTotal value = new CategoryTotal(1, expense.amount());
            totals.merge(expense.category(), value, (left, right) ->
                    new CategoryTotal(left.count() + right.count(), left.total().add(right.total())));
        }
        return Collections.unmodifiableNavigableMap(totals);
    }

    public record CategoryTotal(int count, BigDecimal total) { }

    public BudgetResult budget(YearMonth month, BigDecimal limit) {
        if (limit == null) {
            throw new IllegalArgumentException("Budget limit is required");
        }
        try {
            limit = limit.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("Budget limit must have at most two decimal places", exception);
        }
        if (limit.signum() <= 0 || limit.compareTo(new BigDecimal("9999999999.99")) > 0) {
            throw new IllegalArgumentException("Budget limit must be between 0.01 and 9999999999.99");
        }
        BigDecimal spent = summarize(month).total();
        BigDecimal remaining = limit.subtract(spent);
        String status = remaining.signum() > 0 ? "WITHIN" : remaining.signum() == 0 ? "AT_LIMIT" : "OVER";
        return new BudgetResult(limit, spent, remaining, status);
    }

    public record BudgetResult(BigDecimal limit, BigDecimal spent, BigDecimal remaining, String status) { }

    public Summary summarize(YearMonth month) {
        if (month == null) {
            throw new IllegalArgumentException("Month is required");
        }
        List<Expense> expenses = list(month, null);
        Map<String, BigDecimal> byCategory = new HashMap<>();
        NavigableMap<LocalDate, BigDecimal> byDate = new TreeMap<>();
        BigDecimal total = new BigDecimal("0.00");
        for (Expense expense : expenses) {
            byCategory.merge(expense.category(), expense.amount(), BigDecimal::add);
            byDate.merge(expense.date(), expense.amount(), BigDecimal::add);
            total = total.add(expense.amount());
        }
        return new Summary(expenses.size(), total, Map.copyOf(byCategory),
                Collections.unmodifiableNavigableMap(byDate));
    }

    public record Summary(int count, BigDecimal total, Map<String, BigDecimal> byCategory,
            NavigableMap<LocalDate, BigDecimal> byDate) { }
}
