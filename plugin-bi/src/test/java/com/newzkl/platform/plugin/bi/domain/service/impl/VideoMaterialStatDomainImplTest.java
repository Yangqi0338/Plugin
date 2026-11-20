package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.VideoMaterialDO;
import com.newzkl.platform.plugin.bi.model.dto.VideoMaterialStatInfo;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierVideoMaterialOverviewRes;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VideoMaterialStatDomainImplTest {

    private final BiStatSumDomain statSumDomain = mock(BiStatSumDomain.class);
    private final VideoMaterialStatDomainImpl domain = new VideoMaterialStatDomainImpl(statSumDomain);

    @Test
    void overviewMapsPeriodTotalsAndComparesTodayWithSevenDaysAgo() {
        when(statSumDomain.sumAcrossTables(eq(VideoMaterialDO.class), eq(9L), any(), any(), any()))
                .thenReturn(row(Map.of(
                        "material_count", 12L,
                        "relation_count", 8L,
                        "video_reference_count", 5L,
                        "pay_amount", Money.of(10000),
                        "refund_amount", Money.of(2000),
                        "exposure_count", 70L)))
                .thenReturn(row(Map.of("pay_amount", Money.of(3000),
                        "refund_amount", Money.of(500), "exposure_count", 30L)))
                .thenReturn(row(Map.of("pay_amount", Money.of(1000),
                        "refund_amount", Money.of(250), "exposure_count", 20L)));

        SupplierVideoMaterialOverviewRes result = domain.overview(9L, 30);

        assertThat(result.getDays()).isEqualTo(30);
        assertThat(result.getMaterialCount()).isEqualTo(12L);
        assertThat(result.getRelationCount()).isEqualTo(8L);
        assertThat(result.getVideoReferenceCount()).isEqualTo(5L);
        assertThat(result.getPayAmount()).isEqualTo(Money.of(10000));
        assertThat(result.getRefundAmount()).isEqualTo(Money.of(2000));
        assertThat(result.getExposureCount()).isEqualTo(70L);
        assertThat(result.getPayAmountCompareRatio()).isEqualByComparingTo("200.0");
        assertThat(result.getRefundAmountCompareRatio()).isEqualByComparingTo("100.0");
        assertThat(result.getExposureCompareRatio()).isEqualByComparingTo("50.0");
    }

    @Test
    void materialStatsQueryEachIdAndMergeRows() {
        Map<String, Object> values = new HashMap<>();
        values.put("material_id", 11L);
        values.put("play_pv", 20L);
        values.put("play_uv", 7L);
        values.put("effective_play_count", 10L);
        values.put("finished_play_count", 5L);
        values.put("product_click_count", 4L);
        values.put("like_count", 3L);
        values.put("comment_count", 2L);
        values.put("deal_order_count", 1L);
        values.put("attributed_pay_amount", Money.of(8800));
        Map<String, Object> otherValues = new HashMap<>();
        otherValues.put("material_id", 12L);
        otherValues.put("play_pv", 40L);
        otherValues.put("play_uv", 9L);
        otherValues.put("effective_play_count", 30L);
        otherValues.put("finished_play_count", 20L);
        otherValues.put("product_click_count", 10L);
        otherValues.put("like_count", 8L);
        otherValues.put("comment_count", 6L);
        otherValues.put("deal_order_count", 2L);
        otherValues.put("attributed_pay_amount", Money.of(9900));
        when(statSumDomain.sumAcrossTables(eq(VideoMaterialDO.class), anyMap(), any(), any(), any()))
                .thenReturn(row(values))
                .thenReturn(row(otherValues));

        Map<Long, VideoMaterialStatInfo> result = domain.materialStats(9L, List.of(11L, 12L));

        assertThat(result).containsOnlyKeys(11L, 12L);
        VideoMaterialStatInfo stat = result.get(11L);
        assertThat(stat.getPlayPv()).isEqualTo(20L);
        assertThat(stat.getPlayUv()).isEqualTo(7L);
        assertThat(stat.getCompletionRate()).isEqualByComparingTo("25.00");
        assertThat(stat.getProductClickRate()).isEqualByComparingTo("20.00");
        assertThat(stat.getAttributedPayAmount()).isEqualTo(Money.of(8800));
        VideoMaterialStatInfo otherStat = result.get(12L);
        assertThat(otherStat.getPlayPv()).isEqualTo(40L);
        assertThat(otherStat.getPlayUv()).isEqualTo(9L);
        assertThat(otherStat.getCompletionRate()).isEqualByComparingTo("50.00");
        assertThat(otherStat.getProductClickRate()).isEqualByComparingTo("25.00");
        assertThat(otherStat.getAttributedPayAmount()).isEqualTo(Money.of(9900));
        ArgumentCaptor<Map<String, Object>> filtersCaptor = ArgumentCaptor.forClass(Map.class);
        ArgumentCaptor<QuerySupport> queryCaptor = ArgumentCaptor.forClass(QuerySupport.class);
        verify(statSumDomain, times(2)).sumAcrossTables(eq(VideoMaterialDO.class), filtersCaptor.capture(),
                any(), any(), queryCaptor.capture());
        assertThat(queryCaptor.getValue().getField())
                .contains("COUNT(DISTINCT CASE WHEN event_type = 'SPU_VIDEO_PLAY' THEN visitor_id END) AS play_uv");
        assertThat(filtersCaptor.getAllValues()).extracting(filters -> filters.get("material_id"))
                .containsExactly(11L, 12L);
        assertThat(filtersCaptor.getAllValues()).allSatisfy(filters -> {
            assertThat(filters).containsEntry("user_id", 9L);
            assertThat(filters.get("material_id")).isInstanceOf(Long.class);
        });
    }

    @Test
    void materialStatsKeepZeroValuesWhenQueryHasNoData() {
        Map<Long, VideoMaterialStatInfo> result = domain.materialStats(9L, List.of(13L));

        assertThat(result).containsOnlyKeys(13L);
        assertThat(result.get(13L).getPlayPv()).isZero();
    }

    private BizCountMap row(Map<String, Object> values) {
        BizCountMap result = new BizCountMap();
        result.add(values);
        return result;
    }
}
