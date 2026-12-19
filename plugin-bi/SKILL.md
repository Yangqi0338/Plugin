---
name: plugin-bi
description: plugin-bi 插件扩展域 施工手册。涉及该 Maven 单元的需求分析、代码修改、评审、排障或跨单元协作时必须使用；按能力加载 rules/docs，并用 CodeGraph 取得真实代码关系。
compatibility: Java 21, Maven, CodeGraph
author: project-platform
version: "1.2"
---

# plugin-bi 施工手册

## 全局施工协议

本技能是 plugin-bi 单元的施工入口。它只描述本单元的职责、行为和约束；项目归属、单元关系、跨单元路由由主管层提供。详细知识放在 rules/docs/，按任务加载，不要一次性读取全部文档。

### 开始前必须完成

1. 读取本单元 rules/Architecture.md、rules/Constitution.md、rules/FindBugs.md。
2. 判断任务模式：新增能力、修改能力、问题修复、代码评审、链路排障；再按 rules/docs/README.md 选择文档。
3. 运行 codegraph status <仓库根>。有待同步改动时先运行 codegraph sync <仓库根>。
4. 必须用 codegraph explore、codegraph callers、codegraph callees、codegraph impact 查询入口、调用链、跨单元边界和影响范围。CodeGraph 不足时才回退 rg，并在结果中标明缺口。
5. 修改前写清楚目标能力、前置条件、状态变化、红线、验收；修改后重新查询关系，再测试和编译。

### 不可自行假设

- 不得把 Mermaid、旧文档或类名猜测当作代码事实；事实须有 CodeGraph 或源码证据。
- 未确认的幂等、事务、权限、状态转换、重试和数据归属，标记 NEEDS-HUMAN-DECISION。
- 跨单元调用不得直接进入对方 infrastructure；先读取对方 SKILL.md，再确认公开 port/facade 契约。

## 能力总览

| 能力 | 触发语句/对象 | 首读文档 | 主要入口 | 验收重点 |
|---|---|---|---|---|
| 能力 A | 需求涉及本单元新增功能 | rules/docs/capability-template.md | CodeGraph route/class | 行为契约、状态和红线 |
| 能力 B | 修改已有链路或接口 | rules/docs/codegraph-query-guide.md | callers/callees/impact | 关系未破坏、兼容性 |
| 能力 C | 报错、数据异常、链路中断 | rules/docs/troubleshooting.md | route -> service -> repository | 复现证据、根因、回归 |
| 能力 D | 提交前规范检查 | rules/docs/review-checklist.md | 变更文件与影响图 | 分层、依赖、测试、文档 |
| 能力 E | 新增或修改 Controller、消息、任务、RPC/Facade | rules/docs/endpoint-catalog.md | CodeGraph route/handler | 入口契约、权限和下游关系 |
| 能力 F | 维护本单元知识与问题台账 | rules/docs/README.md | SKILL.md、rules、docs | 事实来源、状态和证据可追溯 |

能力名称、端点和链路只可在取得证据后补充；本表是路由，不替代能力事实。

## 按能力加载资料

### 能力1：需求拆解与能力卡片

用户提出新增业务、修改业务行为或补充需求规范时，先加载 rules/docs/capability-template.md，再按关键词加载本单元的业务资料。能力卡片必须先写清触发、前置条件、输入、状态、结果、副作用、红线和验收；缺失事实标记 NEEDS-HUMAN-DECISION，不得用默认值补齐。

### 能力2：代码关系与影响评估

用户要求定位实现、追踪链路、判断影响范围或准备改动时，加载 rules/docs/codegraph-query-guide.md。先查入口，再查 callers、callees、impact，把结果登记到任务记录；只有 CodeGraph 无索引或无法表达配置/SQL 时，才用 rg 或源码阅读补充。

### 能力3：施工与变更落地

需求已明确且影响范围已确认时，按本单元三份 rules 和对应业务资料施工。修改前登记端点、跨单元契约和验收命令；修改后复查调用关系、依赖方向、状态/幂等和兼容性。任何跨单元需求，先读对方 SKILL.md 与 rules/docs/README.md，再通过公开 port/facade 交接。

### 能力4：pre Code Review 规范评估

代码准备提交真实 CR 前，加载 rules/docs/review-checklist.md，只检查本次变更实际涉及的能力和模块。检查规则读取证据、分层、依赖方向、身份权限、状态转换、事务、缓存、事件、异常、测试、端点目录和 Mermaid；证据不完整时输出 NEEDS-HUMAN-DECISION，不得用“看起来正确”替代验证。

### 能力5：问题排查与回归

出现错误、数据异常、链路中断或回归失败时，先加载 rules/FindBugs.md 与 rules/docs/troubleshooting.md，记录症状、入口、时间、CodeGraph 关系、日志/请求/数据证据和根因假设。修复后必须执行复现用例、回归测试、编译或静态检查，并更新问题清单状态。

### 能力6：入口目录与知识维护

新增或修改 Controller、消息消费者、定时任务、RPC/Facade 时，加载 rules/docs/endpoint-catalog.md，只登记已经由 CodeGraph 或源码确认的事实。业务链路变化同步能力卡片和 Mermaid；规则变化同步本单元 rules/，不得把主管层 Project.md、skills.md 复制到本单元。

## 任务分流

```text
需求/问题 -> 判断是否跨单元 -> 读取规则与 docs -> CodeGraph status/sync
-> 定位入口和影响范围 -> 形成能力卡片或排障记录 -> 修改/修复
-> CodeGraph 复核 -> 测试、编译、规范检查
```

## 单元边界

| 层/目录 | 可以做什么 | 禁止什么 |
|---|---|---|
| action | HTTP、消息、任务入口与参数适配 | 复杂业务决策、直接访问 DAO |
| application | 用例编排、事务边界、跨域协调 | 绕过 domain port 访问外部实现 |
| domain | 业务规则、聚合、领域服务、出站 port | 依赖 infrastructure 具体实现 |
| infrastructure | DAO、Repository、RPC/Facade 实现 | 反向修改领域语义、泄漏内部模型 |
| model | 请求、响应、DTO、事件、枚举 | 隐藏业务副作用、持有基础设施状态 |

## Controller/入口端点登记

| 类型 | 类/处理器 | Endpoint/Topic/Job | 触发条件 | 身份/权限 | 下游链路 | CodeGraph 证据 |
|---|---|---|---|---|---|---|
| HTTP | AdminController#aiOverview | POST /bi/admin/ai/overview | 前端加载 AI 智能中心概览 | 登录态 | AdminStatDomain#aiOverview + AiModelConfigApi | 源码核实 2026-10-20 |
| HTTP | AdminController#todayCallCount | POST /bi/admin/ai/today-call-count | 前端加载今日调用次数 | 登录态 | AdminStatDomain#todayCallCount(仅实时表) | 源码核实 2026-10-21 |
| HTTP | MmtHomeController#mmtHomeTodo | POST /bi/admin/mmt/home/todo | 前端加载 MMT 首页待办事项 | @RoleLimit(client = {AccountEnum.Client.MMT_CHANNEL}) | MmtHomeService#todo → BiCache(bi:mmt:home:v1:todo:\<业务日期\>, todoCacheTtl) → MmtHomeTodoDomain#todo → MmtHomeCurrentValueApi 四项只读计数 | 源码核实 2026-12-16 |
| MQ | AiGenerateBiConsumer | tag=ai:generate / group=ai-generate-bi-message | biz-ai 生图/生视频任务创建成功 | 无 | AdminEventDomain#onAiGenerate → AiOverviewDO.callCount +1 | 源码核实 2026-11-25 |
| MQ | AiTaskFinishBiConsumer | tag=ai:task:finish / group=ai-task-finish-bi-message | biz-ai 生图任务成功/视频批次成功终态 | 无 | AdminEventDomain#onAiTaskFinish → AiOverviewDO.contentCount +quantity(仅生图/生视频) | 源码核实 2026-11-25 |
| MQ | VideoMaterialCreatedBiConsumer | material:create / material-create-bi-message | bizType 非空素材真实新增 | 无 | VideoMaterialEventDomain#onMaterialCreated → VideoMaterialDO.materialCount +1 | 2026-11-23 sync / impact VideoMaterialEventDomainImpl |
| MQ | VideoMaterialRelationCreatedBiConsumer | material:relation:create / material-relation-create-bi-message | 一次动作真实写入一个或多个素材业务关系 | 无 | VideoMaterialEventDomain#onRelationsCreated → 每关系 relationCount +1 | 2026-11-23 sync / impact VideoMaterialEventDomainImpl |
| MQ | VideoReferenceCreatedBiConsumer | video:reference:create / video-reference-create-bi-message | 渠道正常 video 保存成功 | 无 | VideoMaterialEventDomain#onVideoReferenceCreated → videoReferenceCount +1 | 2026-11-23 sync / impact VideoMaterialEventDomainImpl |
| HTTP | BlockchainController#demoConfig | POST /bi/blockchain/config | 管理后台加载知链数据展示策略配置 | 登录态(ADMIN) | PlatformEvidenceService#homePageConfig → HomePageStrategyDomain + BI_PLATFORM_HOME_PAGE 缓存 | 源码核实 2026-12-11 |
| HTTP | BlockchainController#saveDemoConfig | POST /bi/blockchain/config/save | 管理后台保存知链数据展示策略配置 | 登录态(ADMIN) | HomePageStrategyDomain#saveConfig(单事务) → BiCache.evict + BiStatPushApi.publishPush | 源码核实 2026-12-11 |
| HTTP | BlockchainController#pushHomePage | POST /bi/blockchain/homepage/push | 管理后台手动触发首页推送 | 登录态(CHANNEL/ADMIN) | PlatformEvidenceService#pushHomePage → BiCache.evict + RTopic 广播 | 源码核实 2026-12-11(自 AdminController 迁入) |
| HTTP | BlockchainController#stream | GET /bi/blockchain/stream(SSE) | 数字底座首页实时订阅 | 登录态(CHANNEL/ADMIN) | BiStatSseRegistry 连接表; 连上推首帧 PlatformEvidenceService#homePage | 源码核实 2026-12-11(自 BiStatPushController 迁入并删除原类) |
| HTTP | BlockchainController#homePage | GET /bi/blockchain/homepage | 页面全量指标 HTTP 兜底 | 登录态(CHANNEL/ADMIN) | PlatformEvidenceService#homePage(缓存外叠加演示值) | 源码核实 2026-12-11(自 BiStatPushController 迁入) |
| JOB | BlockchainGrowthScheduler | 应用内 1s tick + Redisson tryLock(bi:blockchain:growth:lock) | 常驻自调度, 按块配置间隔触发增长 | 无 | HomePageStrategyDomain#growBlock(随机抽样累加演示值) → 有变化清缓存 + publishPush | 源码核实 2026-12-11 |
| JOB | StoreGrowthScheduler | 应用内 1s tick + Redisson tryLock(bi:store:display:growth:lock) | 常驻自调度, 按节奏配置间隔触发累加 | 无 | StoreDisplayDomain#growTick(随机抽样累加演示值) → 抽中 dataflow 类指标 publishPush(缓存清理由 StoreStatPushListener 按连接门店执行) | 源码核实 2026-12-18 |
| HTTP | StoreController#config | POST /bi/store/display/config | 管理后台加载门店数据累加配置页 | 登录态(ADMIN, 方法级覆盖类级 CHANNEL) | StoreDisplayConfigService#config → StoreDisplayDomain(演示值/节奏) + StoreStatDomain/DatasetStatDomain(选中门店真实聚合), 展示数据值=真实+演示 | 2026-12-19(源码核实, 自 StoreDisplayController 并入) |
| HTTP | StoreController#saveConfig | POST /bi/store/display/config/save | 管理后台保存指标策略与累加节奏 | 登录态(ADMIN, 方法级覆盖类级 CHANNEL) | StoreDisplayConfigService#saveConfig(校验间隔≥1/随机个数≥1/增长值≥0) → StoreDisplayDomain#saveStrategies + savePace, 保存后不推送 | 2026-12-19(源码核实, 自 StoreDisplayController 并入) |
| HTTP | StoreController#listStores | POST /bi/store/display/store/list | 配置页加载已选门店列表 | 登录态(ADMIN, 方法级覆盖类级 CHANNEL) | StoreDisplayConfigService#listSelectedStores → StoreDisplayDomain#listSelectedStores | 2026-12-19(源码核实, 自 StoreDisplayController 并入) |
| HTTP | StoreController#addStore | POST /bi/store/display/store/add | 配置页添加选中门店 | 登录态(ADMIN, 方法级覆盖类级 CHANNEL) | StoreDisplayConfigService#addStore(应用层查重, 重复添加幂等成功) → StoreDisplayDomain#addStore | 2026-12-19(源码核实, 自 StoreDisplayController 并入) |
| HTTP | StoreController#removeStore | POST /bi/store/display/store/remove | 配置页移除选中门店 | 登录态(ADMIN, 方法级覆盖类级 CHANNEL) | StoreDisplayConfigService#removeStore → StoreDisplayDomain#removeStore | 2026-12-19(源码核实, 自 StoreDisplayController 并入) |
| HTTP | StoreController#selectableStores | POST /bi/store/display/store/selectable | 配置页可选门店分页 | 登录态(ADMIN, 方法级覆盖类级 CHANNEL) | StoreDisplayConfigService#selectableStores → StoreContextApi#pageStores, 应用层排除已选门店 | 2026-12-19(源码核实, 自 StoreDisplayController 并入) |
| HTTP | StoreController#push | POST /bi/store/display/push | 手动触发门店经营数据推送(调试) | 登录态(ADMIN, 方法级覆盖类级 CHANNEL) | StoreStatPushApi#publishPush(RTopic bi:store:stat:push 广播); 常规推送由 StoreGrowthScheduler 抽中 dataflow 类指标触发 | 2026-12-19(源码核实, 自 StoreDisplayController 并入) |
| HTTP | StoreController#stream | GET /bi/store/stream(SSE) | 数字门店端「经营数据流」实时订阅 | 登录态(CHANNEL) | StoreService#resolveStore 门店归属 fail-closed 校验 → StoreStatSseRegistry 注册; 连上推首帧 StoreStatDomain#dataflow, 选中门店叠 StoreDisplayDomain#overlayDataflow | 源码核实 2026-12-18 |

端点表只登记已确认的 route、消息消费者或任务入口。路径、HTTP 方法、参数、权限和调用方不得凭空填写。

## 能力卡片规范

每新增一个业务能力，必须形成一张卡片，至少包含：触发、前置条件、输入、CodeGraph 链路、状态变化、结果、副作用、红线、异常、幂等键、验证命令。

```mermaid
flowchart LR
    A[入口] --> B[Application]
    B --> C[Domain]
    C --> D[Repository or API]
    D --> E[(Storage or Remote)]
```

该图是阅读导航；落地前必须用 CodeGraph 替换占位节点，并在卡片中记录查询证据。

## 四种施工模式

### 新增能力

先登记能力卡片、端点、状态机和跨单元契约，再写代码。缺少行为定义时不得先造表或先扩展 DTO。

### 修改已有能力

先查询 callers、callees、impact，列出现有调用方、数据写入点和兼容约束；保留外部契约，除非需求明确变更。

### 问题修复

先读取 rules/FindBugs.md 与 rules/docs/troubleshooting.md，建立复现证据和根因假设；修复后补回归验证，并更新问题状态。

### 代码评审

按 rules/docs/review-checklist.md 检查规则读取、CodeGraph 关系、分层、跨单元契约、状态/幂等、异常、测试和文档；发现证据不足则标记 NEEDS-HUMAN-DECISION。

## 交付报告格式

```text
能力/问题：
触发入口：
读取规则与文档：
CodeGraph 查询：
影响范围：
业务红线检查：
修改结果：
测试与编译：
未解决风险：
```

## 验收门禁

- [ ] 三份本单元 rules 已读取
- [ ] 对应 rules/docs 已按任务加载
- [ ] CodeGraph status/sync 已执行
- [ ] 入口、调用链、跨单元边界已有证据
- [ ] 端点表与 Mermaid 无未经验证事实
- [ ] 红线、问题清单和兼容性已检查
- [ ] 测试、Maven 编译或静态检查已执行
- [ ] 修改后 CodeGraph 关系已复核
- [ ] 交付报告已说明证据和未解决风险

## 相关单元

涉及 biz-*、plugin-* 或 core-* 时，读取对方对应 SKILL.md 与 rules/docs；涉及 common/ddd 下任一分层目录时，统一读取 common/ddd/SKILL.md 与 common/ddd/rules/docs。跨单元调用必须通过公开契约。Java 改动加载 ddd-architecture、java-architecture。
