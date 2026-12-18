package com.newzkl.platform.plugin.bi.model.res.store;

import lombok.Data;

import java.io.Serializable;

/**
 * 门店经营数据流出参 (数字门店 App 数据流动区块)
 *
 * <p>12 项指标均为上线以来累计总量, 不限时间区间, 原型展示单一数值无环比基线;
 * 上链 2 项与 /bi/store/onchain/summary 同口径(bi_dataset_record); 字段序即原型展示序</p>
 *
 * @author noah
 */
@Data
public class StoreDataflowRes implements Serializable {

    /**
     * 页面曝光次数 (门店装修页面曝光 pv, 累计)
     */
    private Long pageExpose = 0L;

    /**
     * 页面浏览次数 (门店装修页面浏览 pv, 累计)
     */
    private Long pageView = 0L;

    /**
     * 商品浏览次数 (门店商品访问 pv, 累计)
     */
    private Long goodsVisit = 0L;

    /**
     * 访客进入人数 (uv, 全量按 object_id 去重)
     */
    private Long visitorCount = 0L;

    /**
     * 商品加购次数 (累计)
     *
     * @ext 购物车链路暂缓, 字段保留为 null 待产品定口径
     */
    private Long addToCart;

    /**
     * 商品收藏次数 (累计)
     *
     * @ext 只加不减口径: 取消收藏不发事件不扣减
     */
    private Long goodsCollect = 0L;

    /**
     * 下单支付次数 (累计)
     */
    private Long orderPayCount = 0L;

    /**
     * 发货完成次数 (履约节点, 累计)
     */
    private Long deliverCount = 0L;

    /**
     * 签收次数 (履约节点, 累计)
     */
    private Long signedCount = 0L;

    /**
     * 结算入账次数 (履约节点, 累计)
     */
    private Long settleCount = 0L;

    /**
     * 凭证核验次数 (渠道商侧存证核验, 累计)
     */
    private Long verifyCount = 0L;

    /**
     * 交易节点上链数 (已成功上链业务事件数, 按 bizType+bizNo 去重, 累计)
     */
    private Long tradeNodes = 0L;

    /**
     * 节点可信存证数 (6 类数据集数量合计, 累计)
     */
    private Long trustedEvidence = 0L;

    /**
     * 接入数据域数量 (当前 6 类数据集, 常量)
     */
    private Long dataDomains = 6L;
}
