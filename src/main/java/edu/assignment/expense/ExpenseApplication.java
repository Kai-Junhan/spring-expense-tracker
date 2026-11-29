package edu.assignment.expense;

import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
public class ExpenseApplication {
    @Bean
    ExpenseRepository expenseRepository(@Value("${expense.data-dir:./data}") String directory) {
        return new JdbcExpenseRepository(Path.of(directory));
    }

    @Bean
    ExpenseService expenseService(ExpenseRepository repository) {
        return new ExpenseService(repository);
    }

    public static int run(String[] args) {
        SpringApplication application = new SpringApplication(ExpenseApplication.class);
        application.setLogStartupInfo(false);
        application.setRegisterShutdownHook(false);
        try (ConfigurableApplicationContext context = application.run()) {
            return ExpenseCommand.create(context.getBean(ExpenseService.class)).execute(args);
        } catch (RuntimeException exception) {
            System.err.println("Error: application startup failed; check EXPENSE_DATA_DIR and database access.");
            return 1;
        }
    }

    public static void main(String[] args) {
        System.exit(run(args));
    }
}
