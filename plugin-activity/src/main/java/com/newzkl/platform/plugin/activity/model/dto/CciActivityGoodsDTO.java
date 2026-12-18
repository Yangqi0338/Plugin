package com.newzkl.platform.plugin.activity.model.dto;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.annotation.ChainBizNoField;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * CCI 分销活动商品领域对象
 *
 * <p>goodsName 起至 spuState 为查询时实时富化的展示字段 (铺货侧/商品中心), 不落库不持久化</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CciActivityGoodsDTO extends BaseDTO {

    /**
     * 活动ID
     */
    private Long activityId;

    /**
     * 渠道商ID
     * @ext 选品来源 = 渠道商已选品列表
     */
    private Long channelId;

    /**
     * 铺货 SPU 行 ID
     * @ext store_goods 主键, C 端活动专区按此定位; 存量行为空, 活动编辑整体替换后补齐
     */
    private Long goodsId;

    /**
     * SPU ID (存证业务编号, 商品审核通过存证以 spuId 取号)
     * @ext 存证展示增强按此取号 (GOODS_AUDIT + SUPPLIER 口径), 注入 chain 对象到商品行层
     */
    @ChainBizNoField(bizType = BlockchainEnum.BizType.GOODS_AUDIT, accountType = PurseEnum.User.SUPPLIER)
    private Long spuId;

    /**
     * SKU ID
     */
    private Long skuId;

    /**
     * 商品名称
     * @ext 查询时铺货侧实时富化, 不落库
     */
    private String goodsName;

    /**
     * 商品主图
     * @ext 查询时铺货侧实时富化, 不落库
     */
    private String mainImg;

    /**
     * 商品编号
     * @ext 查询时铺货侧实时富化, 不落库
     */
    private String spuCode;

    /**
     * 商品类目名称
     * @ext 查询时铺货侧实时富化, 不落库
     */
    private String categoryName;

    /**
     * 商品展示标签
     * @ext 查询时商品标签服务按当前登录者身份过滤富化 (如 独家/知产/已存证), 不落库
     */
    private List<DisplayTagVO> tags;

    /**
     * 商品销售价 (单值)
     * @ext 查询时铺货侧实时富化, 不落库
     */
    private Money sellPrice;

    /**
     * 销售价区间下限
     * @ext 查询时商品中心实时富化 (SKU 销售价聚合), 不落库
     */
    private Money sellPriceBegan;

    /**
     * 销售价区间上限
     * @ext 查询时商品中心实时富化 (SKU 销售价聚合), 不落库
     */
    private Money sellPriceEnd;

    /**
     * 供货价区间下限
     * @ext 查询时商品中心实时富化, 不落库
     */
    private Money supplierPriceBegan;

    /**
     * 供货价区间上限
     * @ext 查询时商品中心实时富化, 不落库
     */
    private Money supplierPriceEnd;

    /**
     * 建议零售价
     * @ext 查询时商品中心实时富化, 不落库
     */
    private Money unitPrice;

    /**
     * 市场参考价区间下限
     * @ext 查询时商品中心实时富化, 不落库
     */
    private Money marketPriceBegan;

    /**
     * 市场参考价区间上限
     * @ext 查询时商品中心实时富化, 不落库
     */
    private Money marketPriceEnd;

    /**
     * 总库存
     * @ext 查询时商品中心 SKU 库存求和实时富化, 不落库
     */
    private Integer stockNum;

    /**
     * 商品销量
     * @ext 查询时铺货侧实时富化, 不落库
     */
    private Integer sellNum;

    /**
     * SPU 上下架状态
     * @ext 查询时铺货侧实时富化, 不落库
     */
    private SpuEnum.State spuState;

    /**
     * 商品状态
     * @ext 有效行才可展示/下单, 复用 CommonEnum.YesOrNo
     */
    private CommonEnum.YesOrNo state;

    /**
     * 失效标记
     * @ext NORMAL=1 正常, INVALID=0 失效; 商品在架联动 (下架置失效, 重新上架恢复), 与 state 人工移除解耦
     */
    private CciActivityEnum.GoodsFlag validFlag;
}
