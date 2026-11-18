# SPU 统计标签（热卖 / 低售后率）

本能力只生产 `HOT_SALE` 和 `LOW_AFTER_SALES` 两个持久化标签，读取、身份过滤和订单快照沿用 `goods-display-tags`，不新增 HTTP 入口。

## 数据链路

1. 订单支付成功：现有 `OrderPaySuccessBiConsumer` fan-out 到 `SpuTagMetricEventDomain`，按 `(orderId, spuId)` 写 `bi_spu_tag_order_fact`，同单同 SPU 多 SKU 合并件数，唯一键幂等。
2. 退款成功：现有 `OrderRefundSuccessBiConsumer` fan-out，累计 `refunded_count`，达到 `ordered_count` 置 `full_refund=1`。
3. 售后创建/关闭：复用订单域 `RefundStateEvent`（`refund:state`），`RefundStateBiConsumer` 在创建（`sourceState` 为空）时置售后中，在 `newState=CLOSE` 时清除；其余状态迁移忽略。
4. 每日 `biSpuTagCalculate` 任务：窗口 `T-30` 至 `T-1`，按 SPU 聚合有效支付订单数与售后订单数；类目取 SPU 当前 `categoryId`，只统计同三级类目有单 SPU。

重复投递由 MQ 本地消息的消费组事务幂等保证：`doHandle` 按 `(localMessageId, consumerGroup)` 抢占，业务写入与 `consumeSuccess` 同事务提交；支付事实再用 `(order_id, spu_id)` 唯一键兜底。不额外建事件幂等表。

## 判定口径

- 有效支付订单数：窗口内支付、按订单去重、`full_refund=0`。
- 售后率：售后订单数 ÷ 有效支付订单数。
- `HOT_SALE`：有效支付订单数 ≥ 100 且按订单数降序排名位于同三级类目前 20%。
- `LOW_AFTER_SALES`：有效支付订单数 ≥ 50、售后率 ≤ 5% 且严格低于同类目有单 SPU 的平均售后率。

阈值、窗口与标签有效期见 `StatTagProperties`（前缀 `platform.goods.stat-tag`，默认 30 天/100/20/50/5/48 小时）。

## 回写与失败语义

- 任务先完成全部读取与判定，再经 `GoodsTagFacade.persisted` 读取现有 `HOT_SALE`/`LOW_AFTER_SALES` 行，与命中集合求并集后调用 `GoodsTagFacade.maintain`：命中 upsert，未命中 remove。
- 标签写 `effectiveTime=now`、`expireTime=now+48h`，任务停止后由 `SpuTagPolicy` 自动隐藏。
- 事实读取、SPU/类目读取或判定任一环节异常时，本轮不写入也不删除已有标签，异常上抛由调度端记录并告警。
- 事实写入失败由 MQ 重试；不影响已提交的订单、退款与售后主流程。

## 表

| 表 | 说明 |
|---|---|
| `bi_spu_tag_order_fact` | `(order_id, spu_id)` 唯一，支付日期、下单件数、退款件数、全额退款、售后状态 |

表由 AutoTable 按实体注解生成，不写手写 DDL，也不进入 BI 看板宽表与归档任务。事实表按 `(spu_id, biz_date)` 和 `biz_date` 建索引，当前未加保留清理，后续可按 `biz_date` 做定期清理或分区。
