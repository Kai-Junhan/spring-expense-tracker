# Project record

## 2026-11-29

- Inputs: CA.docx and teacher submission message. Student clarified Spring is required instead of Kotlin; this report records that clarification but does not claim written teacher confirmation of Java or framework version.
- Domain: expense tracking, selected because no assigned domain was provided.
- Decisions: Java 17 target, Spring Boot application context, picocli commands, H2 file persistence, decimal money, Gradle Wrapper, JUnit, JaCoCo and Checkstyle.
- Development uses AI assistance. No previous weeks, meetings, reviews or remote PRs have been fabricated. Student must review the code and be able to explain it in the live demonstration.
- Remote repository and four PRs remain outstanding until actually created and verified.

- Results: workspace Wrapper build exit 0; 34/34 tests; 92.77% line and 96.30% branch coverage; Checkstyle 0; 19/19 packaged CLI scenarios. Windows encoding issue resolved with Gradle JVM file.encoding=COMPAT. Local clean-clone check also passed.

## CSV export feature

- Published the initial repository to https://github.com/Kai-Junhan/spring-expense-tracker.
- Started feature/csv-export from main. Added month/category filtered CSV output, quoting and spreadsheet formula escaping, with command and export-format tests. This is new development after the baseline publication.

## Date range filtering feature

- CSV export merged through PR #1 after successful Java 17 push and PR builds.
- Started feature/date-range-filter from the merged main branch. Added inclusive and open-ended date ranges to list/export, intersecting existing filters. Tests cover cross-month, exact-day, reversed and malformed ranges.

## Category summary feature

- Date range filtering merged through PR #2 after successful Java 17 push and PR builds.
- Started feature/category-summary from main. Added sorted category counts and exact monetary totals across all history or one month, with normalized-name grouping, immutable results and empty-output tests.

## Monthly budget check feature

- Category summary merged through PR #3 after successful Java 17 push and PR builds.
- Started feature/monthly-budget from merged main. Added read-only monthly budget comparisons, exact decimal remaining amounts and explicit status. Tests cover empty months, exact limits, overspending, cross-month exclusion and invalid arguments.
