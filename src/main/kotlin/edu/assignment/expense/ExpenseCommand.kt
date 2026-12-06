package edu.assignment.expense

import picocli.CommandLine
import picocli.CommandLine.Command
import picocli.CommandLine.Model.CommandSpec
import picocli.CommandLine.Option
import picocli.CommandLine.Parameters
import picocli.CommandLine.ParentCommand
import picocli.CommandLine.Spec
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.util.concurrent.Callable

internal const val EXPENSE_VERSION = "1.1.0"

@Command(
    name = "expense",
    mixinStandardHelpOptions = true,
    version = ["expense $EXPENSE_VERSION"],
    description = ["Personal expense tracker (single currency: CNY)."],
    subcommands = [
        ExpenseCommand.Add::class,
        ExpenseCommand.Update::class,
        ExpenseCommand.Delete::class,
        ExpenseCommand.ListExpenses::class,
        ExpenseCommand.Summary::class,
        ExpenseCommand.Export::class,
        ExpenseCommand.Categories::class,
        ExpenseCommand.Budget::class,
    ],
)
class ExpenseCommand(
    private val service: ExpenseService,
) : Runnable {
    @Spec
    private lateinit var spec: CommandSpec

    override fun run() = spec.commandLine().usage(spec.commandLine().out)

    companion object {
        fun create(service: ExpenseService): CommandLine =
            CommandLine(ExpenseCommand(service)).apply {
                registerConverter(YearMonth::class.java, YearMonth::parse)
                registerConverter(LocalDate::class.java, LocalDate::parse)
                setExecutionExceptionHandler { error, command, _ ->
                    command.err.println("Error: ${error.message}")
                    if (java.lang.Boolean.getBoolean("expense.debug")) {
                        error.printStackTrace(command.err)
                    }
                    if (error is IllegalArgumentException) 2 else 1
                }
            }
    }

    abstract class Subcommand : Callable<Int> {
        @ParentCommand
        private lateinit var parent: ExpenseCommand
        protected val service get() = parent.service
        protected val out get() = parent.spec.commandLine().out
    }

    abstract class Mutation : Subcommand() {
        @Option(names = ["--date"], required = true, description = ["Date: YYYY-MM-DD"])
        protected lateinit var date: LocalDate

        @Option(names = ["--category"], required = true)
        protected lateinit var category: String

        @Option(names = ["--amount"], required = true)
        protected lateinit var amount: BigDecimal

        @Option(names = ["--note"], defaultValue = "")
        protected var note: String = ""
    }

    @Command(name = "add", mixinStandardHelpOptions = true, description = ["Add an expense."])
    class Add : Mutation() {
        override fun call(): Int {
            val expense = service.add(date, category, amount, note)
            out.println("Added expense #${expense.id}")
            return 0
        }
    }

    @Command(name = "update", mixinStandardHelpOptions = true, description = ["Replace all fields of an expense."])
    class Update : Mutation() {
        @Parameters(index = "0", description = ["Expense ID"])
        private var id: Long = 0

        override fun call(): Int {
            service.update(id, date, category, amount, note)
            out.println("Updated expense #$id")
            return 0
        }
    }

    @Command(name = "delete", mixinStandardHelpOptions = true, description = ["Delete an expense by ID."])
    class Delete : Subcommand() {
        @Parameters(index = "0")
        private var id: Long = 0

        override fun call(): Int {
            service.delete(id)
            out.println("Deleted expense #$id")
            return 0
        }
    }

    abstract class Filtered : Subcommand() {
        @Option(names = ["--month"], description = ["Month: YYYY-MM"])
        private var month: YearMonth? = null

        @Option(names = ["--category"])
        private var category: String? = null

        @Option(names = ["--from"], description = ["Inclusive start date: YYYY-MM-DD"])
        private var from: LocalDate? = null

        @Option(names = ["--to"], description = ["Inclusive end date: YYYY-MM-DD"])
        private var to: LocalDate? = null

        protected fun matchingExpenses(): List<Expense> = service.list(month, category, from, to)
    }

    @Command(name = "list", mixinStandardHelpOptions = true, description = ["List expenses in date and ID order."])
    class ListExpenses : Filtered() {
        override fun call(): Int {
            out.println("ID\tDATE\tCATEGORY\tAMOUNT (CNY)\tNOTE")
            for (expense in matchingExpenses()) {
                out.printf(
                    "%d\t%s\t%s\t%s\t%s%n",
                    expense.id,
                    expense.date,
                    expense.category,
                    expense.amount.toPlainString(),
                    expense.note,
                )
            }
            return 0
        }
    }

    @Command(name = "export", mixinStandardHelpOptions = true, description = ["Export CSV to standard output."])
    class Export : Filtered() {
        override fun call(): Int {
            CsvExporter.write(matchingExpenses(), out)
            return if (out.checkError()) 1 else 0
        }
    }

    @Command(name = "categories", mixinStandardHelpOptions = true, description = ["List category counts and totals."])
    class Categories : Subcommand() {
        @Option(names = ["--month"], description = ["Optional month: YYYY-MM"])
        private var month: YearMonth? = null

        override fun call(): Int {
            val categories = service.categories(month)
            out.println("CATEGORY\tCOUNT\tTOTAL (CNY)")
            for ((name, total) in categories) {
                out.printf("%s\t%d\t%s%n", name, total.count, total.total.toPlainString())
            }
            out.println("CATEGORIES ${categories.size}")
            return 0
        }
    }

    @Command(name = "summary", mixinStandardHelpOptions = true, description = ["Show monthly category and daily totals."])
    class Summary : Subcommand() {
        @Option(names = ["--month"], required = true)
        private lateinit var month: YearMonth

        override fun call(): Int {
            val summary = service.summarize(month)
            out.printf("MONTH %s | COUNT %d | TOTAL %s CNY%n", month, summary.count, summary.total)
            out.println("BY CATEGORY")
            for ((name, total) in summary.byCategory.toSortedMap()) {
                out.println("$name\t$total")
            }
            out.println("BY DATE")
            for ((date, total) in summary.byDate) {
                out.println("$date\t$total")
            }
            return 0
        }
    }

    @Command(
        name = "budget",
        mixinStandardHelpOptions = true,
        description = ["Compare monthly expenses with a supplied budget."],
    )
    class Budget : Subcommand() {
        @Option(names = ["--month"], required = true, description = ["Month: YYYY-MM"])
        private lateinit var month: YearMonth

        @Option(names = ["--limit"], required = true, description = ["Positive budget amount in CNY"])
        private lateinit var limit: BigDecimal

        override fun call(): Int {
            val result = service.budget(month, limit)
            out.printf(
                "MONTH %s | BUDGET %s | SPENT %s | REMAINING %s CNY%n",
                month,
                result.limit.toPlainString(),
                result.spent.toPlainString(),
                result.remaining.toPlainString(),
            )
            out.println("STATUS ${result.status}")
            return 0
        }
    }
}
