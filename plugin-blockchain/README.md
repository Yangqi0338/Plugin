# plugin-blockchain — 知链存证插件

对关键业务事件做上链存证（伪存证 MVP：SHA-256 摘要 + 本库留痕，真链切换只换 `EvidenceClient` 实现）。

## 机制

- **发送侧**：`BlockchainMQProducer`（`@Primary` 继承 core-mq `AbstractMQProducer`）在 `syncSend` 前经 `EvidenceNodeDispatcher` 按事件键分发到节点 handler 组装记录，命中则幂等落一条 WAIT 记录（(biz_type, biz_no) 唯一）再放行原发送逻辑；落库失败阻断发送。`asyncSend` 异步路径不经过本钩子（不上链）
- **任务侧**：`BlockchainEvidenceJob`（XxlJob 任务名 `blockchainEvidence`，建议 1 分钟）两阶段：扫 WAIT 上链（失败按 `maxRetry` 重试后置 FAIL）→ 扫 SUCCESS 做节点后置处理（失败重试后置 POST_FAIL）
- 依赖本插件的应用自动接管全部同步 MQ 发送；未依赖的应用不受影响（单 bean 无 @Primary 冲突）

## 状态机

```
WAIT ──上链成功──→ SUCCESS ──后置完成──→ DONE
 │                    │
 └─上链重试超限→ FAIL  └─后置重试超限→ POST_FAIL（链上已生效，仅后置未完成）
```

## 新节点接入（策略模式）

写一个 handler 实现类放 `infrastructure/gateway/handler/`，Spring 自动收集，无需其他注册：

```java
@Component
public class XxxNodeHandler extends AbstractEvidenceNodeHandler {

    @Override
    public String event() { return MQ.Tag.XXX_YYY_ZZZ; }   // 直接引用发送方共享常量, 编译期对齐线上契约

    @Override
    public Optional<BlockEvidenceDTO> build(String message, JSONObject payload) {
        return baseRecord(message, payload, EvidenceBizType.XXX_YYY, "xxxId"); // bizType 枚举, bizNo 字段名
    }

    // 上链成功后置处理（可选, 默认无; 必须幂等, 失败会按 maxRetry 重试）
    @Override
    public void onSuccess(BlockEvidenceDTO record) { }
}
```

- 接口 `EvidenceNodeHandler` 三方法：`event()`（路由，建议从 `EvidenceBizType` 枚举反查）/ `build()`（个性化组装，不命中返回 empty）/ `onSuccess()`（后置）
- 简单节点继承 `AbstractEvidenceNodeHandler` 用 `baseRecord` 一行搞定；复杂组装（身份细分等）参照 `AccountRegisterNodeHandler`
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

- 换链 = 改 `provider`，业务代码（Producer/Job/Domain）零改动
- 新接别家链 = 在 `infrastructure/client/<链名>/` 平替一个 Forest 接口 + 签名拦截器 + 一个 `EvidenceClient` 实现类（对照 `ckc/` 包）
- CKC 对接：`/api/order_hash/create`（order_no=bizNo、hash=摘要、meta=bizType/bizNode/event 三件套），返回 `chain_id` 落 chain_tx_hash；正式字段名以联调文档为准

## 已接入节点

| 事件键 | bizType（码） | bizNoField | identityCode |
|---|---|---|---|
| goods:spu:audit:pass | GOODS_AUDIT（1） | spuId | - |
| goodsorder:paysuccess | ORDER_PAY（2） | orderId | - |
| account:registered | SUPPLIER_REGISTER（3） | accountId | 1001 |
| account:registered | CHANNEL_REGISTER（4） | accountId | 1002 |

记录只落 bizType 数值码；事件键由 `EvidenceBizType` 枚举反查（上链 meta 三件套自包含可读），不单独落库。

门店审核、结算对账单等业务流程落地后按上表方式接入。
