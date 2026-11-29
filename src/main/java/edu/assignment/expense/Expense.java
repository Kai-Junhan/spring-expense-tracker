package edu.assignment.expense;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;

/** Validated immutable expense; monetary values always have exactly two decimals. */
public record Expense(long id, LocalDate date, String category, BigDecimal amount, String note) {
    public Expense {
        if (id < 0) {
            throw new IllegalArgumentException("ID must not be negative");
        }
        Objects.requireNonNull(date, "Date is required");
        Objects.requireNonNull(amount, "Amount is required");
        category = Objects.requireNonNull(category, "Category is required").strip().toLowerCase(Locale.ROOT);
        note = Objects.requireNonNull(note, "Note is required").strip();
        if (category.isEmpty() || category.length() > 40 || category.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Category must contain 1-40 printable characters");
        }
        if (note.length() > 200 || note.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Note must contain at most 200 printable characters");
        }
        try {
            amount = amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("Amount must have at most two decimal places", exception);
        }
        if (amount.signum() <= 0 || amount.compareTo(new BigDecimal("9999999999.99")) > 0) {
            throw new IllegalArgumentException("Amount must be between 0.01 and 9999999999.99");
        }
    }
}
