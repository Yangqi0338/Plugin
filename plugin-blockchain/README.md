# plugin-blockchain — 知链存证插件

对关键业务事件做上链存证（伪存证 MVP：SHA-256 摘要 + 本库留痕，真链切换只换 `EvidenceClient` 实现）。

## 机制

- **发送侧**：`BlockchainMQProducer`（`@Primary` 继承 core-mq `AbstractMQProducer`）在 `syncSend` 前经 `EvidenceNodeDispatcher` 按事件键分发到节点 handler 组装记录，命中则幂等落 WAIT 记录（biz_type + biz_no + account_type 唯一，同单据按归属角色各出一条）再放行原发送逻辑；落库失败阻断发送。`asyncSend` 异步路径不经过本钩子（不上链）
- **上链任务**：XxlJob `blockchainEvidence`（建议 1 分钟）单任务闭环：扫 WAIT → 逐条按 **业务类型:业务编号 加 Redisson 分布式锁**（抢锁失败本轮跳过，多实例防重复处理）→ **链上预查**（按存证编号查链，已存在直接取回交易 hash 不重复上链，覆盖"提交成功但本地未回填即中断"的窗口；查询失败按链上不存在继续提交，介质侧唯一编号幂等兜底）→ 提交上链 → **事务提交**（回填 SUCCESS + 节点后置业务表冗余，同一事务原子生效）
- **失败重试**：预查/提交/事务任一步失败 → `markFail` 计数；未超限回 WAIT 下轮重试（链上预查短路防重复上链），超限置 FAIL 人工介入。处理中 JVM 中断的记录停在 WAIT，由下轮任务经链上预查短路重做，无卡死风险
- 依赖本插件的应用自动接管全部同步 MQ 发送；未依赖的应用不受影响（单 bean 无 @Primary 冲突）

## 状态机（落库数值码）

```
WAIT(1) ──分布式锁 + 预查/上链/事务成功──→ SUCCESS(2)（终态，含业务表冗余）
 │
 ├─失败未超限（回 WAIT，锁已释放，下轮重试）
 └─重试超限→ FAIL(3)（人工介入终态）
```

## 新节点接入（策略模式）

写一个 handler 实现类放 `infrastructure/gateway/handler/`，Spring 自动收集，无需其他注册：

```java
@Component
public class XxxNodeHandler extends AbstractEvidenceNodeHandler {

    private final XxxQueryService xxxQueryService;                  // 注入业务模块的查询服务查单据

    public XxxNodeHandler(XxxQueryService xxxQueryService) {
        super(BizType.XXX_YYY, "xxxId");                            // 业务类型 + 负载业务编号字段名
        this.xxxQueryService = xxxQueryService;
    }

    @Override
    protected List<BlockEvidenceDTO> assemble(String bizNo, JSONObject payload) {
        XxxVO vo = xxxQueryService.detail(Long.parseLong(bizNo));   // 按 bizNo 查业务单据
        if (vo == null) { return List.of(); }                       // 查空/异常返回 empty, 不产生脏记录
        List<BlockEvidenceDTO> records = new ArrayList<>();
        for (PurseEnum.User role : bizType().getChainRoles()) {     // 按归属角色各出一条
            Long accountId = accountIdOf(vo, role);                 // 缺归属跳过该角色
            if (accountId == null) { continue; }
            BlockEvidenceDTO record = newRecord(role, accountId, "人可读摘要（单号/金额等）");
            record.setBizGroupNo(vo.getOrderNo());
            record.setBizTime(vo.getOccurredAt());
            records.add(record);
        }
        return records;
    }
}
```

- 接口 `EvidenceNodeHandler` 两方法：`bizType()`（路由键取其事件键）/ `build(payload)`（final 模板方法，不直接覆写）
- 基类 `build()` 模板：`skip(payload)` 前置过滤（多业务事件共用一个事件键时按负载字段短路）→ 按 bizNoField 提取业务编号（缺失告警返回 empty）→ 委托 `assemble(bizNo, payload)` 子类组装（查询异常兜底 empty 不阻断发送）→ 兜底回填 bizNo + 置 WAIT
- 骨架 `newRecord(role, accountId, summary)`：业务类型/归属角色账户/摘要一次成型；subject（展示快照 JSON）与 bizTime 由子类落
- 事件负载自包含字段（归属/金额/时间）优先取负载免回查，参照 `ChannelSettleNodeHandler`；需回查单据的注入业务模块查询服务（本插件依赖 biz-*-application），参照 `SpuAuditNodeHandler`
- 同一事件键声明两个实现类会在启动时抛错（fail-fast）
- 新节点 = `BlockchainEnum.BizType` 加一个码（码值递增不复用，事件键引用 `MQ.Tag.*` 字面量）+ handler 实现类 + `BlockchainConfigVO.sceneField` 补场景映射，Base `BlockchainEnumBizTypeTest` 补契约断言

## 链介质切换（换链零业务代码改动）

```yaml
blockchain:
  evidence:
    chain:
      provider: mysql     # mysql=伪存证(默认) | ckc=中国知链
      base-url: https://chain.haisejue.cn
      app-id: ""          # 平台分配，无默认
      app-secret: ""      # 平台分配，无默认
```

- 换链 = 改 `provider`，业务代码（Producer/Job/Domain）零改动；伪存证落库的 `client_id`/存证编号前缀/链名均仿真 CKC，切真链后历史联调数据追溯与展示不断
- 新接别家链 = 在 `infrastructure/client/<链名>/` 平替一个 Forest 接口 + 签名拦截器 + 一个 `EvidenceClient` 实现类（对照 `ckc/` 包）
- CKC 对接（提交与预查均按业务类型路由）：通用摘要走 `/api/order_hash/create` + 预查 `/api/order_hash/query`（order_no=存证编号 evidenceNo 全局唯一作链侧幂等键、hash=摘要、meta=bizType/bizNode/event 三件套）；证书类 CERTIFICATE_ISSUE 走 `/api/cert/create` + 预查 `/api/cert/query`（cert_id 暂取 evidenceNo，title 暂取业务类型描述；user_id/scene 等归属字段待证书业务契约定稿与联调后补充），返回 `chain_id` 落 chain_tx_hash；证书接口字段名为公开文档参考值，以联调文档为准

## 已接入节点

| 事件键 | bizType（码） | bizNoField | 归属角色 | 数据源 |
|---|---|---|---|---|
| goods:spu:audit:pass | GOODS_AUDIT（1） | spuId | SUPPLIER | biz-goods `GoodsQueryService.spuVO` |
| goodsorder:paysuccess | ORDER_PAY（2） | orderId | SUPPLIER + CHANNEL | biz-order `QueryService.orderAggVOList` |
| order:delivery | LOGISTICS_DELIVERY（3） | outOrderNo | SUPPLIER + CHANNEL | biz-order `QueryService.orderAggVOList` |
| order:logistics:signed | LOGISTICS_SIGNED（4） | expressNo | SUPPLIER + CHANNEL | biz-order 回查交易单（一包裹一条） |
| order:state:record:msg | ORDER_RECEIVE（5） | orderNo | SUPPLIER + CHANNEL | 复用交易单状态事件，`skip` 按目标态 DOWN_RECEIVE 过滤 |
| order:settle:done | ORDER_SETTLE（6） | settleRecordId | SUPPLIER | 结算记录 + 订单维度明细 |
| certificate:issued | CERTIFICATE_ISSUE（7） | certId | CHANNEL | `CertificateRepository` 证书（证书类走 /api/cert 通道，落 cert_no） |
| goods:distribution | GOODS_DISTRIBUTION（8） | distributionId | CHANNEL | biz-store 铺货行 + `GoodsQueryService.spuVO`（仅 SPU 行，重复铺货不重复上链） |
| goods:spu:modify:audit:pass | GOODS_MODIFY（9） | workTableId | SUPPLIER | 负载 spuId + `GoodsQueryService.spuVO`（仅主体信息修改工单） |
| finance:channel:income | CHANNEL_SETTLE（10） | orderId | CHANNEL | 直读负载（accountId/settleOrderNo/amount/occurredAt 自包含，不查单据） |

记录只落 bizType 数值码；事件键由枚举反查（上链 meta 三件套自包含可读），不单独落库。同单据供应商/渠道商归属齐全时各出一条存证记录（幂等键含 account_type），缺归属的角色自动跳过。

## 核验

- `POST /blockchain/evidence/verify`（`id` 与 `no` 至少传一，双口径）：传 `id` 按记录主键查，未传 `id` 按 `no` 单字段自适应查——先按存证编号 evidenceNo，未命中自适应落证书编号 cert_no——证书类存证上链时以内容摘要 hash 落 cert_no，持证书编号即可核验
- 核验要求登录并校验归属：非平台身份核验他人记录与记录不存在返回同一文案（防探测）；仅 SUCCESS/VERIFIED 状态可核验，链上回查比对通过置 VERIFIED 并落核验日志、投核验事件（按登录身份记核验渠道：平台/员工/渠道商/供应商）
- 证书核验主体为渠道商，核验渠道枚举含 `CHANNEL(5, "渠道商核验")`

## 列表查询

- `POST /blockchain/evidence/pageQuery`：非平台登录人自动圈定自己链账户记录（口径 = 只看自己的记录），按存证时间倒序；平台侧查全量
- 固定排除 WAIT（发送侧落库未提交的记录不对列表展示）

## 门店上链数据（数据 tab）

- 契约变更（前端/调用方知悉）：专用 `/storeData` 端点已下线，直接复用 `POST /blockchain/evidence/pageQuery`（列表查询圈定/倒序/排除 WAIT 口径不变）
- 查询条件：`bizTypeList` 业务场景（商品页签 `GOODS_DISTRIBUTION`，订单页签订单/结算节点类型集合，空为全部混合）、`evidenceState` 存证状态、`keyword` 关键字（summary 与 evidenceNo 双列 like or）
- 记录直出存证 `subject` 快照原文（JSON 串），前端自行解析对应的上链数据信息字段；`summary` 保留信息摘要文案；卡片业务字段只用 subject 快照，快照缺的字段不展示不回查主数据
- 订单类节点已补 subject 快照组装（组装时点定格）：`ORDER_PAY` = 订单号 + 支付金额，`ORDER_SETTLE` = 订单号 + 结算金额，`LOGISTICS_DELIVERY` / `ORDER_RECEIVE` = 订单号；存量历史记录 subject 为空不回填

## 门店上链统计（链上证书 tab 统计卡片）

- 契约变更（前端/调用方知悉）：专用 `/storeStats` 端点已下线，统计迁移至 BI 侧 `POST /bi/store/onchain/summary`（plugin-bi StoreController），数据源改 `bi_dataset_record`（上链成功事件透传 BI 落库的渠道商数据集记录）
- 出参口径（数据指标文档）：交易节点 = 按 `biz_type+biz_no` 去重的业务事件数（上链失败/重试不投事件，天然不重复计数）；可信存证 = 6 类数据集数量合计（数据集行数合计）；核验通过率当前版本默认 100
- storeId 口径对齐数据集接口：传 = 归属校验后单店，不传 = 登录渠道商全部门店汇总；存量历史存证不计入（`bi_dataset_record` 自上线时点积累）

## 证书办理与审核（cert/ 前缀）

- 证书表 `certificate`（非申请单，单表状态机）：渠道商提交即生成证书记录（提交不生成证书编号，免填表，上链信息取门店开通信息快照定格），带审核状态（提交即 AUDITING → SUCCESS 签发 / FAIL 驳回，驳回后重新办理复用同证书刷新快照复位申请中）与证书处理状态 `cert_state`（三态：申请中 APPLYING 覆盖审核与上链窗口 → 上链成功 OWNED / 驳回 REFUSED；待申请/待解锁为派生态不落库）；审核通过同事务投递 certificate:issued 触发证书类型上链
- 证书编号口径：证书编号 = 存证编号，CERTIFICATE_ISSUE 存证上链成功事务内回写 `cert_no=存证编号` 且 cert_state→OWNED（CAS 幂等，回写 0 行只记 ERROR 不阻断存证）；上链失败停申请中不自动重试，后台分页反查存证看原因，人工走存证补偿重推
- 统一挂存证控制器 `/blockchain/evidence/cert/*`：`submit`（C 端办理证书；申请中/已持有拒绝重复办理，未通过复用复位）/ `myList`（C 端权益证书列表，按登录渠道商两种证书类型各一条共两条，出参 displayState 五态后端算好前端零推导：待申请/待解锁（无记录按依赖关系派生，数据资源持有权需门店持有权已持有）/申请中/已持有/未通过，另带 certState 落库三态；已持有反查存证编号）/ `pageQuery`（管理后台分页，非平台圈定登录人；审核通过的证书批量反查证书签发存证记录回填 `evidenceState/evidenceNo/chainCertNo/chainTxHash` 四字段，全状态含中间态，存证记录为单一来源；链上证书编号 chainCertNo 以内容摘要 hash 落链侧 cert_no，与业务证书编号 certNo=存证编号分开）/ `pass`（审核通过，cert_state 保持申请中，同事务投递 certificate:issued 触发上链）/ `refuse`（驳回记原因，cert_state 同步 REFUSED）
- 契约变更（前端/调用方知悉）：`/cert/myApply` 端点已下线（myList 覆盖单类型进度）；`CertificateRes` 出参 `auditState` 已移除，改出 `displayState`/`certState`

## 场景开关

- 平台总开关：`BlockchainConfigVO.sceneField` 穷举场景 → dict JSON 字段（`spuAudit/orderPay/logisticsDelivery/logisticsSigned/orderReceive/orderSettle/certIssue/goodsDistribution/goodsModify/channelSettle`），配置缺键视为关，`BlockchainEnumBizTypeTest` 钉死契约
- 供应商个性化开关（config_supplier 行 JSON）仅对 SUPPLIER 身份记录生效；CHANNEL 身份记录不携带供应商归属，走仅平台开关判定放行（渠道商侧口径统一，无个性化开关）
- 事件发布纪律：业务侧发送走 `MQUtil.send` 同步（被发送侧钩子拦截），事务内经 `TransactionSynchronizationManager` 注册 afterCommit 投递，回滚不投递、投递异常不阻断业务

## 链介质切换（换链零业务代码改动）

```yaml
blockchain:
  evidence:
    chain:
      provider: mysql     # mysql=伪存证(默认) | ckc=中国知链
      base-url: https://chain.haisejue.cn
      app-id: ""          # 平台分配，无默认
      app-secret: ""      # 平台分配，无默认
```

- 换链 = 改 `provider`，业务代码（Producer/Job/Domain）零改动；伪存证落库的 `client_id`/存证编号前缀/链名均仿真 CKC，切真链后历史联调数据追溯与展示不断
- 新接别家链 = 在 `infrastructure/client/<链名>/` 平替一个 Forest 接口 + 签名拦截器 + 一个 `EvidenceClient` 实现类（对照 `ckc/` 包）
- CKC 对接（提交与预查均按业务类型路由）：通用摘要走 `/api/order_hash/create` + 预查 `/api/order_hash/query`（order_no=存证编号 evidenceNo 全局唯一作链侧幂等键、hash=摘要、meta=bizType/bizNode/event 三件套）；证书类 CERTIFICATE_ISSUE 走 `/api/cert/create` + 预查 `/api/cert/query`（cert_id 暂取 evidenceNo，title 暂取业务类型描述；user_id/scene 等归属字段待证书业务契约定稿与联调后补充），返回 `chain_id` 落 chain_tx_hash；证书接口字段名为公开文档参考值，以联调文档为准
