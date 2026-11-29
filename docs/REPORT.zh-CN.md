# Spring 分类记账管理系统个人作业报告

Software Development Tools 2026–2027 Individual Assignment

姓名：开俊涵

学号：202583930010

班级：软件工程01班

报告日期：2026 年 11 月 29 日

## 1 项目概述

本项目基于 Java 与 Spring Boot 实现个人支出记账命令行应用，支持记录维护、组合查询、月度统计、分类汇总、CSV 导出与预算比较。数据持久化于本地 H2 文件数据库，适用于单用户、单币种 CNY 的记账场景。

项目采用分层设计，通过 Spring 容器管理业务服务和持久化组件，并以构造器注入装配依赖。交付内容涵盖源码、可复现构建配置、测试与静态分析、版本管理记录、技术报告及可执行程序。

## 2 功能与输入约束

- add：新增日期、分类、金额及可选备注，返回数据库生成的唯一 ID。
- update：按 ID 完整替换记录；未提供备注时清空原备注。
- delete：按 ID 删除记录，目标不存在时返回明确错误。
- list：按日期和 ID 排序，支持月份、分类、包含边界的起止日期组合筛选。
- summary：按月输出记录数、总支出、分类总额与每日总额。
- export：按查询条件输出 CSV，处理逗号、双引号及电子表格公式前缀。
- categories：按名称顺序输出分类、记录数与累计金额，可限定月份。
- budget：以当月支出比较给定预算，输出预算、支出、余额和 WITHIN、AT_LIMIT、OVER 状态。
- help、version：提供主命令和子命令帮助以及应用版本。

日期格式为 YYYY-MM-DD，月份格式为 YYYY-MM。金额使用 BigDecimal，范围为 0.01 至 9999999999.99，精度最多两位小数，不进行隐式四舍五入。分类去除首尾空格并统一小写，长度为 1 至 40 个可打印字符；备注不超过 200 个字符，均拒绝控制字符。

起始日期晚于结束日期时拒绝查询。各筛选条件取交集，单独省略日期边界表示不限制该端。预算只参与本次计算，不保存为持久设置；超支是正常计算结果。CSV 面向电子表格查看，对以 =、+、-、@ 开头的文本增加单引号前缀，不提供无损回导。

退出码为：0 表示成功，1 表示存储或启动故障，2 表示参数或业务校验失败。非法输入不改变已有记录，存储异常不会被报告为成功。

## 3 架构与持久化

ExpenseApplication 创建无 Web 的 Spring Boot 上下文，注册仓库和服务 Bean；完成命令后关闭上下文。ExpenseCommand 使用 picocli 定义命令、参数、类型转换与错误处理，将业务操作交给 ExpenseService。

ExpenseService 实现组合筛选、统计和预算比较。Expense 为不可变 record，在构造时校验数据。JdbcExpenseRepository 实现仓库接口，负责建表、参数化 SQL、生成主键及异常转换；连接和结果集通过 try-with-resources 关闭。接口将业务规则与具体存储分离，便于故障测试和后续替换。

默认数据库路径为 data/expenses.mv.db，可通过 EXPENSE_DATA_DIR 或 JVM 属性 expense.data-dir 指定。目录禁止分号以防止路径被解释为 H2 连接选项。数据库文件、构建产物及本地验证数据通过 .gitignore 排除。

## 4 数据结构与算法

HashMap 用于月度分类金额聚合，平均每条记录累加为 O(1)，n 条记录的聚合为 O(n)，空间为 O(c)，c 为分类数；输出前按分类名排序以稳定结果。

TreeMap 以 LocalDate 为键累计每日支出，保证日期自然有序，聚合复杂度为 O(n log d)，空间为 O(d)，d 为不同日期数。分类汇总也使用 TreeMap，以分类名维护可重复的输出顺序，聚合复杂度为 O(n log c)。返回的统计集合不可修改，避免调用方破坏计算结果。

BigDecimal 保证金额的十进制精确计算，0.10 与 0.20 的统计结果为 0.30。预算差额采用精确减法，分别验证小于、等于及超过预算三种边界。

目前查询先读取全部记录再执行筛选，读取成本随总记录数增长。更大规模场景可将过滤下推至 SQL，并针对日期和分类建立索引。文件数据库和全量读取符合本次个人应用的规模。

## 5 构建与工具链

Java 编译目标为 17，采用 Spring Boot 4.0.0、Gradle Wrapper 9.2.1、picocli 4.7.7、H2 2.4.240、JUnit 6.0.1、JaCoCo 0.8.14 和 Checkstyle 10.21.4。依赖通过 BOM 与 gradle.lockfile 固定；Wrapper 脚本、JAR 及发行包 SHA256 校验配置随源码提交。

build 同时执行测试、静态分析及至少 80% 行覆盖率门禁，测试完成后生成覆盖率报告。Checkstyle 规则检查未使用或通配符导入、空语句、必要大括号、异常捕获等，无规则抑制配置。

Windows 使用 gradlew.bat clean build，Linux 使用 bash ./gradlew clean build。可执行程序由 java -jar build/libs/expense-tracker-1.0.0.jar 启动。Windows 中文路径下使用 Gradle JVM 参数 file.encoding=COMPAT，同时明确 Java 源码为 UTF-8，解决参数文件编码不一致引起的类加载失败。

## 6 实测结果

本地环境为 Windows、Oracle JDK 21.0.8；GitHub Actions 从远程检出后，在 Ubuntu 与 Temurin Java 17 上执行相同构建，并对打包 JAR 进行独立进程验证。

JUnit 共 51 项测试，失败 0、错误 0、跳过 0。测试覆盖领域约束、数据库重开、命令解析、错误路径、组合筛选、CSV 转义、分类汇总和预算边界。JaCoCo 行覆盖率为 209/221（94.57%），分支覆盖率为 85/88（96.59%），Checkstyle 问题数为 0。

对交付 JAR 执行 41 个实际命令场景，每次命令启动独立 JVM，共用隔离数据库。新增、修改和删除后验证月度汇总，非法写操作后核对数据保持不变；补充检查日期边界、分类筛选、CSV 字段及中文转义、空月份与预算状态。

关键结果：新增 0.10、0.20、3.00 后，11 月总额为 3.30；修改首笔为 1.10 后为 4.30；删除首笔后为 3.20。预算 3.20 时状态为 AT_LIMIT，预算 5.00 时余额为 1.80，预算 2.00 时余额为 -1.20。12 月支出未计入 11 月统计。

原始命令、标准输出、错误输出、实际及预期退出码保存在 verification/cli-results.json，并记录对应 JAR 的 SHA256。HTML 报告位于 build/reports，发布附件的交付包同时包含上述证据。覆盖率反映本次测试执行范围，不代表所有输入组合均已验证。

## 7 分支管理与持续集成

初始实现作为基线提交，随后从 main 开展四项实际增量开发，各自在独立功能分支完成测试，通过 GitHub PR 合并，保留正常合并提交。

- PR #1：CSV 导出与文本安全转义。https://github.com/Kai-Junhan/spring-expense-tracker/pull/1
- PR #2：包含边界的日期范围查询。https://github.com/Kai-Junhan/spring-expense-tracker/pull/2
- PR #3：分类记录数与金额汇总。https://github.com/Kai-Junhan/spring-expense-tracker/pull/3
- PR #4：月度预算比较及打包程序验证。https://github.com/Kai-Junhan/spring-expense-tracker/pull/4

.github/workflows/ci.yml 在 push 和 pull_request 上执行干净构建、JUnit、JaCoCo 门禁、Checkstyle 和打包 CLI 场景，保存验证报告与可执行 JAR。合并前核对 PR 的实际提交及远程检查结果。项目记录始于 2026 年 11 月 29 日，记录本次实际开发过程，不作为此前各周的过程证据。

分支策略见 docs/BRANCHING.md，开发记录见 docs/PROJECT_LOG.md，验证结果见 docs/VERIFICATION.md。持续集成运行列表：https://github.com/Kai-Junhan/spring-expense-tracker/actions

## 8 工具链反思与局限

将测试、静态分析与覆盖率要求接入 build 后，业务边界错误和规则违规能够直接使构建失败。打包程序的跨进程检查进一步验证依赖装配、实际命令行为与持久化重开，补充仅运行单元测试的局限。PR 保留各功能的变更边界与检查结果，使版本演进可追踪。

Spring 上下文增加每次 CLI 启动的开销；H2 文件模式不适合多进程并发写入；全量读取不适合大量历史数据。后续改进可围绕 SQL 过滤、启动性能和持久预算设置展开。

实验室机器的现场构建与十分钟演示尚待执行，Java 17 的远程检查不能替代实验室验收。演示提纲及复现命令已随仓库提供。

## 9 仓库与评估版本

GitHub 仓库：https://github.com/Kai-Junhan/spring-expense-tracker

最终 Git 标签：v1.0.0

Release：https://github.com/Kai-Junhan/spring-expense-tracker/releases/tag/v1.0.0

版本 1.0.0 提供可执行 JAR、PDF 报告和包含源码及验证报告的交付包。最终评估以该标签对应的源码为准。本地基线标签 v1.0.0-local 仅保留早期验证位置。

## 10 AI 使用披露与参考资料

本项目使用 OpenAI Codex 辅助实现代码、测试、构建配置和技术文档，测试结果来自实际执行记录。开发者负责审阅实现及现场讲解。

- Software Development Tools Continuous Assessment Brief 2026–2027，课程作业说明。
- Spring Boot 文档：https://docs.spring.io/spring-boot/4.0/
- Gradle 手册：https://docs.gradle.org/9.2.1/userguide/userguide.html
- picocli 手册：https://picocli.info/
- H2 文档：https://h2database.com/html/main.html
- JUnit 手册：https://docs.junit.org/6.0.1/user-guide/
- JaCoCo 文档：https://www.jacoco.org/jacoco/trunk/doc/
- Checkstyle 文档：https://checkstyle.org/
