---
name: plugin-mmt
description: 当需求涉及 MMT 管理后台（mmt-front-admin）、渠道商与 C 端用户管理、共享接口扩展、专属业务编排、插件装配、评审或排障时使用。
compatibility: Java 21, Maven, CodeGraph
author: project-platform
version: "1.2"
---

# plugin-mmt 开发指南

## 先确定每个操作归谁维护

1. 读取 [架构规则](rules/Architecture.md)、[业务红线](rules/Constitution.md) 和 [问题清单](rules/FindBugs.md)。按 [设计说明](DESIGN.md) 逐项比较现有接口、授权范围、状态语义与 MMT 的差异。
2. 能直接复用的接口保留原调用路径。通用筛选、字段、身份策略或单域查询优先在原业务域或领域插件扩展。**决定启用插件不代表必须迁移接口。**
3. 只有 MMT 独有的规则、难以兼容的独立接口契约或专属跨域流程才放入 `plugin-mmt`。写明共享方案无法满足的具体要求，避免纯转发。跨域经公开 Facade，禁止直接注入 Base 的 DomainService、Repository 或 DAO。
4. 先标明目标子仓和分支，再按 [代码核对指南](rules/docs/codegraph-query-guide.md) 查证。涉及其他单元时查阅该单元的 `SKILL.md` 和相关规则。Java 改动加载 `java-architecture` 和 `ddd-architecture`。

## 按能力加载资料

| 任务 | 阅读与执行 |
| --- | --- |
| 用户管理、账号分页、详情、新增、启禁用 | 读 [账号域复用案例](rules/docs/account-management.md)。目标包括渠道商和 C 端用户，先查 `biz-account`，区分操作人、目标端和授权范围。 |
| 新增或迁移接口、跨域编排 | 用 [能力卡片](rules/docs/capability-template.md) 记录归属、状态与验收。只将已实现的本插件入口登记到 [入口目录](rules/docs/endpoint-catalog.md)。 |
| 评审、装配或独立部署 | 按 [评审清单](rules/docs/review-checklist.md) 核对路由、依赖和实际启动条件。单独引入插件无法证明能独立运行。 |
| 排障与回归 | 用 [排障记录](rules/docs/troubleshooting.md) 追踪实际处理入口，在责任模块登记已确认问题与回归结果。 |

## 验证与交付

- 新增行为先明确验收条件。复用或扩展接口时覆盖原调用方和 MMT 的允许、拒绝场景，写操作检查目标端与状态变化。变更装配时分别验证所涉及的入口。
- 说明归属决定、证据、变化和兼容影响，列出已执行的验证。未确定的授权、业务关系和状态范围标为 `NEEDS-HUMAN-DECISION`，不要将计划中的能力登记为现状。
- 仅维护文档时核对相对链接、接口来源、技能元数据与规则一致性。更多资料见 [参考索引](rules/docs/README.md)。
