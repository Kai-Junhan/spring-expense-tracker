package edu.assignment.expense

import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.SpringApplication
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.context.annotation.Bean
import java.nio.file.Path
import kotlin.system.exitProcess

@SpringBootApplication(proxyBeanMethods = false)
class ExpenseApplication {
    @Bean
    fun expenseRepository(
        @Value("\${expense.data-dir:./data}") directory: String,
    ): ExpenseRepository = JdbcExpenseRepository(Path.of(directory))

    @Bean
    fun expenseService(repository: ExpenseRepository): ExpenseService = ExpenseService(repository)

    companion object {
        fun run(args: Array<out String>): Int {
            val application = SpringApplication(ExpenseApplication::class.java)
            application.setLogStartupInfo(false)
            application.setRegisterShutdownHook(false)
            return try {
                application.run().use { context ->
                    ExpenseCommand.create(context.getBean(ExpenseService::class.java)).execute(*args)
                }
            } catch (_: RuntimeException) {
                System.err.println("Error: application startup failed; check EXPENSE_DATA_DIR and database access.")
                1
            }
        }
    }
}

fun main(args: Array<String>): Unit = exitProcess(ExpenseApplication.run(args))
