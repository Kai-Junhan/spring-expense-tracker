# v1.1.0 验证记录

## 构建、测试与分析

Windows、Oracle JDK 21.0.8，Kotlin 2.2.21，编译目标 JVM 17，Gradle 9.2.1。干净构建命令：gradlew.bat clean build --offline --no-daemon --console=plain（已缓存锁定依赖，构建退出码 0）。CI 另使用 Ubuntu 和 Temurin 17。

- JUnit：51 项全部通过，0 失败、0 错误、0 跳过。
- JaCoCo 行覆盖率：260/263 (98.86%)；分支覆盖率：114/117 (97.44%)。80% 行覆盖率门禁通过。
- ktlint：生产及测试源码均无问题，没有规则抑制。Kotlin 编译器警告视为错误。
- 结果路径：build/reports/tests/test/index.html、build/reports/jacoco/test/html/index.html、build/reports/ktlint/。

## 独立进程回归和 Java 版兼容性

- python scripts/verify_cli.py：41 个实际进程场景通过，覆盖 CRUD、跨进程持久化、筛选、CSV、分类、预算及非法输入。
- python scripts/verify_migration.py previous.jar kotlin.jar：21 条跨版本进程命令通过。两个版本在同一临时数据库上给出一致的列表、汇总、分类、CSV 和预算查询；新版读取旧版记录，旧版读取新版写入。
- Kotlin JAR SHA-256：82e6928c7adb47f5d645ed03606169e3471151521500d3ac4c21f7938c76f78c
- 旧版 Java JAR SHA-256：bf4dbb91f24b685b3679a612e315eb9047a635e571832cdae40aae592a5ebaa2
- 原始命令、标准输出、标准错误与退出状态在交付包的 cli-results.json 和 migration-results.json。

## GitHub 与验证边界

- 仓库：https://github.com/Kai-Junhan/spring-expense-tracker
- Actions：https://github.com/Kai-Junhan/spring-expense-tracker/actions
- Kotlin 评估发布：https://github.com/Kai-Junhan/spring-expense-tracker/releases/tag/v1.1.0
- PR #1–#4 是原功能的开发历史；迁移新增 PR，不改写旧标签。
- 实验室机器验收和十分钟现场演示仍需按课程要求完成。项目记录不包含 2026 年 11 月 29 日前的每周过程。
