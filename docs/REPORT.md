# Spring Expense Tracker

Software Development Tools 2026–2027 | Individual Assignment Report

Student: Junhan Kai (开俊涵) | Student ID: 202583930010

Class: Software Engineering, Class 01 (软件工程01班)

Report date: 6 December 2026 | Assessment release: v1.1.0

## 1 Project Overview

Spring Expense Tracker is a Kotlin/JVM command-line application for recording and reviewing personal expenses in CNY. It stores data in an H2 file database without a web service or a separately installed database server.

The assessment release migrates the previous Java implementation and its tests to Kotlin. It retains the command interface and H2 schema, so moving to Kotlin does not require users to convert their data. The Java release is retained as a historical baseline, not presented as the Kotlin submission.

## 2 Features and Validation

- add, update and delete create, replace and remove records by ID. An update without a note clears the old note.
- list and export combine optional month, category and inclusive date filters. A missing boundary leaves that end open.
- summary reports count, total, category totals and daily totals. categories reports sorted category counts and totals for one month or all records.
- budget compares the month’s spending with a supplied limit and reports WITHIN, AT_LIMIT or OVER. It does not persist budget settings.
- --help explains each command; --version identifies the packaged application as expense 1.1.0.

Dates and months use ISO formats. Money must be between 0.01 and 9999999999.99 and is rejected if setting two decimal places would require rounding. Categories are trimmed, lowercased with a fixed locale and limited to 1–40 characters. Notes are limited to 200 characters. Both reject embedded control characters.

CSV quotes text, escapes quotes and prefixes spreadsheet formula-leading text with an apostrophe. It is intended for viewing, not lossless re-import. Exit codes are 0 for success, 1 for storage or startup failure, and 2 for malformed arguments or rejected operations. Invalid mutations leave stored records unchanged.

## 3 Architecture and Kotlin Design

The Kotlin main function starts and closes a non-web Spring Boot context and returns the command exit code. Spring wires the repository and service through explicit bean functions. Proxying is disabled because the bean functions do not call one another directly; this works with Kotlin’s final classes without an all-open compiler plugin.

ExpenseCommand uses picocli annotations and date converters. List and export share their filter options, preventing the two commands from drifting apart. ExpenseService handles validation and aggregation. Expense is an immutable Kotlin data class with a validating factory. An enum limits budget results to the three defined states.

JdbcExpenseRepository uses parameterized SQL and generated IDs. Kotlin’s use function closes connections, statements and result sets, and SQL exceptions become storage errors. The migration preserves the H2 version, file name and schema. Compatibility was tested on a disposable database shared by the two versions.

## 4 Data Structures and Monetary Accuracy

HashMap accumulates monthly amounts by category. For n matching records and c categories, this takes O(n) average aggregation time and O(c) space. Categories are sorted separately for display, so output does not depend on hash iteration order.

TreeMap accumulates amounts by LocalDate, giving chronological output in O(n log d) time and O(d) space for d distinct dates. The categories command also uses TreeMap for sorted counts and subtotals. Summary maps are exposed as unmodifiable views of method-local data.

BigDecimal keeps 0.10 + 0.20 equal to 0.30 and makes exact budget comparisons possible. The main scalability trade-off comes earlier: the repository currently reads the complete history before applying filters in the service. SQL filters and indexes would reduce that cost for larger histories.

## 5 Build and Toolchain

The project uses Kotlin 2.2.21 and targets JVM 17. Gradle 9.2.1 is provided by a committed wrapper with a distribution SHA-256. Explicit versions, the Spring Boot 4.0.0 dependency platform and the Gradle lockfile pin dependencies. Other principal dependencies are picocli 4.7.7, H2 2.4.240, JUnit 6.0.1, JaCoCo 0.8.14 and ktlint 1.8.0.

The build runs JUnit, generates JaCoCo HTML and XML reports, enforces 80% line coverage and checks application and test sources with ktlint. Kotlin compiler warnings fail compilation. There are no rule suppressions. These checks do not substitute for tests of program behaviour.

On Windows use gradlew.bat clean build; on Linux use ./gradlew clean build. Run the result with java -jar build/libs/expense-tracker-1.1.0.jar --help. A fresh build requires JDK 17 or later and access to the dependency repositories.

## 6 Verification Results

The local Windows build compiled both Kotlin source sets. JUnit ran 51 cases with no failures, errors or skips. JaCoCo reported 260/263 (98.86%) line coverage and 114/117 (97.44%) branch coverage; the 80% line gate passed. ktlint reported zero findings.

The packaged Kotlin JAR passed 41 scenarios in fresh JVMs using an isolated H2 database. These checks covered CRUD, persistence across processes, date bounds, CSV with Chinese text, invalid mutations and all budget statuses. Adding 0.10, 0.20 and 3.00 gave 3.30 for November. An update raised it to 4.30 and a deletion left 3.20; a budget of 3.20 was exactly met.

The migration check ran 21 commands. The Java and Kotlin JARs gave identical list, summary, categories, CSV and budget query output on the same data. Kotlin read records written by Java, and Java read a record written by Kotlin. No personal database was used.

The verification package contains commands, process output, exit codes and JAR hashes. The Actions page provides Linux/Temurin 17 evidence. Laboratory-machine acceptance and the live demonstration are separate requirements, not claimed here.

## 7 Git Workflow

Four features were originally developed on separate branches and merged through pull requests. Their functionality is retained in the Kotlin version.

- PR #1: CSV export. https://github.com/Kai-Junhan/spring-expense-tracker/pull/1
- PR #2: inclusive date filters. https://github.com/Kai-Junhan/spring-expense-tracker/pull/2
- PR #3: category counts and totals. https://github.com/Kai-Junhan/spring-expense-tracker/pull/3
- PR #4: monthly budget and packaged CLI checks. https://github.com/Kai-Junhan/spring-expense-tracker/pull/4

The Kotlin migration was developed on its own feature branch without rewriting earlier commits. GitHub Actions runs the build and packaged CLI checks on Ubuntu with Temurin 17. The repository records the branching policy and decisions; it does not claim independent reviewer approval.

Workflow runs: https://github.com/Kai-Junhan/spring-expense-tracker/actions

## 8 Reflection and Limitations

Keeping the command fixtures and database schema stable separated a language migration from a change in behaviour. In-process tests check invalid arguments and domain results; packaged-process checks also exercise dependency assembly, file reopening and process exit codes. Integrating both checks into the release workflow makes them repeatable.

Spring starts on each command and has more startup overhead than a small CLI without a container. H2 file mode is intended for one local user, not simultaneous independent writers. The project record starts on 29 November 2026 and does not document earlier weeks. In the demonstration, the build, an example invalid input and a successful query can show how the checks relate to the program.

## 9 Repository and Assessment Release

Repository: https://github.com/Kai-Junhan/spring-expense-tracker

Final assessment tag: v1.1.0

Release: https://github.com/Kai-Junhan/spring-expense-tracker/releases/tag/v1.1.0

The assessment tag identifies the Kotlin source and the Markdown report used to generate this PDF. The earlier v1.0.1 release remains a record of the Java version.

## 10 AI Use and References

OpenAI Codex assisted with code, tests, build configuration, the Kotlin migration and documentation. Results are based on execution evidence. The student is responsible for reviewing the implementation and explaining it during assessment.

- Software Development Tools: Continuous Assessment Brief, 2026–2027.
- Kotlin documentation: https://kotlinlang.org/docs/home.html
- Spring Boot reference: https://docs.spring.io/spring-boot/4.0/
- Gradle user manual: https://docs.gradle.org/9.2.1/userguide/userguide.html
- picocli manual: https://picocli.info/
- H2 documentation: https://h2database.com/html/main.html
- JUnit user guide: https://docs.junit.org/6.0.1/user-guide/
- JaCoCo documentation: https://www.jacoco.org/jacoco/trunk/doc/
- ktlint documentation: https://pinterest.github.io/ktlint/
