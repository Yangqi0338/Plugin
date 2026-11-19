package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.domain.service.VideoMaterialStatDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.VideoMaterialDO;
import com.newzkl.platform.plugin.bi.model.dto.VideoMaterialStatInfo;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierVideoMaterialOverviewRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 视频素材统计领域实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VideoMaterialStatDomainImpl implements VideoMaterialStatDomain {

    private final BiStatSumDomain statSumDomain;

    @Override
    public SupplierVideoMaterialOverviewRes overview(Long supplierId, int days) {
        int safeDays = days == 30 ? 30 : 7;
        SupplierVideoMaterialOverviewRes result = new SupplierVideoMaterialOverviewRes();
        result.setDays(safeDays);
        if (supplierId == null) {
            log.warn("[BI][supplier] 视频素材总览缺少供应商账号, fail-closed");
            return result;
        }
        LocalDate today = LocalDate.now();
        Map<String, Object> period = aggregate(supplierId, today.minusDays(safeDays - 1L), today);
        result.setMaterialCount(toLong(period.get("material_count")));
        result.setRelationCount(toLong(period.get("relation_count")));
        result.setVideoReferenceCount(toLong(period.get("video_reference_count")));
        result.setPayAmount(toMoney(period.get("pay_amount")));
        result.setRefundAmount(toMoney(period.get("refund_amount")));
        result.setExposureCount(toLong(period.get("exposure_count")));

        Map<String, Object> current = aggregate(supplierId, today, today);
        Map<String, Object> previous = aggregate(supplierId, today.minusDays(7), today.minusDays(7));
        result.setTodayPayAmount(toMoney(current.get("pay_amount")));
        result.setTodayRefundAmount(toMoney(current.get("refund_amount")));
        result.setTodayExposureCount(toLong(current.get("exposure_count")));
        result.setPayAmountCompareRatio(ratio(result.getTodayPayAmount().getAmount(),
                toMoney(previous.get("pay_amount")).getAmount()));
        result.setRefundAmountCompareRatio(ratio(result.getTodayRefundAmount().getAmount(),
                toMoney(previous.get("refund_amount")).getAmount()));
        result.setExposureCompareRatio(ratio(BigDecimal.valueOf(result.getTodayExposureCount()),
                BigDecimal.valueOf(toLong(previous.get("exposure_count")))));
        return result;
    }

    @Override
    public Map<Long, VideoMaterialStatInfo> materialStats(Long supplierId, List<Long> materialIds) {
        Map<Long, VideoMaterialStatInfo> result = new LinkedHashMap<>();
        if (CollUtil.isEmpty(materialIds)) {
            return result;
        }
        materialIds.stream().distinct().forEach(id -> result.put(id, new VideoMaterialStatInfo()));
        if (supplierId == null) {
            log.warn("[BI][supplier] 视频素材统计缺少供应商账号, fail-closed");
            return result;
        }
        QuerySupport query = new QuerySupport();
        query.addField("material_id");
        query.addField("COUNT(DISTINCT visitor_id) AS play_uv");
        query.addSumField("play_pv", "effective_play_count", "finished_play_count", "product_click_count",
                "like_count", "comment_count", "deal_order_count", "attributed_pay_amount");
        query.addGroupField("material_id");
        Map<String, Object> filters = new HashMap<>();
        filters.put("user_id", supplierId);
        filters.put("material_id", materialIds);
        BizCountMap rows = statSumDomain.sumAcrossTables(VideoMaterialDO.class, filters, null, null, query);
        if (CollUtil.isEmpty(rows)) {
            return result;
        }
        for (Map<String, Object> row : rows) {
            Long materialId = toLong(row.get("material_id"));
            VideoMaterialStatInfo stat = result.get(materialId);
            if (stat == null) {
                continue;
            }
            stat.setPlayPv(toLong(row.get("play_pv")));
            stat.setPlayUv(toLong(row.get("play_uv")));
            stat.setEffectivePlayCount(toLong(row.get("effective_play_count")));
            stat.setCompletionRate(percentage(toLong(row.get("finished_play_count")), stat.getPlayPv()));
            stat.setProductClickRate(percentage(toLong(row.get("product_click_count")), stat.getPlayPv()));
            stat.setLikeCount(toLong(row.get("like_count")));
            stat.setCommentCount(toLong(row.get("comment_count")));
            stat.setDealOrderCount(toLong(row.get("deal_order_count")));
            stat.setAttributedPayAmount(toMoney(row.get("attributed_pay_amount")));
        }
        return result;
    }

    private Map<String, Object> aggregate(Long supplierId, LocalDate start, LocalDate end) {
        QuerySupport query = new QuerySupport();
        query.addSumField("material_count", "relation_count", "video_reference_count", "pay_amount",
                "refund_amount", "exposure_count");
        BizCountMap rows = statSumDomain.sumAcrossTables(VideoMaterialDO.class, supplierId,
                toDateTime(start.atStartOfDay()), toDateTime(end.atTime(LocalTime.MAX)), query);
        return CollUtil.isEmpty(rows) ? Map.of() : rows.getFirst();
    }

    private BigDecimal percentage(long part, long total) {
        if (total == 0L) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(part).divide(BigDecimal.valueOf(total), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal ratio(BigDecimal current, BigDecimal previous) {
        if (previous.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }
        return current.subtract(previous).divide(previous, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100)).setScale(1, RoundingMode.HALF_UP);
    }

    private DateTime toDateTime(LocalDateTime time) {
        return new DateTime(Date.from(time.atZone(ZoneId.systemDefault()).toInstant()));
    }

    private Money toMoney(Object value) {
        if (value instanceof Money money) {
            return money;
        }
        if (value instanceof Number number) {
            return Money.of(number.longValue());
        }
        return Money.ZERO;
    }

    private Long toLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }
}
