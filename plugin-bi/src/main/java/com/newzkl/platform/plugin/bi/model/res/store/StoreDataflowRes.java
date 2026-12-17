package com.newzkl.platform.plugin.bi.model.res.store;

import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 门店经营数据流出参 (数字门店 App 数据流动区块)
 *
 * <p>12 项指标均按近 30 天汇总, prevValue 为上一个 30 天区间(第 31~60 天)基线值, 涨跌由前端按两值计算;
 * 上链 2 项与 /bi/store/onchain/summary 同口径(bi_dataset_record); 字段序即原型展示序</p>
 *
 * @author noah
 */
@Data
public class StoreDataflowRes implements Serializable {

    /**
     * 页面曝光次数 (门店装修页面曝光 pv)
     */
    private Metric pageExpose = Metric.zero();

    /**
     * 页面浏览次数 (门店装修页面浏览 pv)
     */
    private Metric pageView = Metric.zero();

    /**
     * 商品浏览次数 (门店商品访问 pv)
     */
    private Metric goodsVisit = Metric.zero();

    /**
     * 访客进入人数 (uv, 区间内去重)
     */
    private Metric visitorCount = Metric.zero();

    /**
     * 商品加购次数
     *
     * @ext 购物车链路暂缓, 字段保留为 null 待产品定口径
     */
    private Metric addToCart;

    /**
     * 商品收藏次数
     *
     * @ext 只加不减口径: 取消收藏不发事件不扣减
     */
    private Metric goodsCollect = Metric.zero();

    /**
     * 下单支付次数
     */
    private Metric orderPayCount = Metric.zero();

    /**
     * 发货完成次数 (履约节点)
     */
    private Metric deliverCount = Metric.zero();

    /**
     * 签收次数 (履约节点)
     */
    private Metric signedCount = Metric.zero();

    /**
     * 结算入账次数 (履约节点)
     */
    private Metric settleCount = Metric.zero();

    /**
     * 凭证核验次数 (渠道商侧存证核验)
     */
    private Metric verifyCount = Metric.zero();

    /**
     * 交易节点上链数 (已成功上链业务事件数, 按 bizType+bizNo 去重)
     */
    private Metric tradeNodes = Metric.zero();

    /**
     * 节点可信存证数 (6 类数据集数量合计)
     */
    private Metric trustedEvidence = Metric.zero();

    /**
     * 接入数据域数量 (当前 6 类数据集, 常量)
     */
    private Metric dataDomains = Metric.of(6L, null);

    /**
     * 轮播最新动态 (门店最近流量/履约/交易/存证/收藏事件, 按业务时间倒序, 无数据返回空列表由前端兜底)
     */
    private List<FlowDynamic> dynamics = new ArrayList<>();

    /**
     * 指标对 (本期值 + 上期基线值, 涨跌百分比由前端计算)
     */
    @Data
    public static class Metric implements Serializable {

        /**
         * 本期值 (近 30 天)
         */
        private Long value;

        /**
         * 上期基线值 (上一个 30 天区间, 无口径时为 null)
         */
        private Long prevValue;

        /**
         * 构造指标对
         *
         * @param value     本期值
         * @param prevValue 上期基线值
         * @return 指标对
         */
        public static Metric of(Long value, Long prevValue) {
            Metric metric = new Metric();
            metric.setValue(value);
            metric.setPrevValue(prevValue);
            return metric;
        }

        /**
         * 全零指标对 (fail-closed 或无数据)
         *
         * @return 本期/上期均为 0 的指标对
         */
        public static Metric zero() {
            return of(0L, 0L);
        }
    }

    /**
     * 轮播动态项
     */
    @Data
    public static class FlowDynamic implements Serializable {

        /**
         * 流量事件类型 (前端按类型映射轮播文案)
         */
        private BiEventType flowType;

        /**
         * 业务发生时间
         */
        private LocalDateTime eventTime;

        /**
         * 增量 (事实级恒为 1)
         */
        private Integer count;
    }
}
