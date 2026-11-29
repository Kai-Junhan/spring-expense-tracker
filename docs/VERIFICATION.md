# Actual verification record

Date: 2026-11-29 (Asia/Shanghai).

## Environment

Windows, Oracle JDK 21.0.8, Java compilation target 17, Gradle Wrapper 9.2.1. Java 17 runtime / laboratory machine not tested.

## Successful build

Command: `./gradlew.bat --no-daemon clean build`, exit 0, actual workspace path contains Chinese characters. Set GRADLE_USER_HOME to an ASCII temporary cache directory. Gradle JVM uses `-Dfile.encoding=COMPAT`; source compiler explicitly uses UTF-8. Raw output: `verification/workspace-build.log`.

A local Git clean clone at initial commit 469a79c also ran `./gradlew.bat --no-daemon clean build --write-locks`, exit 0. Raw output: `verification/clean-build.log`. This was a local clone, not a remote GitHub clone; final build configuration was subsequently verified in the workspace.

## Test and analysis checks

JUnit: 34 tests; 0 failures, 0 errors, 0 skipped.
JaCoCo LINE: 154/166 = 92.77%; BRANCH: 52/54 = 96.30%. The configured 80% line coverage gate passed.
Checkstyle main: 0 findings; test: 0 findings. No suppressions.

## Packaged application check

Command: `python scripts/verify_cli.py`, exit 0, 19/19 scenarios passed. Each command uses a fresh JVM and the same new isolated database. Checks cover help, version, add, list, update, delete, category/month/date totals, empty month and invalid arguments with state unchanged.

JAR SHA256: `2a6861ad0fedfaf50bdbedab8dd881661e50b636aa9b1d81659121f7b9256aad`.

Raw commands, stdin, stdout, stderr, actual/expected exit codes: `verification/cli-results.json`. Test reports are under `build/reports/`; raw XML under `build/test-results/test/`.

## Failures investigated

An initial Chinese Gradle cache path caused GradleWorkerMain class loading failure. An English cache solved that worker problem, but Java test classes still failed to load from the Chinese build path. Moving only the build directory to another drive caused Gradle's 'other has different root' error. A clean clone in an ASCII path built successfully. Finally, using Java file.encoding=COMPAT for the Gradle JVM aligned argument-file encoding with Windows native encoding and allowed the original workspace to build successfully.

H2 launched inside the restricted sandbox reported read-only storage. Running the actual validation with normal approved filesystem permissions succeeded; no application workaround bypassing database integrity was added. The program reports a storage failure as exit 1, with optional JVM property expense.debug=true for troubleshooting.

## Unverified submission requirements

No remote GitHub repository/PR/CI/release evidence; no laboratory machine or Java 17 runtime validation; no earlier weekly records; student identity not provided. CI configuration exists but has not been run on GitHub. These cannot be marked complete from local results.
