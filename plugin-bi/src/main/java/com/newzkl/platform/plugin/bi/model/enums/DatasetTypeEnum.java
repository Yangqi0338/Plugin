package com.newzkl.platform.plugin.bi.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;
import java.util.stream.Stream;

/**
 * 渠道商数据资源数据集类型
 *
 * <p>数据资源中心 6 大数据集; 统计口径 = 上链成功后埋点, 上链业务类型到数据集的归集
 * 由 {@link #ofBizType} 单一权威 (一次上链可同时计入多个数据集, 如订单支付计入订单+消费)</p>
 */
@Getter
@AllArgsConstructor
public enum DatasetTypeEnum implements IEnum<Integer> {

    /**
     * 会员数据集 (门店新增会员/会员信息更新, 免费存证)
     */
    MEMBER(1, "会员数据集"),

    /**
     * 商品数据集 (选品/上架/内容更新/履约节点)
     */
    GOODS(2, "商品数据集"),

    /**
     * 订单数据集 (订单支付/确认收货等订单节点)
     */
    ORDER(3, "订单数据集"),

    /**
     * 履约数据集 (发货/签收/结算)
     */
    FULFILLMENT(4, "履约数据集"),

    /**
     * 消费数据集 (下单支付完成, 与订单数据集一次上链双计)
     */
    CONSUMPTION(5, "消费数据集"),

    /**
     * 行为数据集 (商品浏览/短视频有效播放, 免费存证)
     */
    BEHAVIOR(6, "行为数据集");

    /**
     * 数据集类型码 (MP 落库与 JSON 序列化/反序列化均用本值)
     */
    @EnumValue
    @JsonValue
    private final Integer code;

    /**
     * 数据集名称 (展示用)
     */
    private final String value;

    /**
     * 上链业务类型归集到数据集列表 (归集单一权威; 未收录类型返回空列表跳过统计)
     *
     * @param bizType 存证业务类型
     * @return 计入的数据集列表 (有序不重复; 无归集返回空列表)
     */
    public static List<DatasetTypeEnum> ofBizType(BizType bizType) {
        if (bizType == null) {
            return List.of();
        }
        return switch (bizType) {
            case MEMBER_REGISTER, MEMBER_UPDATE -> List.of(MEMBER);
            case GOODS_AUDIT, GOODS_MODIFY, GOODS_DISTRIBUTION -> List.of(GOODS);
            // 订单支付一次上链双计: 订单数据集 + 消费数据集 (D7 已签字口径)
            case ORDER_PAY -> List.of(ORDER, CONSUMPTION);
            case ORDER_RECEIVE -> List.of(ORDER);
            // 履约节点一次上链双计: 商品数据集 (履约节点计数) + 履约数据集
            case LOGISTICS_DELIVERY, LOGISTICS_SIGNED, ORDER_SETTLE -> List.of(GOODS, FULFILLMENT);
            case BEHAVIOR_DATASET -> List.of(BEHAVIOR);
            default -> List.of();
        };
    }

    /**
     * 数据集反查上链业务类型列表 (归集映射的逆向, 明细页按存证表直查时圈定 bizType 范围)
     *
     * @param datasetType 数据集类型
     * @return 计入该数据集的业务类型列表 (有序; null 或未收录返回空列表)
     */
    public static List<BizType> bizTypesOf(DatasetTypeEnum datasetType) {
        if (datasetType == null) {
            return List.of();
        }
        return Stream.of(BizType.values())
                .filter(bizType -> ofBizType(bizType).contains(datasetType))
                .toList();
    }
}
