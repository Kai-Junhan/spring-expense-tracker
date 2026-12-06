# 分支管理

main 保存已验证版本。功能开发从最新 main 创建 feature/<purpose>，在分支内实现并测试；推送后提交 PR，检查差异及该提交的 CI 结果，全部通过后使用正常合并提交保留分支边界。已发布历史不重写。

本次四项功能均在初始基线发布之后实际开发，合并记录如下：

- feature/csv-export：PR #1，https://github.com/Kai-Junhan/spring-expense-tracker/pull/1
- feature/date-range-filter：PR #2，https://github.com/Kai-Junhan/spring-expense-tracker/pull/2
- feature/category-summary：PR #3，https://github.com/Kai-Junhan/spring-expense-tracker/pull/3
- feature/monthly-budget：PR #4，https://github.com/Kai-Junhan/spring-expense-tracker/pull/4

每项功能均经过本地 Gradle 构建及远程 Java 17 检查。功能 PR 采用个人开发流程，未设置或声称独立审查人审批。最终文档提交在 main 完成，质量检查通过后创建 v1.0.0 评估标签。

英文报告修订保存在新的评估标签 v1.0.1，保留原 v1.0.0 标签与发布记录。

Kotlin 迁移使用 feature/kotlin-migration。迁移 PR 保留旧版发布；v1.1.0 对应迁移的合并提交。
