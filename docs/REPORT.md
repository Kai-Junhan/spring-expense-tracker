# Spring Expense Tracker

Software Development Tools 2026–2027 | Individual Assignment Report

Student: Junhan Kai (开俊涵) | Student ID: 202583930010

Class: Software Engineering, Class 01 (软件工程01班)

Report date: 29 November 2026 | Assessment release: v1.0.1

## 1 Project Overview

Spring Expense Tracker is a persistent command-line application for personal expense management. It supports record maintenance, combined filters, monthly totals, category summaries, CSV export and budget comparisons. The application uses Java and Spring Boot, with an H2 file database for local storage. Its scope is a single user working in one currency, CNY.

The project combines a layered design with dependency locking, automated tests, coverage checks, static analysis and feature pull requests. Separating command parsing, business rules and database access makes each responsibility easier to test and explain.

## 2 Features and Validation Rules

- add creates an expense with a date, category, amount and optional note, returning a database-generated identifier.
- update replaces all fields of an existing expense. Omitting the note clears its previous value.
- delete removes a record by identifier and reports an error if it does not exist.
- list sorts records by date and identifier. Month, category, inclusive start date and inclusive end date filters can be combined.
- summary reports the monthly record count, total amount, category totals and daily totals.
- export writes filtered records as CSV, escaping commas, quotation marks and spreadsheet formula prefixes.
- categories reports category names, record counts and totals in name order, optionally restricted to one month.
- budget compares monthly spending with a supplied limit and reports the remaining amount and a WITHIN, AT_LIMIT or OVER status.
- help and version provide command guidance and the application version.

Dates use YYYY-MM-DD and months use YYYY-MM. Monetary values use BigDecimal and must be between 0.01 and 9999999999.99. Values requiring rounding to two decimal places are rejected. Categories are stripped of surrounding whitespace, converted to lower case and limited to 1–40 printable characters. Notes are limited to 200 characters. Control characters are rejected to preserve readable terminal output.

Filters are intersected; either date boundary may be omitted, but reversed ranges are invalid. Budget settings are not persisted, and overspending is a valid result. CSV text starting with =, +, - or @ receives an apostrophe prefix for spreadsheet viewing; lossless re-import is not supported.

Exit codes are 0 for success, 1 for storage or startup failure, and 2 for argument or business validation failure. Invalid mutations leave existing records unchanged. Database failures are reported explicitly rather than being presented as successful operations.

## 3 Architecture and Persistence

ExpenseApplication starts a non-web Spring Boot context, registers repository and service beans, connects them through constructor injection and closes the context after command execution. Spring therefore manages dependency assembly and component lifecycle without introducing an HTTP server.

ExpenseCommand uses picocli to define subcommands, required arguments, type conversion, help and error handling. It delegates operations to ExpenseService, which implements filtering, aggregation and budget comparison. Expense is an immutable record whose constructor enforces domain constraints. CsvExporter handles CSV representation separately from the business rules.

JdbcExpenseRepository implements the repository interface and manages schema creation, parameterized SQL, generated identifiers and storage exception translation. JDBC connections and result sets are closed using try-with-resources. Separating the repository contract from its implementation permits fault substitution in tests and leaves room for another persistence implementation.

The default database file is data/expenses.mv.db relative to the working directory. EXPENSE_DATA_DIR or the JVM property expense.data-dir can select a fixed location. Semicolons are rejected in database directory paths to prevent path content from becoming H2 connection options. Database files, build outputs and local verification data are excluded from Git.

## 4 Data Structures and Monetary Accuracy

HashMap accumulates monthly category amounts. Aggregation over n selected expenses takes O(n) time on average and O(c) space, where c is the number of categories. Category keys are sorted before presentation so that output does not depend on hash iteration order.

TreeMap uses LocalDate keys to accumulate daily totals in chronological order. This requires O(n log d) aggregation time and O(d) space for d distinct dates. The categories command also uses TreeMap, keyed by category name, to maintain sorted counts and totals in O(n log c) time. Returned summary collections are immutable, preventing callers from changing the calculated results.

BigDecimal preserves exact decimal arithmetic: expenses of 0.10 and 0.20 produce a category total of 0.30. Budget balances use exact subtraction. Tests cover spending below, equal to and above the limit, including a negative remaining balance.

The current repository loads all records before the service applies filters. Its read cost therefore grows with the complete history, not just the selected month. Moving filtering into SQL and adding date and category indexes would be appropriate for larger datasets. The current approach keeps the implementation clear for the intended local application.

## 5 Build and Toolchain Decisions

The project targets Java 17 and uses Spring Boot 4.0.0, Gradle Wrapper 9.2.1, picocli 4.7.7, H2 2.4.240, JUnit 6.0.1, JaCoCo 0.8.14 and Checkstyle 10.21.4. The Spring dependency platform and gradle.lockfile pin resolved dependencies. Wrapper scripts, the Wrapper JAR and the Gradle distribution SHA256 are committed for reproducible builds.

The build runs tests, static analysis and a minimum 80% line-coverage gate. JaCoCo generates HTML and XML reports. Checkstyle checks rules including unused or wildcard imports, empty statements, required braces and exception handling. No suppression configuration is used. These checks make violations affect the build result instead of relying on manual inspection alone.

On Windows, run gradlew.bat clean build; on Linux, run bash ./gradlew clean build. Start the executable with java -jar build/libs/expense-tracker-1.0.0.jar. The application binary remains version 1.0.0; assessment release v1.0.1 revises the report and associated delivery documentation.

A Windows build initially failed to load test classes from a Chinese workspace path. Setting the Gradle JVM to file.encoding=COMPAT aligned argument-file encoding with the system encoding, while Java source compilation remained explicitly UTF-8. The complete build then succeeded in the original workspace. The diagnosis and verification are recorded in docs/VERIFICATION.md.

## 6 Verification Results

Local verification used Windows and Oracle JDK 21.0.8 with Java 17 as the compilation target. GitHub Actions checked out the remote repository on Ubuntu and ran the build and executable scenarios using Temurin Java 17.

JUnit executed 51 tests with zero failures, errors or skipped tests. Coverage included domain constraints, database reopening, command parsing, failure paths, combined filters, CSV escaping, category aggregation and budget boundaries. JaCoCo reported 209/221 covered lines (94.57%) and 85/88 covered branches (96.59%). Checkstyle reported zero findings, and the 80% line-coverage gate passed.

The packaged JAR passed 41 actual command scenarios. Every command launched a separate JVM against an isolated file database. Checks covered persistence across processes, CRUD operations, unchanged state after invalid mutations, date boundaries, category filters, CSV fields and Chinese text, empty months and budget outcomes.

For example, adding 0.10, 0.20 and 3.00 produced a November total of 3.30. Updating the first expense to 1.10 changed the total to 4.30; deleting it left 3.20. A limit of 3.20 produced AT_LIMIT, a limit of 5.00 left 1.80, and a limit of 2.00 left -1.20. December expenses were excluded from November totals.

verification/cli-results.json records commands, standard output, standard error, expected and actual exit codes, and the JAR SHA256. The delivery archive includes this evidence and the test, coverage and analysis reports. These results describe the executed scenarios; coverage is not proof that every possible input combination has been checked. The documentation revision preserves the verified application binary and its recorded hash.

## 7 Git Workflow and Continuous Integration

The initial implementation was published as a baseline. Four subsequent features were developed on separate branches from main, tested and merged through real pull requests. Normal merge commits preserve the feature boundaries.

- PR #1: filtered CSV export and safe text escaping. https://github.com/Kai-Junhan/spring-expense-tracker/pull/1
- PR #2: inclusive date-range filters. https://github.com/Kai-Junhan/spring-expense-tracker/pull/2
- PR #3: category counts and monetary totals. https://github.com/Kai-Junhan/spring-expense-tracker/pull/3
- PR #4: monthly budget comparisons and packaged CLI checks. https://github.com/Kai-Junhan/spring-expense-tracker/pull/4

.github/workflows/ci.yml runs a clean build, JUnit, JaCoCo verification, Checkstyle and executable scenarios on push and pull_request events. Reports and the executable JAR are uploaded as workflow artifacts. The actual PR head and successful checks were verified before each merge. This is an individual development workflow; it does not claim independent reviewer approval.

The branching model is documented in docs/BRANCHING.md, development decisions in docs/PROJECT_LOG.md and verification evidence in docs/VERIFICATION.md. The project record begins on 29 November 2026 and documents the work performed on that date; it does not provide evidence for earlier weekly activity.

Workflow runs: https://github.com/Kai-Junhan/spring-expense-tracker/actions

## 8 Reflection and Limitations

Integrating tests, static analysis and coverage requirements into the build made monetary boundaries and invalid input behavior repeatable checks. Running the packaged application in separate processes extended verification to dependency assembly, command execution and database reopening. Pull requests retained focused changes and their remote checks, making the implementation history easier to inspect.

Spring adds startup overhead to each CLI invocation. H2 file mode is intended for local use rather than simultaneous writes from independent CLI processes. Loading the complete expense history is unsuitable for large datasets. Future work could move filters into SQL, measure startup performance and add persistent budget settings where there is a demonstrated need.

Laboratory-machine acceptance and the ten-minute live demonstration remain to be performed. Remote Java 17 verification does not replace that requirement. The repository includes a demonstration outline covering a live build, test and analysis reports, representative commands, design decisions and questions.

## 9 Repository and Assessment Release

Repository: https://github.com/Kai-Junhan/spring-expense-tracker

Final assessment tag: v1.0.1

Release: https://github.com/Kai-Junhan/spring-expense-tracker/releases/tag/v1.0.1

Release v1.0.1 contains the English PDF report, executable JAR, source archive and verification package. The source at this tag is the assessment baseline. Application functionality and binary version remain 1.0.0. The earlier v1.0.0 release is retained as the previous submission package.

The English Markdown source is docs/REPORT.md. docs/REPORT.zh-CN.md preserves the previous Chinese report for reference. The release archive includes the Markdown source used to generate this PDF. Attachment checksums are supplied separately.

## 10 AI Use and References

OpenAI Codex assisted with code, tests, build configuration and technical documentation, including preparation of this English report. Test and analysis figures come from actual execution records. The student is responsible for reviewing the implementation and explaining it during assessment.

- Software Development Tools: Continuous Assessment Brief, 2026–2027. Course assignment specification.
- Spring Boot reference: https://docs.spring.io/spring-boot/4.0/
- Gradle user manual: https://docs.gradle.org/9.2.1/userguide/userguide.html
- picocli manual: https://picocli.info/
- H2 documentation: https://h2database.com/html/main.html
- JUnit user guide: https://docs.junit.org/6.0.1/user-guide/
- JaCoCo documentation: https://www.jacoco.org/jacoco/trunk/doc/
- Checkstyle documentation: https://checkstyle.org/
