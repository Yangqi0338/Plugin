package com.newzkl.platform.plugin.bi.model.enums;

/**
 * BI 事件类型枚举
 *
 * <p>宽表 event_type 字段统一用此枚举, 不再使用裸字符串。
 * 命名 = 业务域前缀 + 动作, 存库用枚举 name。</p>
 */
public enum BiEventType {

    // ==================== 订单 ====================

    /** 会员订单正式提交(待付款+1) */
    ORDER_CREATE,
    /** 订单支付成功(GMV+amount, 订单数+1) */
    ORDER_PAY,
    /** 订单售后 */
    ORDER_REFUND,

    // ==================== 库存 / 商品 ====================

    /** 库存变更 */
    INVENTORY_CHANGE,
    /** 商品审核通过(新增商品数 +1, 仅增不减) */
    GOODS_AUDIT_PASS,
    /** 商品上架 */
    GOODS_ONLINE,
    /** 商品下架 */
    GOODS_OFFLINE,
    /** 商品审核 */
    GOODS_AUDIT,

    // ==================== 存证(知链) ====================

    /** 上链存证 */
    EVIDENCE_ON_CHAIN,
    /** 存证核验通过 */
    EVIDENCE_VERIFY,
    /** 存证核验失败 */
    EVIDENCE_VERIFY_FAILED,
    /** 证书签发 */
    EVIDENCE_CERT_ISSUE,

    // ==================== 供应商 ====================

    /** 供应商入驻 */
    SUPPLIER_ENTER,
    /** 供应商退出 */
    SUPPLIER_EXIT,
    /** 供应商等级升级 */
    SUPPLIER_LEVEL_UP,
    /** 供应商动销 */
    SUPPLIER_SOLD,
    /** 供应商账期结算 */
    SUPPLIER_SETTLE,

    // ==================== 支付 ====================

    /** 支付成功 */
    PAYMENT_PAY,
    /** 手续费 */
    PAYMENT_FEE,
    /** 分账结算 */
    PAYMENT_SPLIT,
    /** 对账差异 */
    PAYMENT_RECON,

    // ==================== 会员 ====================

    /** 会员注册 */
    MEMBER_REGISTER,
    /** 会员注销 */
    MEMBER_CANCEL,
    /** 会员确权 */
    MEMBER_VERIFIED,

    // ==================== 商户入驻 ====================

    /** 商户入驻(账户注册成功, 本月新入驻+1, 仅增不减) */
    MERCHANT_REGISTER,
    /** 数字中台/MMT 账号注册(数字底座主体统计) */
    PARTICIPANT_ENTER,

    // ==================== 门店 ====================

    /** 门店入驻 */
    STORE_ENTER,
    /** 门店审核 */
    STORE_AUDIT,
    /** 门店证书签发 */
    STORE_CERT_ISSUED,

    // ==================== 门店经营数据流 (flow_type 维度, 落渠道商门店流量宽表) ====================

    /** 页面曝光 pv (来源页: 集市门店商品/短视频曝光/商品推荐/门店曝光等, 请求 page 字段区分来源) */
    STORE_PAGE_EXPOSE,
    /** 页面浏览 pv (门店页落地浏览) */
    STORE_PAGE_VIEW,
    /** 访客进入门店 uv (objectId = 访客账号, 去重口径由查询侧 COUNT(DISTINCT object_id) 还原) */
    STORE_VISITOR,
    /** 门店商品详情访问 pv (C 端商品浏览, 与供应商 UV 双落) */
    STORE_GOODS_VISIT,
    /** 门店商品收藏 +1 (只加不减, 取消收藏不投递) */
    STORE_GOODS_COLLECT,
    /** 门店下单支付 +1 (订单归属门店) */
    STORE_ORDER_PAY,
    /** 门店履约: 全部发货完成 +1 */
    STORE_FULFILL_DELIVER,
    /** 门店履约: 物流签收 +1 (逐包裹) */
    STORE_FULFILL_SIGNED,
    /** 门店履约: 结算入账 +1 (结算单 fan-out 逐门店) */
    STORE_FULFILL_SETTLE,
    /** 门店数据上链核验 +1 (核验事件归属门店) */
    STORE_EVIDENCE_VERIFY,

    // ==================== 商品销售(通用宽表, 三端共用) ====================

    /** 订单支付成功: 按 SKU 行投递(销量/货款额/C 端付款额 +) */
    ADMIN_GOODS_SOLD,

    /** 订单支付成功: 按行归属市场投递(市场销量/销售额 +, 跨市场重复计) */
    ADMIN_MARKET_GOODS_SOLD,

    /** 订单支付成功: 按门店 × SKU 行投递(店铺销量 +) */
    ADMIN_STORE_GOODS_SOLD,

    // ==================== 供应商工作台交易/商品销售/结算/UV ====================

    /** 支付成功: 供应商交易成交增量 */
    SUPPLIER_TRADE_PAY,
    /** 退款成功: 供应商交易退款增量 */
    SUPPLIER_TRADE_REFUND,
    /** 全部发货完成: 供应商供货订单增量 */
    SUPPLIER_TRADE_DELIVER,
    /** 支付成功: 供应商商品销售明细增量 */
    SUPPLIER_GOODS_SALE,
    /** 退款成功: 供应商商品销售退款明细增量 */
    SUPPLIER_GOODS_REFUND,
    /** 结算完成: 供应商结算明细增量 */
    SUPPLIER_SETTLEMENT,
    /** 买家去重 UV */
    SUPPLIER_UV_PAY_BUYER,
    /** 商品详情访问去重 UV */
    SUPPLIER_UV_VISIT,

    // ==================== 渠道商 ====================

    /** 订单支付成功: 渠道商订单金额 +amount / 订单数 +1 */
    CHANNEL_ORDER_PAY,
    /** 结算分润收益: 渠道商收益 +amount(今日/昨日收益) */
    CHANNEL_INCOME,

    // ==================== 商品短视频素材 ====================

    /** 业务素材新增 +1 */
    VIDEO_MATERIAL_CREATED,
    /** 业务素材关系新增 +1 */
    VIDEO_MATERIAL_RELATION_CREATED,
    /** 渠道正常视频引用新增 +1 */
    VIDEO_REFERENCE_CREATED,
    /** 商品窗曝光 +1 */
    SPU_VIDEO_GOODS_EXPOSURE,
    /** 商品窗访问/视频商品点击 +1 */
    GOODS_VISIT,
    /** 播放会话开始 */
    VIDEO_PLAY,
    /** 播放暂停，按累计观看时长判断有效播放 */
    VIDEO_PAUSE,
    /** 播放退出，根据自然结束与播放位置判断完播 */
    VIDEO_EXIT,
    /** 视频营销订单支付成功 */
    VIDEO_ORDER_PAY,
    /** 视频营销订单退款成功 */
    VIDEO_ORDER_REFUND,
    /** 点赞 +1 */
    SPU_VIDEO_LIKE,
    /** 取消点赞 -1 */
    SPU_VIDEO_UNLIKE,
    /** 评论 +1 */
    SPU_VIDEO_COMMENT,

    // ==================== AI 智能中心 ====================

    /** AI 生成任务创建: 调用次数 +1 */
    AI_GENERATE,
    /** AI 任务成功完成: 生成内容数量 +quantity(生图按张数, 生视频按条数, 标题不计入) */
    AI_TASK_FINISH,

    // ==================== 学习中心 ====================

    /** 详情访问: 学习内容访问 PV 增量(登录用户, 每次访问一行, 每行固定 +1) */
    LEARNING_VISIT_PV,
    /** 详情访问: 学习内容访问去重 UV(账号×内容×统计日一行) */
    LEARNING_VISIT_UV
}
