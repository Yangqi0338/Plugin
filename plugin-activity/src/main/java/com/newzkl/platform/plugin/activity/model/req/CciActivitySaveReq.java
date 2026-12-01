package com.newzkl.platform.plugin.activity.model.req;

import com.newzkl.platform.plugin.activity.model.dto.CciOnlineStoreActivityConfigDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciPartnerActivityConfigDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciRefundFlags;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * CCI 分销活动保存入参 (新建/编辑共用)
 *
 * <p>编辑时 id 必带; 奖励配置与选品商品整体替换; 等级/奖项名称由服务端取字典
 * {@code DictEnum.Key#CCI_ACTIVITY_CONFIG} (字典码 1015) 固化, 不由前端传入</p>
 *
 * @author noah
 */
@Data
public class CciActivitySaveReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 活动ID
     * @ext 编辑必带, 新建为空
     */
    private Long id;

    /**
     * 活动类型
     * @ext 新建必传, 编辑不可修改; 历史活动为 DISTRIBUTION
     */
    @NotNull(message = "活动类型不能为空")
    private CciActivityEnum.Type type;

    /**
     * 活动名称
     */
    @NotBlank(message = "活动名称不能为空")
    @Size(max = 50, message = "活动名称不能超过50字")
    private String name;

    /**
     * 活动简介
     */
    @Size(max = 120, message = "活动简介不能超过120字")
    private String intro;

    /**
     * 活动开始时间
     */
    @NotNull(message = "活动开始时间不能为空")
    private LocalDateTime startTime;

    /**
     * 活动结束时间
     */
    @NotNull(message = "活动结束时间不能为空")
    private LocalDateTime endTime;

    /**
     * 结算节点
     * @ext 分佣触发节点, 四值均可配
     */
    @NotNull(message = "结算节点不能为空")
    private CciActivityEnum.SettleNode settleNode;

    /**
     * 售后限制标记
     */
    @NotNull(message = "售后限制标记不能为空")
    private CciRefundFlags refundFlags;

    /**
     * 奖励配置列表
     * @ext 仅分销活动必填, 固定 5 行 (代际 0-4); 新类型活动不生效
     */
    @Valid
    private List<AwardItem> awards;

    /**
     * 选品商品列表
     * @ext 新建可空, 编辑整体替换; 快照由服务端按 spuId 取当刻商品信息固化
     */
    @Valid
    private List<GoodsItem> goods;

    /**
     * 合伙人活动配置
     * @ext 仅 type=PARTNER 必填, 其余类型为空
     */
    @Valid
    private CciPartnerActivityConfigDTO partnerConfig;

    /**
     * 线上门店活动配置
     * @ext 仅 type=ONLINE_STORE 必填, 其余类型为空
     */
    @Valid
    private CciOnlineStoreActivityConfigDTO onlineStoreConfig;

    /**
     * 单代际奖励配置项
     */
    @Data
    public static class AwardItem implements Serializable {

        private static final long serialVersionUID = 1L;

        /**
         * 代际
         * @ext 0=下单人, 1=直接上级, 2-4=间接上级
         */
        @NotNull(message = "代际不能为空")
        private Integer generation;

        /**
         * 佣金奖励值
         * @ext 余额奖励按 commissionUnit 折算: PERCENT 时为比例数, FIXED 时为余额奖励金额
         */
        private BigDecimal commissionRate;

        /**
         * 佣金奖励单位
         * @ext PERCENT=百分比, FIXED=固定值; 缺省按 PERCENT
         */
        private CciActivityEnum.AwardUnit commissionUnit;

        /**
         * CCI 奖励值 (固定口径)
         * @ext cciUnit=FIXED 时生效, 为固定奖励个数; PERCENT 口径见 cciRate
         */
        private Money cciAmount;

        /**
         * CCI 奖励比例数 (%)
         * @ext 仅 cciUnit=PERCENT 时使用, CCI 个数 = 订单实付 × 值 / 100
         */
        private BigDecimal cciRate;

        /**
         * CCI 奖励单位
         * @ext FIXED=固定值 (取 cciAmount), PERCENT=百分比 (取 cciRate); 缺省按 FIXED
         */
        private CciActivityEnum.AwardUnit cciUnit;
    }

    /**
     * 选品商品项
     */
    @Data
    public static class GoodsItem implements Serializable {

        private static final long serialVersionUID = 1L;

        /**
         * 渠道商ID
         */
        @NotNull(message = "渠道商ID不能为空")
        private Long channelId;

        /**
         * 铺货 SPU 行 ID
         * @ext store_goods 主键, 选品明细带入; C 端活动专区按此定位
         */
        @NotNull(message = "商品ID不能为空")
        private Long goodsId;

        /**
         * SPU ID
         */
        @NotNull(message = "商品SPU ID不能为空")
        private Long spuId;

        /**
         * SKU ID
         * @ext 可空, 空则活动粒度到 SPU
         */
        private Long skuId;
    }
}
