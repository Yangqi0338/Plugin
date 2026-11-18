package com.newzkl.platform.plugin.bi.domain.adapt.repository;

import com.newzkl.platform.plugin.bi.model.dto.tag.SpuTagMetricRow;
import com.newzkl.platform.plugin.bi.model.dto.tag.SpuTagOrderFactDTO;

import java.time.LocalDate;
import java.util.List;

/**
 * SPU 统计标的事实仓储
 */
public interface SpuTagOrderFactRepository {
    /**
     * 幂等写入支付事实
     *
     * @param fact 支付事实
     */
    void insertIgnore(SpuTagOrderFactDTO fact);
    /**
     * 累计退款件数并刷新全额退款标记
     *
     * @param orderId 订单主键
     * @param spuId 商品主键
     * @param count 本次退款件数
     */
    void addRefundedCount(Long orderId, Long spuId, int count);
    /**
     * 更新售后状态
     *
     * @param orderId 订单主键
     * @param spuId 商品主键
     * @param status 1 售后进行中, 0 已撤销/关闭
     * @param afterSaleDate 发起日期, 撤销时传 null
     */
    void updateAfterSale(Long orderId, Long spuId, int status, LocalDate afterSaleDate);
    /**
     * 聚合窗口内的支付与售后订单数
     *
     * @param start 起始日期(含)
     * @param end 结束日期(含)
     * @return 按 SPU 聚合的指标
     */
    List<SpuTagMetricRow> aggregate(LocalDate start, LocalDate end);
}
