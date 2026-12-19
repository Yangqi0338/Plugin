# plugin-mmt 入口目录

当前已实现的 MMT 专属 HTTP 入口如下。用户管理的现有接口属于 `biz-account`，可查阅 [账号域复用案例](account-management.md)。

| 类型 | 处理类与方法 | 方法与路径 | 输入 | 输出 | 权限范围 | 下游与源码版本 |
| --- | --- | --- | --- | --- | --- | --- |
| HTTP | `MmtFinanceController#purseSummary` | `POST /mmt/admin/finance/purse/summary` | `MmtPurseSummaryReq` | `PlatformResult<MmtPurseSummaryRes>` | `@RoleLimit(client = MMT_CHANNEL)` | `MmtFinanceService` → `MmtFinanceQueryApi` → `PurseFacade#queryPurseAggregate`（2026-12-18） |
| HTTP | `MmtFinanceController#paymentRecords` | `POST /mmt/admin/finance/payment/records` | `MmtPaymentRecordQuery` | `PlatformResult<Page<MmtPaymentRecordRes>>` | `@RoleLimit(client = MMT_CHANNEL)` | `MmtFinanceService` → `MmtFinanceQueryApi` → `PayFacade#queryPaymentRecordPage`（2026-12-18） |
| HTTP | `MmtFinanceController#alterRecords` | `POST /mmt/admin/finance/purse/alter-records` | `MmtAlterRecordQuery` | `PlatformResult<Page<MmtAlterRecordRes>>` | `@RoleLimit(client = MMT_CHANNEL)` | `MmtFinanceService` → `MmtFinanceQueryApi` → `PurseFacade#queryAccountAlterRecordPage`（2026-12-18） |
| HTTP | `MmtFinanceController#purseUsers` | `POST /mmt/admin/finance/purse/users` | `MmtPurseUserQuery` | `PlatformResult<Page<MmtPurseUserRes>>` | `@RoleLimit(client = MMT_CHANNEL)` | `MmtFinanceService` → `MmtFinanceQueryApi` → `PurseFacade#queryPurseUserPage`；奖励金额经 `AppMarketRewardPlanSpi`（2026-12-18） |

## 登记规则

1. 仅登记本插件实际提供且已核实的入口。拟议路径、直接复用的外部 HTTP 接口和插件调用的下游 Facade 均不计入本插件入口。
2. 每个入口记录类型、处理类与方法、HTTP 方法与路径或 Topic、Job、RPC 契约、输入输出、调用方、权限范围、下游与源码版本。
3. 迁移时核对旧处理器和新处理器的装配条件、路由唯一性与前端兼容性。变更后同步对应能力说明，技能文件只保留导航。
