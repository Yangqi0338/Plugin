package com.newzkl.platform.plugin.activity.model.res;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.annotation.ChainBizNoField;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * CCI 活动商品选择行出参
 *
 * <p>MMT 后台选活动商品弹窗行, 商品信息与 queryDistributions 同源 (渠道商铺货行), 不带活动快照</p>
 *
 * @author noah
 */
@Data
public class CciActivityGoodsSelectRes {

    /**
     * 活动商品行 ID
     */
    private Long id;

    /**
     * 活动ID
     */
    private Long activityId;

    /**
     * 铺货 SPU 行 ID (store_goods 主键)
     */
    private Long goodsId;

    /**
     * SPU ID (存证业务编号, 商品审核通过存证以 spuId 取号)
     */
    @ChainBizNoField(bizType = BlockchainEnum.BizType.GOODS_AUDIT, accountType = PurseEnum.User.SUPPLIER)
    private Long spuId;

    /**
     * SKU ID
     * @ext 活动商品行上的 skuId, SPU 级选品为空
     */
    private Long skuId;

    /**
     * 商品名称 (SPU)
     */
    private String spuName;

    /**
     * 商品主图 (SPU)
     */
    private String spuImg;

    /**
     * 销售价 (铺货行)
     */
    private Money sellPrice;

    /**
     * 销量 (铺货行真实销量)
     */
    private Integer sellNum;

    /**
     * 上架时间 (铺货行)
     */
    private LocalDateTime upTime;

    /**
     * 铺货上下架状态
     */
    private StoreGoodsEnum.State state;

    /**
     * 平台商品状态
     */
    private SpuEnum.State spuState;

    /**
     * 商品行状态
     * @ext 活动商品行 state=YES 才返回
     */
    private CommonEnum.YesOrNo goodsState;

    /**
     * 零售价
     */
    private Money unitPrice;

    /**
     * 渠道商ID
     */
    private Long channelId;

    /**
     * 供应商ID (SPU 归属供应商)
     */
    private Long supplierId;

    /**
     * 品牌ID
     */
    private Long brandId;

    /**
     * 品牌名称
     */
    private String brandName;

    /**
     * 分类ID
     */
    private Long categoryId;

    /**
     * 分类名称
     */
    private String categoryName;
}
