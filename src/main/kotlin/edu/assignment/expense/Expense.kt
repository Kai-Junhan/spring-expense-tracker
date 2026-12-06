package edu.assignment.expense

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.util.Locale

/** An immutable expense. Only the factory accepts raw text and monetary inputs. */
@ConsistentCopyVisibility
data class Expense private constructor(
    val id: Long,
    val date: LocalDate,
    val category: String,
    val amount: BigDecimal,
    val note: String,
) {
    init {
        require(id >= 0) { "ID must not be negative" }
    }

    internal fun withId(id: Long): Expense = copy(id = id)

    companion object {
        fun create(
            id: Long,
            date: LocalDate,
            category: String,
            amount: BigDecimal,
            note: String,
        ): Expense {
            val normalizedCategory = normalizedCategory(category)
            val normalizedNote = note.trim { Character.isWhitespace(it) }
            require(normalizedCategory.length in 1..40 && normalizedCategory.none(Char::isISOControl)) {
                "Category must contain 1-40 printable characters"
            }
            require(normalizedNote.length <= 200 && normalizedNote.none(Char::isISOControl)) {
                "Note must contain at most 200 printable characters"
            }
            return Expense(id, date, normalizedCategory, money(amount, "Amount"), normalizedNote)
        }
    }
}

internal fun normalizedCategory(category: String): String = category.trim { Character.isWhitespace(it) }.lowercase(Locale.ROOT)

private val maxAmount = BigDecimal("9999999999.99")

internal fun money(
    value: BigDecimal,
    label: String,
): BigDecimal {
    val scaled =
        try {
            value.setScale(2, RoundingMode.UNNECESSARY)
        } catch (error: ArithmeticException) {
            throw IllegalArgumentException("$label must have at most two decimal places", error)
        }
    require(scaled.signum() > 0 && scaled <= maxAmount) { "$label must be between 0.01 and 9999999999.99" }
    return scaled
}
