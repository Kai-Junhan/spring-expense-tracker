# Spring Expense Tracker

个人作业：基于 Spring Boot 的分类记账命令行工具。单一币种 CNY，支持新增、替换修改、删除、按月和分类查询、月度分类与每日汇总。数据保存在本地 H2 文件数据库。没有 Web 服务，也不需要安装数据库服务器。

## 环境和构建

需要 JDK 17 或更高版本，首次构建需要网络。开发和验证使用 Java 21，以 Java 17 为编译目标。依赖版本通过显式版本、Spring BOM 和 gradle.lockfile 固定。

Windows PowerShell：

```powershell
.\gradlew.bat clean build
java -jar build/libs/expense-tracker-1.0.0.jar --help
```

Linux/macOS：

```sh
./gradlew clean build
java -jar build/libs/expense-tracker-1.0.0.jar --help
```

Windows 下 `gradle.properties` 的 `file.encoding=COMPAT` 用于让 Gradle 参数文件与系统原生编码一致，避免中文路径下测试类加载失败；源码仍明确按 UTF-8 编译。

`build` 自动执行 JUnit 测试、Checkstyle、JaCoCo 报告与 80% 行覆盖率门禁。首次运行 Wrapper 会校验 Gradle 发行包的 SHA256。Gradle 依赖锁文件应提交；依赖更新必须明确执行 `./gradlew build --write-locks` 并审查锁文件差异。

## 使用示例

```sh
java -jar build/libs/expense-tracker-1.0.0.jar add --date 2026-11-29 --category food --amount 12.50 --note "lunch"
java -jar build/libs/expense-tracker-1.0.0.jar list --month 2026-11 --category food
java -jar build/libs/expense-tracker-1.0.0.jar update 1 --date 2026-11-29 --category food --amount 15.00 --note "updated lunch"
java -jar build/libs/expense-tracker-1.0.0.jar summary --month 2026-11
java -jar build/libs/expense-tracker-1.0.0.jar delete 1
```

`update` 是完整替换，必须提供日期、分类和金额，未传 note 时清空备注。每个子命令都支持 `--help`。

默认数据位置为当前工作目录下的 `data/expenses.mv.db`。若经常切换目录，请设置固定的绝对路径：

```powershell
$env:EXPENSE_DATA_DIR = 'D:\expense-data'
java -jar build/libs/expense-tracker-1.0.0.jar list
```

也可使用 JVM 属性（必须写在 `-jar` 之前）：

```sh
java -Dexpense.data-dir=/absolute/path/expense-data -jar build/libs/expense-tracker-1.0.0.jar list
```

金额范围 0.01～9999999999.99；不接受需要四舍五入的金额；分类去除首尾空格并统一小写，长度 1～40；备注最多 200 字符；分类和备注不接受控制字符。日期必须是有效的 ISO 日期。退出码：成功 0；存储或启动失败 1；参数、业务校验或不存在的 ID 为 2。

## 架构及数据结构

`ExpenseApplication` 用 Spring 容器创建并注入 repository 和 service，启动命令后自动关闭上下文。`ExpenseCommand` 处理 picocli 参数和输出；`ExpenseService` 实现校验、筛选和统计；`Expense` 是不可变的领域记录；`JdbcExpenseRepository` 使用参数化 SQL、自动生成的 ID 和单条语句事务实现持久化。

月度统计中 HashMap 按分类累加金额，平均插入/查询 O(1)；TreeMap 按 LocalDate 累加每日金额，插入 O(log d)，输出天然按日期排序。HashMap 在展示前另按分类名排序，确保输出稳定。金额全程使用 BigDecimal。

取舍：为小规模个人 CLI 优先采用易验证的全量读取，再在 service 过滤；记录量增长时应改为 SQL 查询条件与索引。H2 文件模式适合本地单用户，不支持多个独立 CLI 进程同时写入；数据库被占用时返回失败，不宣称多用户并发服务。JAR 启动需要 Spring 上下文，启动开销高于纯 Java CLI，此设计以统一组件管理和可测试性为优先。

## 测试和分析

报告位置：

- `build/reports/tests/test/index.html`：JUnit 结果。
- `build/reports/jacoco/test/html/index.html`：覆盖率。
- `build/reports/checkstyle/main.html`、`test.html`：静态规则检查。
- `docs/VERIFICATION.md`：本次实际验证记录。

Checkstyle 是可重复执行的静态分析；当前规则覆盖未使用/通配符导入、空语句、equals/hashCode、非法捕获、必要大括号等，没有 suppression。它不能证明不存在逻辑漏洞，业务正确性由测试及实际 JAR 验证支持。

## 仓库和提交流程

见 `docs/BRANCHING.md`、`docs/PROJECT_LOG.md` 和 `docs/SUBMISSION_CHECKLIST.md`。CI 配置位于 `.github/workflows/ci.yml`，只有推送到 GitHub 并实际运行后，才可以声称远程 CI 已通过。不能把本地构建通过写成 GitHub 流水线通过。

报告源文件 `docs/REPORT.md`，对应 PDF 位于 `output/pdf/individual-report.pdf`。报告中的未完成事项必须在提交前实际补齐。

## 工具链反思及 AI 使用披露

本次初始实现、测试、构建脚本和文档由 Codex 辅助生成并在本地验证。学生需要审阅、修改、理解实现及演示内容，提交时保留 AI 使用披露，不应声称完全独立手写。工具链使金额边界、日期解析及持久化重开成为自动检查，使规范错误和覆盖率不足能够直接使构建失败；这些自动结果不能替代真实 PR 和持续更新的过程记录。

## 参考资料

- Spring Boot 文档：https://docs.spring.io/spring-boot/4.0/
- Gradle 用户手册：https://docs.gradle.org/9.2.1/userguide/userguide.html
- picocli 手册：https://picocli.info/
- H2 文档：https://h2database.com/html/main.html
- JUnit 6 用户手册：https://docs.junit.org/6.0.1/user-guide/
- JaCoCo 文档：https://www.jacoco.org/jacoco/trunk/doc/
- Checkstyle 文档：https://checkstyle.org/

## CSV 导出

`export --month 2026-11 --category food` 输出含表头的 CSV，可使用终端重定向保存。月份与分类均可省略。文本字段按 CSV 规则处理逗号和双引号；以 =、+、-、@ 开头的文本增加单引号前缀，避免在电子表格中解释为公式。该导出面向人工查看，不提供无损回导功能。

## 日期范围查询

`list --from 2026-11-01 --to 2026-11-30` 按包含边界的日期范围查询。export 支持同样的选项，可与月份及分类取交集，单独省略任一边界表示不限制该端。起始日期晚于结束日期时返回退出码 2，数据保持不变。

## 分类汇总

`categories` 按分类名称排序列出所有已使用分类、记录数和累计金额。`categories --month 2026-11` 只统计指定月份。分类名称沿用输入时的小写归一化规则，空集合明确显示 CATEGORIES 0。

## 月度预算检查

`budget --month 2026-11 --limit 1000.00` 比较当月支出与给定预算，输出预算、实际支出、剩余额度及 WITHIN、AT_LIMIT 或 OVER 状态。预算参数仅用于本次计算，不保存预算设置，超支属于正常计算结果，退出码为 0。金额校验与支出金额规则一致。
