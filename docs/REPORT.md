# Spring 分类记账管理系统个人作业报告

Software Development Tools 2026–2027 Individual Assignment

报告日期：2026 年 11 月 29 日。当前状态：本地实现与验证报告，远程提交材料尚未齐全。学生姓名、学号及班级尚未提供，提交前需补齐。

## 1 项目目标与要求来源

本项目实现一个使用 Spring Boot 的个人记账命令行程序，围绕分类支出管理和月度统计组织业务。原始课程说明 CA.docx 要求 Kotlin；学生在本次任务中补充“不要 Kotlin，老师要求 Spring”，因此本实现选择 Java，使用 Spring 容器管理业务与持久化组件。当前没有独立取得老师对 Java 及版本的书面确认。具体领域未提供，暂按自选的分类记账实现。

应用以命令行运行，数据保存在本地文件数据库。项目重点是可复现构建、参数及业务校验、自动化测试、静态分析和清晰的工具链证据。它面向单用户、小规模 CNY 支出管理，不处理多币种、收入、网络接口或多人并发写入。

## 2 实现功能与验收范围

- add 新增：日期、分类和金额必填，备注可选；返回数据库生成的唯一 ID。
- list 查询：按日期和 ID 排序，可按月份、分类筛选；无数据时仍输出表头。
- update 修改：按 ID 完整替换字段，必填日期、分类和金额，未传备注时清空备注。
- delete 删除：只删除指定 ID；ID 不存在时返回明确错误。
- summary 月度统计：显示记录数、总额、分类总额和按日期排序的每日总额；空月份总额为 0.00。
- help 和 version：主命令、子命令帮助及应用版本。

输入日期采用 ISO YYYY-MM-DD，月份采用 YYYY-MM。金额使用 BigDecimal，范围 0.01 到 9999999999.99，拒绝需要四舍五入才能变成两位小数的金额。分类去首尾空格、统一小写，限制为 1 到 40 个可打印字符；备注最多 200 个字符；控制字符不允许进入分类和备注，防止破坏终端表格。

退出码约定：成功为 0；存储或启动故障为 1；参数解析、业务校验和不存在的 ID 为 2。失败不会被输出为成功。SQL 使用参数绑定，单条写操作由数据库原子提交，连接和结果集使用 try-with-resources 关闭。

## 3 架构和 Spring 的作用

ExpenseApplication 启动无 Web 的 Spring Boot 上下文，通过 Bean 方法创建 ExpenseRepository 和 ExpenseService，并用构造注入将两者连接。完成命令后关闭上下文。因此 Spring 实际负责组件生命周期与依赖装配。

ExpenseCommand 使用 picocli 定义子命令、必填参数、类型转换和帮助信息，将操作交给业务服务。ExpenseService 负责 ID 规则、条件过滤、分类及每日统计。Expense 是不可变 record，在构造时保证数据有效。JdbcExpenseRepository 负责 H2 表结构初始化、参数化 SQL、生成 ID 及读写异常转换。接口将业务逻辑与具体存储实现分离，测试能够替换发生故障的存储。

默认数据库位于当前工作目录的 data/expenses.mv.db，可通过环境变量 EXPENSE_DATA_DIR 或 JVM 属性 expense.data-dir 指定固定路径。数据库目录禁止分号，避免将路径内容解释为 H2 连接选项。项目不把数据库文件和构建产物提交入源码仓库。

## 4 数据结构及算法选择

HashMap 按分类名累计 BigDecimal 金额，用于月度分类统计。对 n 条当月记录，哈希累加平均为 O(n)，分类条目空间为 O(c)。输出前按分类名称排序，避免哈希遍历顺序影响结果稳定性。

TreeMap 以 LocalDate 为键，累计同一天支出。插入每条记录为 O(log d)，每日结果天然按日期递增输出，能够直接支持演示中的时间顺序检查。空间为 O(d)。这两种结构参与核心功能，而非仅声明未使用的集合。

金额使用 BigDecimal 及明确的两位小数尺度，避免二进制浮点数表示 0.1 和 0.2 的误差。实际测试使用 food 的 0.10 与 0.20，验证分类总额恰好为 0.30。

目前先读取全部记录再筛选月份和分类，代码容易解释、易测试，但读取复杂度随总记录数增长。数据规模增大时，应把过滤移到 SQL 并建立日期和分类索引。H2 文件模式适合本地单用户，不将其描述为多进程并发服务。

## 5 构建与工具链决策

项目以 Java 17 为编译目标；本次实测运行环境为 Oracle JDK 21.0.8。使用 Spring Boot 4.0.0、Gradle Wrapper 9.2.1、picocli 4.7.7。实际依赖由 Spring BOM 与 gradle.lockfile 固定，包含 H2 2.4.240 与 JUnit 6.0.1。JaCoCo 0.8.14 生成覆盖率，Checkstyle 10.21.4 执行静态规则检查。

Wrapper 脚本与 JAR 均随源码保存，Gradle 发行包 SHA256 固定到 wrapper.properties。依赖锁文件固定解析后的传递依赖。build 任务运行测试与静态分析，并要求全项目行覆盖率至少 80%。覆盖率报告由测试完成后生成，可查看 HTML 和 XML。

静态规则覆盖未使用或通配符导入、空语句、equals/hashCode、必要大括号、非法异常捕获等。本项目没有使用 suppression；Checkstyle 不等同于完整缺陷分析，不能证明无逻辑错误。

Windows PowerShell 的构建和运行命令：

```powershell
.\gradlew.bat clean build
java -jar build/libs/expense-tracker-1.0.0.jar --help
```

Linux 或 macOS 用 ./gradlew clean build。GitHub Actions 配置已经编写为 push 和 PR 自动执行构建，并上传报告及 JAR；尚未取得远程运行结果，当前不能声称 GitHub CI 已通过。

## 6 自动化测试与实际结果

在本地仓库的干净克隆上使用 Gradle Wrapper 实际构建，构建返回成功。JUnit 共执行 34 项测试，失败 0、错误 0、跳过 0。测试包括金额边界、中文输入、日期与参数解析、分类归一化、跨月隔离、更新删除、无效写操作不改变数据、存储失败、数据库重开及 Spring Bean 装配。

JaCoCo 行覆盖率为 154/166，即 92.77%；分支覆盖率为 52/54，即 96.30%。该覆盖率包含异常和边界测试，但仍不等于所有输入组合均经过测试。尚未覆盖的分支包括难以稳定制造的 JDBC 异常路径和 JVM main 退出入口等。

Checkstyle 主代码与测试代码检查均为 0 项问题，80% 行覆盖率质量门禁通过。可检查 build/reports/tests、build/reports/jacoco/test/html 和 build/reports/checkstyle。

对最终打包 JAR 另执行 19 个真实进程场景，每次命令均启动新的 JVM。新增 0.10、0.20、3.00 后，11 月记录数为 3，总额为 3.30，12 月的 99.00 未计入。修改第一笔为 1.10 后，11 月总额变为 4.30；运行无效日期、负数、三位小数、缺失参数及删除不存在 ID 后，总额仍为 4.30；删除第一笔后，总额为 3.20，记录数为 2。

每项 JAR 验证均记录完整命令、标准输出、错误输出、实际与预期退出码，并绑定 JAR SHA256，原始记录存于 verification 目录。验证数据库单独创建，不修改用户业务数据。当前没有在实验室机器或 Java 17 运行环境实测，不能将本地 Java 21 验证代替该项。

## 7 开发过程和真实证据边界

当前初始实现已保存在本地 Git 仓库，提交按真实发生的工作记录。分支模型记录于 docs/BRANCHING.md，当日项目记录位于 docs/PROJECT_LOG.md。初始实现使用 AI 辅助，不把已经完成的代码拆成回溯 PR 来模拟分阶段开发。

尚无 GitHub 远程仓库 URL、至少四个实际功能 PR、远程质量检查链接或过去每周的过程记录。这些是明确的剩余要求，不应填入虚构链接或补写虚假周记录。之后应从当前版本开展真实增量工作，通过功能分支和 PR 合并，并随工作更新项目记录。

## 8 工具链反思与局限

本次工具链将金额边界、数据重开和命令退出码从手工判断变为可重复运行的检查。把测试、Checkstyle 和覆盖率门禁接入 build，使问题能够直接影响构建结果。测试并未只检查显示文字：还通过存储重开、金额总额以及失败操作后的状态确认功能。

实际构建曾遇到 Windows 中文路径下的 Gradle Worker 类加载问题，沙箱内数据库也曾被判为只读。英文路径、正常权限下的干净克隆构建和 JAR 验证用于区分环境与代码故障；随后使用 Gradle JVM 的 file.encoding=COMPAT 修复参数文件编码，原中文工作区完整构建及 19 个 JAR 场景均已通过，结果见 docs/VERIFICATION.md。

Spring 上下文带来启动开销；全量读取不适合大数据量；文件数据库不适合多进程并发写入。当前版本优先保证个人 CLI 的可解释性与可验证性。未来改进应来自真实使用及审查意见，通过独立 PR 完成。

## 9 提交标识与待完成事项

GitHub 仓库：尚未创建或提供，当前没有可提交链接。

最终远程 Tag 或 Release：尚未发布。本地候选版本命名为 v1.0.0-local，仅在本地实际创建并核验后成立，不能替代远程提交要求。

提交前必须补充学生信息、真实仓库 URL、至少四个真实 PR、远程 CI、最终远程 Tag，以及实验室构建验证，并重新导出 PDF。此报告保留未完成项，因此目前不是满足全部提交条件的最终版本。详细检查表见 docs/SUBMISSION_CHECKLIST.md。

## 10 AI 使用披露与参考资料

本次初始业务实现、测试、构建脚本和文档由 OpenAI Codex 辅助生成，并在本地执行验证。学生须审阅、理解和必要修改，保留披露，并独立完成现场演示与问答。本报告不把 AI 生成内容描述为完全独立手写。

- 课程材料 CA.docx 及要求.txt，老师提交要求消息日期为 11 月 26 日。
- Spring Boot 文档 https://docs.spring.io/spring-boot/4.0/
- Gradle 9.2.1 用户手册 https://docs.gradle.org/9.2.1/userguide/userguide.html
- picocli 手册 https://picocli.info/
- H2 文档 https://h2database.com/html/main.html
- JUnit 6 用户手册 https://docs.junit.org/6.0.1/user-guide/
- JaCoCo 文档 https://www.jacoco.org/jacoco/trunk/doc/
- Checkstyle 文档 https://checkstyle.org/
