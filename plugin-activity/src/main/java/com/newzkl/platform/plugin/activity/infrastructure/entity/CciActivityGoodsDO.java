package com.newzkl.platform.plugin.activity.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;

/**
 * CCI 分销活动商品 (选品明细)
 *
 * <p>选品来源 = 渠道商已选品列表; 不存商品快照, 展示信息查询时实时关联铺货侧;
 * C 端查询活动商品列表只取本表 state 有效行</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class CciActivityGoodsDO extends BaseDO {

    /**
     * 活动ID
     */
    @Index
    private Long activityId;

    /**
     * 渠道商ID
     * @ext 选品来源 = 渠道商已选品列表
     */
    @Index
    private Long channelId;

    /**
     * 铺货 SPU 行 ID
     * @ext store_goods 主键, C 端活动专区按此定位; 存量行为空, 活动编辑整体替换后补齐
     */
    @Index
    private Long goodsId;

    /**
     * SPU ID
     */
    @Index
    private Long spuId;

    /**
     * SKU ID
     */
    private Long skuId;

    /**
     * 商品状态
     * @ext YES=有效, NO=移除; 移除行保留作追溯
     */
    @Index
    private CommonEnum.YesOrNo state;

    /**
     * 失效标记
     * @ext NORMAL=1 正常, INVALID=0 失效; 商品在架联动 (下架置失效, 重新上架恢复), 与 state 人工移除解耦; 行可见 = state 有效且本标记正常
     */
    private CciActivityEnum.GoodsFlag validFlag;
}
