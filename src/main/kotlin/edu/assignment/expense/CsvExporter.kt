package edu.assignment.expense

import java.io.PrintWriter

/** CSV text fields are quoted; spreadsheet formula prefixes are escaped. */
object CsvExporter {
    fun write(
        expenses: List<Expense>,
        out: PrintWriter,
    ) {
        out.print("id,date,category,amount_cny,note\r\n")
        for (expense in expenses) {
            out.printf(
                "%d,%s,%s,%s,%s\r\n",
                expense.id,
                expense.date,
                quote(expense.category),
                expense.amount.toPlainString(),
                quote(expense.note),
            )
        }
        out.flush()
    }

    private fun quote(value: String): String {
        val safe = if (value.isNotEmpty() && value.first() in "=+-@") "'$value" else value
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }
}
