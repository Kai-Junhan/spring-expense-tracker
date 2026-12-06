package edu.assignment.expense

import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.util.Collections
import java.util.NavigableMap
import java.util.TreeMap

class ExpenseService(
    private val repository: ExpenseRepository,
) {
    fun add(
        date: LocalDate,
        category: String,
        amount: BigDecimal,
        note: String,
    ): Expense = repository.add(Expense.create(0, date, category, amount, note))

    fun update(
        id: Long,
        date: LocalDate,
        category: String,
        amount: BigDecimal,
        note: String,
    ) {
        require(id > 0) { "ID must be positive" }
        repository.update(Expense.create(id, date, category, amount, note))
    }

    fun delete(id: Long) {
        require(id > 0) { "ID must be positive" }
        require(repository.delete(id)) { "Expense not found: $id" }
    }

    fun list(
        month: YearMonth? = null,
        category: String? = null,
        from: LocalDate? = null,
        to: LocalDate? = null,
    ): List<Expense> {
        require(from == null || to == null || from <= to) { "Start date must not be after end date" }
        val normalized = category?.let(::normalizedCategory)
        require(normalized == null || normalized.isNotEmpty()) { "Category filter must not be blank" }
        return repository.findAll().filter { expense ->
            (month == null || YearMonth.from(expense.date) == month) &&
                (normalized == null || expense.category == normalized) &&
                (from == null || expense.date >= from) &&
                (to == null || expense.date <= to)
        }
    }

    fun categories(month: YearMonth?): NavigableMap<String, CategoryTotal> {
        val totals = TreeMap<String, CategoryTotal>()
        for (expense in list(month)) {
            totals.merge(expense.category, CategoryTotal(1, expense.amount)) { left, right ->
                CategoryTotal(left.count + right.count, left.total + right.total)
            }
        }
        return Collections.unmodifiableNavigableMap(totals)
    }

    data class CategoryTotal(
        val count: Int,
        val total: BigDecimal,
    )

    enum class BudgetStatus { WITHIN, AT_LIMIT, OVER }

    data class BudgetResult(
        val limit: BigDecimal,
        val spent: BigDecimal,
        val remaining: BigDecimal,
        val status: BudgetStatus,
    )

    fun budget(
        month: YearMonth?,
        limit: BigDecimal?,
    ): BudgetResult {
        val cap = money(requireNotNull(limit) { "Budget limit is required" }, "Budget limit")
        val spent = summarize(month).total
        val remaining = cap - spent
        val status =
            when (remaining.signum()) {
                1 -> BudgetStatus.WITHIN
                0 -> BudgetStatus.AT_LIMIT
                else -> BudgetStatus.OVER
            }
        return BudgetResult(cap, spent, remaining, status)
    }

    data class Summary(
        val count: Int,
        val total: BigDecimal,
        val byCategory: Map<String, BigDecimal>,
        val byDate: NavigableMap<LocalDate, BigDecimal>,
    )

    fun summarize(month: YearMonth?): Summary {
        val expenses = list(requireNotNull(month) { "Month is required" })
        val byCategory = HashMap<String, BigDecimal>()
        val byDate = TreeMap<LocalDate, BigDecimal>()
        var total = BigDecimal("0.00")
        for (expense in expenses) {
            byCategory.merge(expense.category, expense.amount, BigDecimal::add)
            byDate.merge(expense.date, expense.amount, BigDecimal::add)
            total += expense.amount
        }
        return Summary(expenses.size, total, Collections.unmodifiableMap(byCategory), Collections.unmodifiableNavigableMap(byDate))
    }
}
