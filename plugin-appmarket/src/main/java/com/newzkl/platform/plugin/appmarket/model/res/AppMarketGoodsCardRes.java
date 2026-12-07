package com.newzkl.platform.plugin.appmarket.model.res;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.annotation.ChainBizNoField;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * C 端商品卡行出参
 *
 * <p>按「应用 × 铺货行」出行: 角标按所属应用的奖励配置与当前用户在该应用下的已购状态计算;
 * CCI 为只读换算的预算数量, 与发放时点重算的实际数量可以不一致</p>
 *
 * @author noah
 */
@Data
public class AppMarketGoodsCardRes {

    /**
     * 应用ID
     */
    private Long appId;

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

    /**
     * 金豆角标
     * @ext 销售价 × 对应角色金豆比例, 取整到分; 未购按报单者, 已购按直推 (第 1 代)
     */
    private Money jindouAmount;

    /**
     * CCI 角标数量
     * @ext 预算数量, 两位小数向下取整; 只读换算不写资金池, 与实发可不同
     */
    private BigDecimal cciQuantity;

    /**
     * 订单业务区分类型
     * @ext 固定 appmarket:activity, 下单时原样回传 OrderCreateCommand.bizType
     */
    private String bizType;

    /**
     * 订单业务参数 JSON 文本
     * @ext 携带本行 appId, 下单时原样回传 OrderCreateCommand.bizParam
     */
    private String bizParam;
}
