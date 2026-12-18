package com.newzkl.platform.plugin.blockchain.facade.model;

import cn.hutool.core.util.ReflectUtil;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import lombok.Data;

/**
 * 区块链配置视图对象
 *
 * <p>开关字段与 BizType 场景映射以 {@link #sceneField} 穷举为单一权威, 读写经 {@code switchOf/setSwitch} 反射联动</p>
 */
@Data
public class BlockchainConfigVO {

    /**
     * 商品审核上链开关
     */
    private Boolean spuAudit;

    /**
     * 订单支付凭证上链开关
     */
    private Boolean orderPay;

    /**
     * 物流发货上链开关
     */
    private Boolean logisticsDelivery;

    /**
     * 物流签收上链开关 (配置缺键视为关)
     */
    private Boolean logisticsSigned;

    /**
     * 订单确认收货上链开关 (配置缺键视为关)
     */
    private Boolean orderReceive;

    /**
     * 结算打款完成上链开关 (配置缺键视为关)
     */
    private Boolean orderSettle;

    /**
     * 数字权益证书签发上链开关 (配置缺键视为关)
     */
    private Boolean certIssue;

    /**
     * 渠道商选品上链开关 (配置缺键视为关)
     */
    private Boolean goodsDistribution;

    /**
     * 商品信息修改审核通过上链开关 (配置缺键视为关)
     */
    private Boolean goodsModify;

    /**
     * 渠道商结算分润入账上链开关 (配置缺键视为关)
     */
    private Boolean channelSettle;

    /**
     * 查询上链场景开关 (配置缺键视为关)
     */
    public boolean sceneOn(BizType type) {
        return Boolean.TRUE.equals(switchOf(type));
    }

    /**
     * 按场景取开关原始值 (null = 配置缺键或未收录场景)
     */
    public Boolean switchOf(BizType type) {
        String field = sceneField(type);
        return field == null ? null : (Boolean) ReflectUtil.getFieldValue(this, field);
    }

    /**
     * 按场景写开关 (未收录场景忽略)
     */
    public void setSwitch(BizType type, Boolean on) {
        String field = sceneField(type);
        if (field != null) {
            ReflectUtil.setFieldValue(this, field, on);
        }
    }

    /**
     * 查询场景对应配置字段名 (返回本对象 JSON 字段名, 供应商配置出参 key; 未收录场景返回 null)
     */
    public String sceneField(BizType type) {
        if (type == null) {
            return null;
        }
        return switch (type) {
            case GOODS_AUDIT -> "spuAudit";
            case ORDER_PAY -> "orderPay";
            case LOGISTICS_DELIVERY -> "logisticsDelivery";
            case LOGISTICS_SIGNED -> "logisticsSigned";
            case ORDER_RECEIVE -> "orderReceive";
            case ORDER_SETTLE -> "orderSettle";
            case CERTIFICATE_ISSUE -> "certIssue";
            case GOODS_DISTRIBUTION -> "goodsDistribution";
            case GOODS_MODIFY -> "goodsModify";
            case CHANNEL_SETTLE -> "channelSettle";
            // 数据集免费存证场景 (会员/行为) 不受配置管控, sceneField=null → controlled=false 恒放行不扣费
            case MEMBER_REGISTER, MEMBER_UPDATE, BEHAVIOR_DATASET -> null;
        };
    }

    /**
     * 判断场景是否受配置管控 (受控 = 配置 JSON 有对应字段, 未收录场景恒放行)
     */
    public boolean controlled(BizType type) {
        return sceneField(type) != null;
    }

    /**
     * 受控开关缺省落 false, 保证 dict JSON 字段完整、无 null 歧义 (缺键场景按 D4 口径视为关)
     */
    public void defaultNullSwitches() {
        for (BizType type : BizType.values()) {
            // 仅受控场景补缺省开关, 免费存证场景 (sceneField=null) 不进配置 JSON
            if (controlled(type) && switchOf(type) == null) {
                setSwitch(type, Boolean.FALSE);
            }
        }
    }
}
