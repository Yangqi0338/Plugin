package com.newzkl.platform.plugin.bi.model.enums;

/**
 * BI 事件类型枚举
 *
 * <p>宽表 event_type 字段统一用此枚举, 不再使用裸字符串。
 * 命名 = 业务域前缀 + 动作, 存库用枚举 name。</p>
 */
public enum BiEventType {

    // ==================== 订单 ====================

    /** 订单创建(待付款+1) */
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

    // ==================== 门店 ====================

    /** 门店入驻 */
    STORE_ENTER,
    /** 门店审核 */
    STORE_AUDIT,
    /** 门店证书签发 */
    STORE_CERT_ISSUED,

    // ==================== 供应商在架供货SKU ====================

    /** SKU 进入在架集合(在架供货SKU +SKU 个数) */
    SUPPLIER_SKU_ADD,
    /** SKU 移出在架集合(在架供货SKU -SKU 个数) */
    SUPPLIER_SKU_DELETE,

    // ==================== 供应商待审核 ====================

    /** 供应商商品提交审核(待审核 +1) */
    SUPPLIER_SPU_AUDIT_SUBMIT,
    /** 供应商商品审核完成: 通过/拒绝/终止(待审核 -1) */
    SUPPLIER_SPU_AUDIT_FINISH,

    // ==================== 供应商本月供货订单 ====================

    /** 供货订单支付成功(本月供货订单 +1; 同事件的待办「等待发货」+1) */
    SUPPLIER_SUPPLY_ORDER_PAID,
    /** 供货发货完成: 该订单该供应商已无待发货行(待办「等待发货」-1) */
    SUPPLIER_SUPPLY_ORDER_DELIVERED,

    // ==================== 供应商售后单 ====================

    /** 发起售后申请(进行中售后单 +1) */
    SUPPLIER_REFUND_APPLY,
    /** 售后结束: 已完成/已拒绝/已关闭(进行中售后单 -1) */
    SUPPLIER_REFUND_FINISH,

    // ==================== 供应商待审核工单 ====================

    /** SPU 变更工单提交(待审核工单 +1) */
    SUPPLIER_WORKTABLE_SUBMIT,
    /** SPU 变更工单审核终结: 通过/未通过/终止(待审核工单 -1) */
    SUPPLIER_WORKTABLE_FINISH,

    // ==================== 商品销售(通用宽表, 三端共用) ====================

    /** 订单支付成功: 按 SKU 行投递(销量/货款额/C 端付款额 +) */
    ADMIN_GOODS_SOLD,

    /** 订单支付成功: 按行归属市场投递(市场销量/销售额 +, 跨市场重复计) */
    ADMIN_MARKET_GOODS_SOLD,

    // ==================== 供应商商品销售 ====================

    /** 供货商品售出: 订单支付成功, 按"供应商 × SPU"投递(销量/销售额 +)
     * @ext 正向已由 {@link #ADMIN_GOODS_SOLD} 取代, 本枚举仅兼容存量宽度行与退款配对
     */
    SUPPLIER_GOODS_SOLD,
    /** 供货商品退款: 退款通过, 按"供应商 × SPU"投递(销量/销售额 -) */
    SUPPLIER_GOODS_SOLD_REFUND,

    // ==================== 供应商本月结算金额 ====================

    /** 结算完成(本月结算金额 +结算金额) */
    SUPPLIER_SETTLE_DONE,

    // ==================== 渠道商 ====================

    /** 订单支付成功: 渠道商订单金额 +amount / 订单数 +1 */
    CHANNEL_ORDER_PAY,
    /** 结算分润收益: 渠道商收益 +amount(今日/昨日收益) */
    CHANNEL_INCOME
}
