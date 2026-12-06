# 项目记录

## 2026-11-29：基线

- 建立 Spring Boot 命令行记账项目，采用 Java 17 目标、picocli、H2 文件数据库与 BigDecimal。
- 实现支出增删改查和月度统计，使用 HashMap 与 TreeMap 聚合数据。
- 配置 Gradle Wrapper、依赖锁定、JUnit、JaCoCo 和 Checkstyle；初始 34 项测试及 19 个 JAR 场景通过。
- 修复 Windows 中文路径下 Gradle 参数文件编码问题；完成本地干净克隆验证。
- 发布仓库 https://github.com/Kai-Junhan/spring-expense-tracker，远程 Java 17 基线构建通过。

## 2026-11-29：功能迭代

- PR #1 在 feature/csv-export 增加 CSV 导出、文本引号及公式前缀处理，增加 3 项测试，检查通过后合并。
- PR #2 从合并后的 main 创建 feature/date-range-filter，增加包含边界和单端日期筛选，增加 4 项测试，检查通过后合并。
- PR #3 从 main 创建 feature/category-summary，增加有序分类计数与金额合计，增加 5 项测试，检查通过后合并。
- PR #4 从 main 创建 feature/monthly-budget，增加预算余额与状态，增加 5 项测试，将打包 CLI 场景接入远程流水线，检查通过后合并。

## 2026-11-29：交付验证

- 最终本地构建通过：51 项测试，行覆盖率 209/221（94.57%），分支覆盖率 85/88（96.59%），Checkstyle 0 项问题。
- 打包程序 41 项场景通过，原始输出绑定 JAR SHA256。
- 汇总报告、演示提纲、远程 PR 和 CI 记录；版本名称 v1.0.0。
- 开发过程使用 Codex 辅助，披露保留于 README 与报告。
- 当前记录起于本次工作日期；实验室验收及现场演示待执行。

## 2026-11-29: English report revision

- Prepared docs/REPORT.md as the formal English submission; retained the previous Chinese report as docs/REPORT.zh-CN.md.
- Updated PDF typography for English text and preserved the original student name and class.
- Assessment release v1.0.1 records this documentation revision. Application code and the verified 1.0.0 binary are unchanged.

## 2026-12-06：Kotlin 迁移

- 对照个人作业要求检查 v1.0.1，确认其实现是 Java；保留原发布作为迁移前基线。
- 使用 feature/kotlin-migration 迁移应用及测试，保留 Spring Boot、picocli、H2 版本及表结构；使用 Kotlin 数据类、空安全类型、枚举和 use 管理数据和资源。
- 选用与 Spring Boot 4.0.0 依赖平台一致的 Kotlin 2.2.21，保持 JVM 17，以 ktlint 和编译器警告门禁取代 Checkstyle。
- 增加旧版数据库兼容性检查，比较两个可执行 JAR 的读写和查询行为。实测结果见 docs/VERIFICATION.md。
