package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.SpuTagOrderFactRepository;
import com.newzkl.platform.plugin.bi.domain.service.SpuTagMetricEventDomain;
import com.newzkl.platform.plugin.bi.model.dto.tag.SpuTagOrderFactDTO;
import com.newzkl.platform.plugin.bi.model.event.BiOrderGoodsSoldEvent;
import com.newzkl.platform.plugin.bi.model.event.BiOrderGoodsSoldItem;
import com.newzkl.platform.plugin.bi.model.event.BiRefundPassEvent;
import com.newzkl.platform.plugin.bi.model.event.BiRefundStateEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * SPU 统计标签事实写入实现
 *
 * <p>重复投递由 MQ 本地消息的消费组事务幂等保证; 支付事实再以 (订单, SPU) 唯一键兜底。
 * 写入失败向上抛出由 MQ 重试, 不影响已提交的交易与售后主流程。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SpuTagMetricEventDomainImpl implements SpuTagMetricEventDomain {
    private final SpuTagOrderFactRepository factRepository;

    @Override
    public void onOrderPaid(BiOrderGoodsSoldEvent event) {
        if (event == null || event.getOrderId() == null || CollUtil.isEmpty(event.getOrderItemList())) {
            log.warn("[BI][stat-tag] 支付事件缺少订单或明细, 跳过");
            return;
        }
        Map<Long, Integer> countBySpu = new HashMap<>();
        for (BiOrderGoodsSoldItem item : event.getOrderItemList()) {
            if (item == null || item.getSpuId() == null || item.getCount() == null || item.getCount() <= 0) {
                continue;
            }
            countBySpu.merge(item.getSpuId(), item.getCount(), Integer::sum);
        }
        if (countBySpu.isEmpty()) {
            return;
        }
        LocalDate bizDate = (event.getOccurredAt() == null ? LocalDateTime.now() : event.getOccurredAt())
                .toLocalDate();
        countBySpu.forEach((spuId, count) -> {
            SpuTagOrderFactDTO fact = new SpuTagOrderFactDTO();
            fact.setOrderId(event.getOrderId());
            fact.setOrderNo(event.getOrderNo());
            fact.setSpuId(spuId);
            fact.setBizDate(bizDate);
            fact.setOrderedCount(count);
            factRepository.insertIgnore(fact);
        });
    }

    @Override
    public void onRefundPass(BiRefundPassEvent event) {
        if (event == null || event.getOrderId() == null || CollUtil.isEmpty(event.getItem())) {
            log.warn("[BI][stat-tag] 退款事件缺少订单或明细, 跳过");
            return;
        }
        for (BiRefundPassEvent.BiRefundItem item : event.getItem()) {
            if (item == null || item.getSpuId() == null || item.getCount() == null || item.getCount() <= 0) {
                continue;
            }
            factRepository.addRefundedCount(event.getOrderId(), item.getSpuId(), item.getCount());
        }
    }

    @Override
    public void onRefundState(BiRefundStateEvent event, boolean cancelled) {
        if (event == null || event.getOrderId() == null || CollUtil.isEmpty(event.getSpuIds())) {
            log.warn("[BI][stat-tag] 售后事件缺少订单或商品, 跳过");
            return;
        }
        int status = cancelled ? 0 : 1;
        LocalDate applyDate = cancelled ? null
                : (event.getOccurredAt() == null ? LocalDate.now() : event.getOccurredAt().toLocalDate());
        event.getSpuIds().stream()
                .filter(spuId -> spuId != null)
                .distinct()
                .forEach(spuId -> factRepository.updateAfterSale(event.getOrderId(), spuId, status, applyDate));
    }
}
