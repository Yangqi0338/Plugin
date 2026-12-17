# plugin-activity SKILL — CCI 分销活动插件

> 2026-12-01 自 Base biz-market cci 子包整域迁入（slug 45）。契约留 Base：`CciActivityFacade`/`CciCommissionFacade`（biz-market-facade）+ `CciActivityEnum`/`CciActivityConfigVO`（ddd-model）。插件可按入口插拔装配，拔除时订单/钱包侧经 `@RpcReference` 缺席降级。

## 模块结构（单 Maven 模块, 分层按包, 对齐 plugin-audit）

| 包（com.newzkl.platform.plugin.activity 下） | 职责 |
|---|---|
| model | Req/Query/Res/DTO/Event（自 biz-market-model cci 子包迁入，包拍平） |
| domain | CciActivityDomain/CciCommissionDomain、repository 接口、出站端口（OrderApi 迁入 + CciStoreGoodsApi 拆分新建；StoreGoodsApi/DictApi 复用 biz-market-domain 留守端口） |
| application | CciActivityProvider/CciCommissionProvider（实现 Base facade 契约）+ 应用服务 |
| infrastructure | DO/DAO/RepositoryImpl、OrderApiImpl/CciStoreGoodsApiImpl 端口实现、mapper XML、sql/cci |
| action | controller、MQ consumer ×4、XXL-Job 活动状态推算 |

## 表（AutoTable 管理，随 DO 定义于 infrastructure）

- `cci_activity` 活动主表
- `cci_activity_goods` 活动商品
- `cci_commission_record` 分佣记录
- `cci_activity_order_relation` CCI 活动订单关联 (一行一订单: 活动快照 + 下单人/支付快照 + 分佣总额回填; 2026-12-01 由 order_activity_relation 改名升格)
- sql 增量脚本：`src/main/resources/sql/cci/`、`src/main/resources/sql/order-activity/`

## Controller/入口端点登记

| 类型 | 类/处理器 | Endpoint/Topic/Job | 触发条件 | 下游链路 |
|---|---|---|---|---|
| HTTP | CciActivityController | /cci/activity page/detail/create/update/pause 等 | 管理端活动管理 | CciActivityService → CciActivityDomain |
| HTTP POST | CciActivityGoodsController.select | /cci/goods/select | name/分页（不带 activityId 汇总进行中活动） | CciActivityGoodsService.select → CciActivityDomain.page/listGoods/CciStoreGoodsApi.pageChannelSpuDetail → StoreGoodsFacade.pageChannelSelectedSpu |
| HTTP POST | CciActivityGoodsController.listByIds | /cci/goods/listByIds | goodsIds（铺货 SPU 行 ID = store_goods 主键） | CciActivityGoodsService.listByIds → CciActivityDomain.listGoodsByIds/CciStoreGoodsApi.pageChannelSpuDetail |
| MQ | CciGoodsSaleStateConsumer | GOODS_SPU_STATE_EVENT (goods:spu:state) | SPU 上下架事件 | CciActivityDomain.syncGoodsValidFlag（在售恢复 NORMAL 其余 INVALID，直读 DB） |
| MQ | CciCommissionConsumer | cci-commission-message | 分佣消息 | CciCommissionDomain |
| MQ | CciCommissionStateNodeConsumer | cci-commission-state | 分佣状态节点 | CciCommissionDomain |
| MQ | CciCommissionSettleNodeConsumer | cci-commission-settle | 结算节点 | OrderApi + CciCommissionDomain |
| Job | CciActivityStateTask | cciActivityStateAdvance（XXL-Job + @DistributedLock） | 活动状态推算 | CciActivityDomain |
| RPC | CciActivityProvider.selfAward | CciActivityFacade.selfAward | activityId/spuId/sellPrice | biz-store 铺货详情展示奖励 |
| RPC | CciActivityProvider.checkAndSnapshot | CciActivityFacade.checkAndSnapshot | activityId/goodsIds | biz-order 预下单校验活动与快照（严格按铺货行匹配不兜底，slug 41） |
| RPC | CciCommissionProvider.listEnteredCommission | CciCommissionFacade.listEnteredCommission | purseType/accountIdList | biz-finance 钱包「累计结算金额」（余额/CCI 两科目白名单） |

## 插拔语义

- 装配：入口 pom 加 `plugin-activity`（单坐标）；包根 `com.newzkl.platform.plugin.activity` 被入口 `scanBasePackages`/`@MapperScan` 通配覆盖，插件内零配置。
- 拔除：入口 pom 删依赖即可。订单域 `CciActivityApiImpl` 的 `@RpcReference`（required=false）解析不到 provider 时留 null + 启动告警，调用点判空按「无活动」处理；biz-store `CciAwardApiImpl` 同理。
- 端口拆分备忘：`CciStoreGoodsApi`（渠道选品两方法）随活动域迁入插件；`StoreGoodsApi`（渠道铺货通用三方法）与 `DictApi` 留 biz-market（relation/market 子包共用），插件经 biz-market-domain 依赖引用。
