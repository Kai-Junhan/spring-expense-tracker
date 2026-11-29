package edu.assignment.expense;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;
import java.util.concurrent.Callable;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;
import picocli.CommandLine.Spec;
import picocli.CommandLine.Model.CommandSpec;

@Command(name = "expense", mixinStandardHelpOptions = true, version = "expense 1.0.0",
        description = "Personal expense tracker (single currency: CNY).",
        subcommands = {ExpenseCommand.Add.class, ExpenseCommand.Update.class,
                ExpenseCommand.Delete.class, ExpenseCommand.ListExpenses.class, ExpenseCommand.Summary.class, ExpenseCommand.Export.class, ExpenseCommand.Categories.class, ExpenseCommand.Budget.class})
public final class ExpenseCommand implements Runnable {
    private final ExpenseService service;
    @Spec
    private CommandSpec spec;

    public ExpenseCommand(ExpenseService service) {
        this.service = service;
    }

    public static CommandLine create(ExpenseService service) {
        CommandLine line = new CommandLine(new ExpenseCommand(service));
        line.registerConverter(YearMonth.class, YearMonth::parse);
        line.registerConverter(LocalDate.class, LocalDate::parse);
        line.setExecutionExceptionHandler((exception, command, parseResult) -> {
            command.getErr().println("Error: " + exception.getMessage());
            if (Boolean.getBoolean("expense.debug")) {
                exception.printStackTrace(command.getErr());
            }
            return exception instanceof IllegalArgumentException ? 2 : 1;
        });
        return line;
    }

    @Override
    public void run() {
        spec.commandLine().usage(spec.commandLine().getOut());
    }

    static abstract class Mutation implements Callable<Integer> {
        @ParentCommand
        protected ExpenseCommand parent;
        @Option(names = "--date", required = true, description = "Date: YYYY-MM-DD")
        protected LocalDate date;
        @Option(names = "--category", required = true)
        protected String category;
        @Option(names = "--amount", required = true)
        protected BigDecimal amount;
        @Option(names = "--note", defaultValue = "")
        protected String note;
    }

    @Command(name = "add", mixinStandardHelpOptions = true, description = "Add an expense.")
    static final class Add extends Mutation {
        @Override
        public Integer call() {
            Expense expense = parent.service.add(date, category, amount, note);
            parent.spec.commandLine().getOut().println("Added expense #" + expense.id());
            return 0;
        }
    }

    @Command(name = "update", mixinStandardHelpOptions = true, description = "Replace all fields of an expense.")
    static final class Update extends Mutation {
        @Parameters(index = "0", description = "Expense ID")
        private long id;
        @Override
        public Integer call() {
            parent.service.update(id, date, category, amount, note);
            parent.spec.commandLine().getOut().println("Updated expense #" + id);
            return 0;
        }
    }

    @Command(name = "delete", mixinStandardHelpOptions = true, description = "Delete an expense by ID.")
    static final class Delete implements Callable<Integer> {
        @ParentCommand
        private ExpenseCommand parent;
        @Parameters(index = "0")
        private long id;
        @Override
        public Integer call() {
            parent.service.delete(id);
            parent.spec.commandLine().getOut().println("Deleted expense #" + id);
            return 0;
        }
    }

    @Command(name = "list", mixinStandardHelpOptions = true, description = "List expenses in date and ID order.")
    static final class ListExpenses implements Callable<Integer> {
        @ParentCommand
        private ExpenseCommand parent;
        @Option(names = "--month", description = "Month: YYYY-MM")
        private YearMonth month;
        @Option(names = "--category")
        private String category;
        @Option(names = "--from", description = "Inclusive start date: YYYY-MM-DD")
        private LocalDate from;
        @Option(names = "--to", description = "Inclusive end date: YYYY-MM-DD")
        private LocalDate to;
        @Override
        public Integer call() {
            var out = parent.spec.commandLine().getOut();
            out.println("ID\tDATE\tCATEGORY\tAMOUNT (CNY)\tNOTE");
            for (Expense expense : parent.service.list(month, category, from, to)) {
                out.printf("%d\t%s\t%s\t%s\t%s%n", expense.id(), expense.date(),
                        expense.category(), expense.amount().toPlainString(), expense.note());
            }
            return 0;
        }
    }

    @Command(name = "export", mixinStandardHelpOptions = true, description = "Export CSV to standard output.")
    static final class Export implements Callable<Integer> {
        @ParentCommand
        private ExpenseCommand parent;
        @Option(names = "--month", description = "Month: YYYY-MM")
        private YearMonth month;
        @Option(names = "--category")
        private String category;
        @Option(names = "--from", description = "Inclusive start date: YYYY-MM-DD")
        private LocalDate from;
        @Option(names = "--to", description = "Inclusive end date: YYYY-MM-DD")
        private LocalDate to;
        @Override
        public Integer call() {
            CsvExporter.write(parent.service.list(month, category, from, to), parent.spec.commandLine().getOut());
            return parent.spec.commandLine().getOut().checkError() ? 1 : 0;
        }
    }

    @Command(name = "categories", mixinStandardHelpOptions = true, description = "List category counts and totals.")
    static final class Categories implements Callable<Integer> {
        @ParentCommand
        private ExpenseCommand parent;
        @Option(names = "--month", description = "Optional month: YYYY-MM")
        private YearMonth month;
        @Override
        public Integer call() {
            var categories = parent.service.categories(month);
            var out = parent.spec.commandLine().getOut();
            out.println("CATEGORY\tCOUNT\tTOTAL (CNY)");
            categories.forEach((name, total) ->
                    out.printf("%s\t%d\t%s%n", name, total.count(), total.total().toPlainString()));
            out.println("CATEGORIES " + categories.size());
            return 0;
        }
    }

    @Command(name = "summary", mixinStandardHelpOptions = true, description = "Show monthly category and daily totals.")
    static final class Summary implements Callable<Integer> {
        @ParentCommand
        private ExpenseCommand parent;
        @Option(names = "--month", required = true)
        private YearMonth month;
        @Override
        public Integer call() {
            ExpenseService.Summary summary = parent.service.summarize(month);
            var out = parent.spec.commandLine().getOut();
            out.printf("MONTH %s | COUNT %d | TOTAL %s CNY%n", month, summary.count(), summary.total());
            out.println("BY CATEGORY");
            summary.byCategory().entrySet().stream().sorted(Map.Entry.comparingByKey())
                    .forEach(entry -> out.println(entry.getKey() + "\t" + entry.getValue()));
            out.println("BY DATE");
            summary.byDate().forEach((date, total) -> out.println(date + "\t" + total));
            return 0;
        }
    }
    @Command(name = "budget", mixinStandardHelpOptions = true, description = "Compare monthly expenses with a supplied budget.")
    static final class Budget implements Callable<Integer> {
        @ParentCommand
        private ExpenseCommand parent;
        @Option(names = "--month", required = true, description = "Month: YYYY-MM")
        private YearMonth month;
        @Option(names = "--limit", required = true, description = "Positive budget amount in CNY")
        private BigDecimal limit;
        @Override
        public Integer call() {
            var result = parent.service.budget(month, limit);
            var out = parent.spec.commandLine().getOut();
            out.printf("MONTH %s | BUDGET %s | SPENT %s | REMAINING %s CNY%n", month,
                    result.limit().toPlainString(), result.spent().toPlainString(), result.remaining().toPlainString());
            out.println("STATUS " + result.status());
            return 0;
        }
    }

}
