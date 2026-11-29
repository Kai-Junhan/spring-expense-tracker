package edu.assignment.expense;

import java.util.List;

public interface ExpenseRepository {
    Expense add(Expense expense);
    void update(Expense expense);
    boolean delete(long id);
    List<Expense> findAll();
}
