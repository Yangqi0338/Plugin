package com.newzkl.platform.plugin.blockchain.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import lombok.Getter;

/**
 * 存证业务类型
 *
 * <p>记录上唯一的节点判别字段, 枚举同时持有来源事件键, 与 event 的关联
 * 在此一处维护——路由与幂等键均由 bizType 反查 event 推导。
 * 账户注册事件按 identity 细分为供应商/渠道商两个码, 故同事件对应多码</p>
 *
 * @author noah
 */
@Getter
public enum EvidenceBizType {

    /**
     * 商品审核通过
     * @ext 受区块链配置管控, 开关字段 BlockchainConfigVO.spuAudit
     */
    GOODS_AUDIT(1, "商品审核通过", MQ.Tag.GOODS_SPU_AUDIT_PASS),

    /**
     * 订单支付成功
     * @ext 受区块链配置管控, 开关字段 BlockchainConfigVO.orderPay
     */
    ORDER_PAY(2, "订单支付成功", MQ.Tag.GOODS_ORDER_PAY_SUCCESS),

    /**
     * 物流发货 (供应商提交发货物流信息事件, handler 未落地先预埋: 事件 tag 已定, 处理器待业务实现)
     * @ext 受区块链配置管控, 开关字段 BlockchainConfigVO.logisticsDelivery
     */
    LOGISTICS_DELIVERY(3, "物流发货", MQ.Tag.ORDER_DELIVERY_EVENT),

    /**
     * 供应商注册 (账户注册事件 identity=1001)
     */
    SUPPLIER_REGISTER(4, "供应商注册", MQ.Tag.ACCOUNT_REGISTERED),

    /**
     * 渠道商注册 (账户注册事件 identity=1002)
     */
    CHANNEL_REGISTER(5, "渠道商注册", MQ.Tag.ACCOUNT_REGISTERED),

    /**
     * 退货审核通过
     */
    REFUND_PASS(6, "退货审核通过", MQ.Tag.REFUND_PASS),

    /**
     * 渠道商分润结算 (结算分润入账事件, 结算单号 = 来源交易单号)
     */
    CHANNEL_SETTLE(7, "渠道商分润结算", MQ.Tag.FINANCE_CHANNEL_INCOME),

    /**
     * 证书签发 (证书中心签发事件, 业务未落地先预埋: tag 已定, 负载契约待业务实现后定稿)
     */
    CERTIFICATE_ISSUE(8, "证书签发", MQ.Tag.CERTIFICATE_ISSUED);

    /**
     * 业务类型码
     *
     * @ext 序列化使用数值码, 而非枚举名
     * -- GETTER --
     *  取业务类型码
     *
     * @return 业务类型码

     */
    @EnumValue
    private final int code;

    /**
     * 业务类型描述 (展示用)
     * -- GETTER --
     *  取业务类型描述
     *
     * @return 业务类型描述

     */
    private final String desc;

    /**
     * 来源事件键 (MQ tag, 发送方共享常量)
     * -- GETTER --
     *  取来源事件键
     *
     * @return 来源事件键 (MQ tag)

     */
    private final String event;

    EvidenceBizType(int code, String desc, String event) {
        this.code = code;
        this.desc = desc;
        this.event = event;
    }

    /**
     * 按码解析枚举
     *
     * @param code 业务类型码
     * @return 对应枚举 (null 或未知码返回 null)
     */
    public static EvidenceBizType of(Integer code) {
        if (code == null) {
            return null;
        }
        for (EvidenceBizType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        return null;
    }
}
