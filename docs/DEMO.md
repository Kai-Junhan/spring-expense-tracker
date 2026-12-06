# 十分钟演示提纲

## 0–1 分钟：项目与架构

介绍个人记账场景；从 ExpenseCommand 追踪至 ExpenseService 和 JdbcExpenseRepository，说明 Kotlin 数据类、Spring Bean 与构造器注入。

## 1–3 分钟：现场构建

从 v1.1.0 检出运行 gradlew.bat clean build（Linux 使用 bash ./gradlew clean build），展示测试、JaCoCo 和 ktlint 检查 结果，解释覆盖率门禁与依赖锁定。可提前缓存依赖，现场仍实际执行。

## 3–6 分钟：功能与持久化

新建独立演示数据库目录，使用 JVM 参数 -Dexpense.data-dir 指向该目录。启动 JAR 新增 food 0.10、food 0.20 和 travel 3.00，再添加另一月份记录。新进程运行 summary 验证 0.30 分类合计和跨月隔离，运行 list 的日期范围、categories 和 export。演示 budget 的 WITHIN、AT_LIMIT、OVER 结果。

修改或删除一项记录后重新查询；输入非法日期、负数及三位小数，展示错误退出码与数据未变。

## 6–8 分钟：设计与测试

解释 HashMap 分类累计和 TreeMap 日期有序输出、BigDecimal 精确计算及 H2 文件重开；展示金额边界、日期交集和预算测试。运行 python scripts/verify_cli.py 可复现打包程序场景。

## 8–10 分钟：Git 流程与反思

打开 PR #1–#4，展示功能差异、合并记录及 Java 17 远程检查；展示 v1.1.0 Release 与附件。说明全量读取、Spring 启动开销和单用户文件数据库的局限，回答工具选择及异常处理问题。
