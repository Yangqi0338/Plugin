# plugin-blockchain — 知链存证插件

对关键业务事件做上链存证（伪存证 MVP：SHA-256 摘要 + 本库留痕，真链切换只换 `EvidenceClient` 实现）。

## 机制

- **发送侧**：`BlockchainMQProducer`（`@Primary` 继承 core-mq `AbstractMQProducer`）在 `syncSend` 前经 `EvidenceNodeDispatcher` 按事件键分发到节点 handler 组装记录，命中则幂等落一条 WAIT 记录（(biz_type, biz_no) 唯一）再放行原发送逻辑；落库失败阻断发送。`asyncSend` 异步路径不经过本钩子（不上链）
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
@RequiredArgsConstructor
public class XxxNodeHandler extends AbstractEvidenceNodeHandler {

    private final XxxQueryService xxxQueryService;                  // 注入业务模块的查询服务查单据

    @Override
    public String event() { return EvidenceBizType.XXX_YYY.getEvent(); } // 事件键由枚举反查

    @Override
    protected String bizNoField() { return "xxxId"; }                    // 负载中业务编号字段名

    @Override
    protected Optional<BlockEvidenceDTO> assemble(String bizNo) {
        XxxVO vo = xxxQueryService.detail(Long.parseLong(bizNo));   // 按 bizNo 查业务单据
        if (vo == null) { return Optional.empty(); }                // 查空/异常返回 empty, 不产生脏记录
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setBizType(EvidenceBizType.XXX_YYY);
        record.setSummary("人可读摘要（单号/金额等）");
        return Optional.of(record);
    }

    // 上链成功后置处理（可选, 默认无; 与状态置 SUCCESS 同事务, 必须幂等, 失败整体回滚由任务重试）
    @Override
    public void onSuccess(BlockEvidenceDTO record) { }
}
```

- 接口 `EvidenceNodeHandler` 三方法：`event()`（路由）/ `build()`（final 模板方法, 不直接覆写）/ `onSuccess()`（后置）
- 基类 `build()` 模板：按 `bizNoField()` 提取业务编号（缺失告警返回 empty）→ 委托 `assemble(String bizNo)` 子类组装 → 基类兜底回填 bizNo（覆盖子类同名设置）；过滤场景（身份白名单外等）`assemble()` 返回 empty 即不产生脏记录
- 单据查询组装是子类职责：注入业务模块查询服务（本插件依赖 biz-*-application），查空/查失败降级返回 empty 不阻断发送，参照 `SpuAuditNodeHandler`
- 同一事件键声明两个实现类会在启动时抛错（fail-fast）
- 新节点 = 枚举加一个码（码值递增不复用，事件键引用 `MQ.Tag.*`）+ handler 实现类，`EvidenceBizTypeTest` 补契约断言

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

| 事件键 | bizType（码） | bizNoField | 数据源 |
|---|---|---|---|
| goods:spu:audit:pass | GOODS_AUDIT（1） | spuId | biz-goods `GoodsQueryService.spuVO` |
| goodsorder:paysuccess | ORDER_PAY（2） | orderId | biz-order `QueryService.orderAggVOList` |
| order:delivery | LOGISTICS_DELIVERY（3） | - | 预留节点（物流发货 handler 未落地，事件 tag 已定） |
| account:registered | SUPPLIER_REGISTER（4） | accountId | biz-account `AccountService.aggDetail`（身份含供应商） |
| account:registered | CHANNEL_REGISTER（5） | accountId | biz-account `AccountService.aggDetail`（身份含渠道商） |
| refund:pass | REFUND_PASS（6） | id | biz-order `RefundRepository.refund` |
| finance:channel:income | CHANNEL_SETTLE（7） | accountId | 直读负载（结算单号+金额随事件自带，不查单据） |
| certificate:issued | CERTIFICATE_ISSUE（8） | certNo | 预留节点（证书业务未落地，负载含 certNo 即组装，契约待业务定稿） |

记录只落 bizType 数值码；事件键由 `EvidenceBizType` 枚举反查（上链 meta 三件套自包含可读），不单独落库。

首个接入 onSuccess 的是订单支付节点：上链成功后把存证三字段（evidenceState/evidenceNo/chainTxHash）按订单主键冗余回交易单行（`OrderRepository.markEvidence`，与存证记录置 SUCCESS 同事务），订单列表"链上存证"列直接读订单行渲染，字段空 = 存证排队中。存证状态枚举 `EvidenceStateEnum` 已收敛至 Base core-model 单一副本（`com.newzkl.platform.base.common.core.model.enums`），插件与业务模块共用同值域。

渠道商分润结算事件由 biz-finance 结算入账事务末尾投递（`PayProvider.channelSettle` → `finance:channel:income`），bizNo=渠道商账号，结算单号为来源交易单号。

供应商结算（`order:settle:done`，XxlJob 每日按供应商结算）暂未接入——账单级"按月按店铺"结算流程尚未落地，落地后按上表方式接入。证书中心业务落地后由签发动作投递 `certificate:issued`（tag 已在 `MQ.Tag` 预埋），节点即生效。门店审核等业务流程落地后同样接入。
