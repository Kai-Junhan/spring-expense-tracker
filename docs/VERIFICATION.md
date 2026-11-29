# 验证记录

日期：2026-11-29（Asia/Shanghai）。

## 本地环境与构建

Windows、Oracle JDK 21.0.8、Java 17 编译目标、Gradle Wrapper 9.2.1。

实际命令：gradlew.bat --offline --no-daemon clean build，退出码 0；原始输出见 verification/budget-build.log。Gradle 缓存位于临时 ASCII 路径，Gradle JVM 使用 file.encoding=COMPAT，Java 源码使用 UTF-8。

初始基线曾从本地 Git 干净克隆构建；最终远程检出在 GitHub Actions 的 Ubuntu、Temurin Java 17 上构建并执行测试和分析。

## 自动化检查

JUnit：51 项测试，失败 0、错误 0、跳过 0。
JaCoCo LINE：209/221（94.57%）；BRANCH：85/88（96.59%）。80% 行覆盖率门禁通过。
Checkstyle：主代码与测试代码均为 0 项问题，无规则抑制。

## 打包 JAR

实际命令：python scripts/verify_cli.py，退出码 0；共 41 个场景，每次命令在独立 JVM 中运行，使用隔离文件数据库。

覆盖 CRUD、数据库重开、精确金额、非法输入不改变状态、CSV 转义及中文、日期边界、分类汇总、预算等于/低于/超过限额、空月份及错误退出码。

JAR SHA256：bf4dbb91f24b685b3679a612e315eb9047a635e571832cdae40aae592a5ebaa2

完整命令、stdin、stdout、stderr 和预期/实际退出码见 verification/cli-results.json；汇总统计见 verification/final-metrics.json。HTML 及 XML 报告位于 build/reports 和 build/test-results/test，交付包包含副本。

## GitHub 验证

仓库：https://github.com/Kai-Junhan/spring-expense-tracker
PR：/pull/1、/pull/2、/pull/3、/pull/4，分别对应 CSV、日期范围、分类汇总和预算检查。每个 PR 的实际提交通过 push 与 pull_request 质量检查后合并。

运行记录：https://github.com/Kai-Junhan/spring-expense-tracker/actions
最终标签：v1.0.0；发布附件见 Release。验证包记录远程运行及 PR 的原始摘要。

## 问题与验证边界

Windows 中文路径曾引起 Gradle Worker 类加载错误，设置 Gradle JVM 编码为 COMPAT 后原路径构建通过。受限沙箱曾报告 H2 只读，获准使用正常文件权限执行后验证成功，无数据库完整性绕过修改。

实验室机器现场构建和现场演示尚未执行；当前远程 Java 17 结果不能代替现场验收。没有此前周记录。

## English report revision

Assessment release v1.0.1 updates the English report and delivery documentation. Application source and the verified 1.0.0 JAR are unchanged. The PDF is rendered and checked separately; the new source revision is checked by the same Java 17 workflow.
