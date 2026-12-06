package edu.assignment.expense

interface ExpenseRepository {
    fun add(expense: Expense): Expense

    fun update(expense: Expense)

    fun delete(id: Long): Boolean

    /** Ascending date, then ascending ID. */
    fun findAll(): List<Expense>
}

/** Storage failures become a concise CLI message with exit code 1. */
class StorageException(
    message: String,
    cause: Exception,
) : RuntimeException(message, cause)
