package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.adapt.api.MmtHomeCurrentValueApi;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeRankDomain;
import com.newzkl.platform.plugin.bi.domain.support.MmtHomeMetrics;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.GoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.StoreGoodsSalesDO;
import com.newzkl.platform.plugin.bi.model.dto.MmtHomeScope;
import com.newzkl.platform.plugin.bi.model.dto.MmtHomeWindow;
import com.newzkl.platform.plugin.bi.model.dto.MmtSpuBrief;
import com.newzkl.platform.plugin.bi.model.dto.MmtStoreBrief;
import com.newzkl.platform.plugin.bi.model.enums.BiErrorCode;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtGoodsRankRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtStoreRankRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * MMT 首页商品与店铺排行领域实现
 */
@Service
@RequiredArgsConstructor
public class MmtHomeRankDomainImpl implements MmtHomeRankDomain {

    private static final int TOP_N = 5;

    private final BiStatSumDomain statSumDomain;

    private final MmtHomeCurrentValueApi currentValueApi;

    @Override
    public List<MmtGoodsRankRes> goodsTop5(MmtHomeScope scope, MmtHomeWindow window) {
        if (scope == null || CollUtil.isEmpty(scope.getChannelIds())) {
            return new ArrayList<>();
        }
        Map<String, Object> filters = new HashMap<>();
        filters.put("event_type", BiEventType.ADMIN_GOODS_SOLD.name());
        filters.put("channel_id", scope.getChannelIds());
        filters.put("member_order", true);
        QuerySupport query = new QuerySupport();
        query.addField("spu_id");
        query.addSumField("sales_count", "pay_amount");
        query.addField("COUNT(DISTINCT fact_id) AS order_count");
        query.addGroupField("spu_id");
        BizCountMap map = statSumDomain.sumAcrossTablesByTime(GoodsSalesDO.class, filters,
                window.getCurrentStartTime(), window.getCurrentEndTime(), query);
        if (CollUtil.isEmpty(map)) {
            return new ArrayList<>();
        }
        List<GoodsRow> rows = new ArrayList<>();
        long totalSalesCount = 0L;
        for (Map<String, Object> row : map) {
            Object spuIdValue = row.get("spu_id");
            if (spuIdValue == null) {
                continue;
            }
            GoodsRow goodsRow = new GoodsRow();
            goodsRow.spuId = MmtHomeMetrics.longOf(spuIdValue);
            goodsRow.salesCount = MmtHomeMetrics.intOf(row.get("sales_count"));
            goodsRow.salesAmount = MmtHomeMetrics.moneyOf(row.get("pay_amount"));
            goodsRow.orderCount = MmtHomeMetrics.intOf(row.get("order_count"));
            rows.add(goodsRow);
            totalSalesCount += goodsRow.salesCount;
        }
        rows.sort(Comparator.comparingInt((GoodsRow row) -> row.salesCount).reversed()
                .thenComparing((GoodsRow row) -> row.salesAmount.getCent(), Comparator.reverseOrder())
                .thenComparing(row -> row.spuId));
        List<GoodsRow> top = rows.subList(0, Math.min(TOP_N, rows.size()));
        List<Long> spuIds = top.stream().map(row -> row.spuId).toList();
        Map<Long, MmtSpuBrief> briefs = currentValueApi.spuBriefs(spuIds);
        List<MmtGoodsRankRes> result = new ArrayList<>(top.size());
        for (int i = 0; i < top.size(); i++) {
            GoodsRow row = top.get(i);
            MmtGoodsRankRes item = new MmtGoodsRankRes();
            item.setRank(i + 1);
            item.setSpuId(row.spuId);
            MmtSpuBrief brief = briefs == null ? null : briefs.get(row.spuId);
            if (brief != null) {
                item.setName(brief.getName());
                item.setImage(brief.getImage());
            }
            item.setSalesCount(row.salesCount);
            item.setOrderCount(row.orderCount);
            item.setSalesAmount(row.salesAmount);
            item.setSharePercent(MmtHomeMetrics.percent(BigDecimal.valueOf(row.salesCount),
                    BigDecimal.valueOf(totalSalesCount)));
            result.add(item);
        }
        return result;
    }

    @Override
    public List<MmtStoreRankRes> storeTop5(MmtHomeScope scope, MmtHomeWindow window, Long currentAccountId) {
        if (scope == null || CollUtil.isEmpty(scope.getStoreIds())) {
            return new ArrayList<>();
        }
        Map<String, Object> filters = new HashMap<>();
        filters.put("event_type", BiEventType.ADMIN_STORE_GOODS_SOLD.name());
        filters.put("store_id", scope.getStoreIds());
        filters.put("member_order", true);
        QuerySupport query = new QuerySupport();
        query.addField("store_id");
        query.addSumField("pay_amount", "sales_count");
        query.addField("COUNT(DISTINCT fact_id) AS order_count");
        query.addField("COUNT(*) AS row_count");
        query.addField("COUNT(pay_amount) AS amount_row_count");
        query.addGroupField("store_id");
        BizCountMap map = statSumDomain.sumAcrossTablesByTime(StoreGoodsSalesDO.class, filters,
                window.getCurrentStartTime(), window.getCurrentEndTime(), query);
        if (CollUtil.isEmpty(map)) {
            return new ArrayList<>();
        }
        List<StoreRow> rows = new ArrayList<>();
        for (Map<String, Object> row : map) {
            Object storeIdValue = row.get("store_id");
            if (storeIdValue == null) {
                continue;
            }
            long rowCount = MmtHomeMetrics.longOf(row.get("row_count"));
            long amountRowCount = MmtHomeMetrics.longOf(row.get("amount_row_count"));
            if (rowCount > amountRowCount) {
                ThrowsException.exception(BiErrorCode.MMT_HOME_DATA_UNAVAILABLE, "店铺成交金额");
            }
            StoreRow storeRow = new StoreRow();
            storeRow.storeId = MmtHomeMetrics.longOf(storeIdValue);
            storeRow.salesAmount = MmtHomeMetrics.moneyOf(row.get("pay_amount"));
            storeRow.salesCount = MmtHomeMetrics.intOf(row.get("sales_count"));
            storeRow.orderCount = MmtHomeMetrics.intOf(row.get("order_count"));
            rows.add(storeRow);
        }
        rows.sort(Comparator.comparingLong((StoreRow row) -> row.salesAmount.getCent()).reversed()
                .thenComparing((StoreRow row) -> row.salesCount, Comparator.reverseOrder())
                .thenComparing(row -> row.storeId));
        List<StoreRow> top = rows.subList(0, Math.min(TOP_N, rows.size()));
        List<Long> storeIds = top.stream().map(row -> row.storeId).toList();
        Map<Long, MmtStoreBrief> briefs = currentValueApi.storeBriefs(storeIds, currentAccountId);
        Map<Long, Integer> listedGoods = currentValueApi.listedGoodsCount(storeIds);
        Map<Long, Integer> memberCounts = currentValueApi.memberCount(storeIds);
        List<MmtStoreRankRes> result = new ArrayList<>(top.size());
        for (int i = 0; i < top.size(); i++) {
            StoreRow row = top.get(i);
            MmtStoreRankRes item = new MmtStoreRankRes();
            item.setRank(i + 1);
            item.setStoreId(row.storeId);
            MmtStoreBrief brief = briefs == null ? null : briefs.get(row.storeId);
            if (brief != null) {
                item.setStoreCode(brief.getStoreCode());
                item.setName(brief.getName());
                item.setLogo(brief.getLogo());
                item.setSelfOperated(brief.getSelfOperated());
            }
            item.setListedGoodsCount(listedGoods == null ? 0 : listedGoods.getOrDefault(row.storeId, 0));
            item.setMemberCount(memberCounts == null ? 0 : memberCounts.getOrDefault(row.storeId, 0));
            item.setSalesCount(row.salesCount);
            item.setOrderCount(row.orderCount);
            item.setSalesAmount(row.salesAmount);
            result.add(item);
        }
        return result;
    }

    private static class GoodsRow {
        private long spuId;
        private int salesCount;
        private int orderCount;
        private Money salesAmount;
    }

    private static class StoreRow {
        private long storeId;
        private int salesCount;
        private int orderCount;
        private Money salesAmount;
    }
}
