package edu.assignment.expense;

import java.io.PrintWriter;
import java.util.List;

/** CSV text fields are quoted; spreadsheet formula prefixes are escaped. */
public final class CsvExporter {
    private CsvExporter() { }

    public static void write(List<Expense> expenses, PrintWriter out) {
        out.print("id,date,category,amount_cny,note\r\n");
        for (Expense expense : expenses) {
            out.printf("%d,%s,%s,%s,%s\r\n", expense.id(), expense.date(),
                    quote(expense.category()), expense.amount().toPlainString(), quote(expense.note()));
        }
        out.flush();
    }

    private static String quote(String value) {
        String safe = value;
        if (!value.isEmpty() && "=+-@".indexOf(value.charAt(0)) >= 0) {
            safe = "'" + value;
        }
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
}
