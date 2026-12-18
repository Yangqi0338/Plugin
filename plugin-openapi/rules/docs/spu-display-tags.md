# 开放平台标签授权展示

验签成功后，只有业务账号等于 DeveloperContextUtil.ACCOUNT_ID 时才查询 AccountFacade。账号须启用，按服务端 client 从 identityList 精确解析唯一匹配身份；缺失、多匹配、停用或读取失败均无标签，不默认赋渠道商/管理身份。原商品与订单数据查询先执行，其异常继续抛出。标签元素只含 `code` 和发货标签的可选 `deliveryDays`。

| 入口 | 标签路径 |
|---|---|
| POST /api/v1/goods/selectList | records[].tags |
| POST /api/v1/goods/spuList | 商品 tags |
| POST /api/v1/goods/spuDetail | spu.tags |
| POST /api/v1/goods/storeGoodsList | records[].spu.tags |
| POST /api/v1/order/list | records[].spuTags |
| POST /api/v1/order/detail | order.spuTags、orderItem[].tags |

GoodsServiceImpl → OpenApiGoodsTagService → 本域 GoodsTagApi → GoodsTagApiImpl @RpcReference GoodsTagFacade；按去重 SPU 批量补充，标签异常仅影响 tags。所有商品入口共用同一身份过滤，不再传选品/铺货场景。selectList 原 spuId 为选品记录 ID，保持其契约，新增 @JsonIgnore platformSpuId 只供内部原始 SPU 标签查询。

OrderApiImpl 解析可信身份后写入内部 RPC viewerIdentityCode，Base 按历史快照投影，不回查当前标签。未知身份仍保留原商品/订单主体并返回空标签。签名过滤器和旧 label 接口语义保持。

2026-11-13 修订后 OpenApiGoodsTagTest 使用不同选品 ID/SPU ID 验证归属、四个入口、批量、验签账号与精确身份；OpenApiOrderTagTest 检查可信身份传递，SignatureFilterTest 保留原验签回归。命令见聚合仓 openspec/changes/add-spu-display-tags/tasks.md。未启动真实应用 HTTP/数据库联调。

```mermaid
flowchart LR
    A[GoodsServiceImpl] --> B[OpenApiGoodsTagService]
    B --> C[GoodsTagApiImpl]
    C --> D[AccountFacade]
    C --> E[GoodsTagFacade]
    F[OrderApiImpl] --> C
    F --> G[OrderFacade]
```
