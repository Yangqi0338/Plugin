package com.newzkl.platform.plugin.bi.application.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.plugin.bi.application.service.StoreDatasetService;
import com.newzkl.platform.plugin.bi.domain.adapt.api.StoreContextApi;
import com.newzkl.platform.plugin.bi.domain.service.DatasetStatDomain;
import com.newzkl.platform.plugin.bi.domain.service.StoreDisplayDomain;
import com.newzkl.platform.plugin.bi.model.dto.StoreBrief;
import com.newzkl.platform.plugin.bi.model.dto.StoreDisplayStoreDTO;
import com.newzkl.platform.plugin.bi.model.query.DatasetOverviewQuery;
import com.newzkl.platform.plugin.bi.model.query.DatasetRecordPageQuery;
import com.newzkl.platform.plugin.bi.model.query.DatasetStoreQuery;
import com.newzkl.platform.plugin.bi.model.query.DatasetTrendQuery;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetDynamicRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetRecordRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetSummaryRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetTrendRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 门店数据集应用服务实现: 登录渠道商注入 + 门店归属校验(fail-closed)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StoreDatasetServiceImpl implements StoreDatasetService {
    private final DatasetStatDomain datasetStatDomain;
    /**
     * 门店上下文出站端口: storeId 传值时校验名下归属
     */
    private final StoreContextApi storeContextApi;

    /**
     * 门店展示配置领域服务: 选中门店判定与数据集概要演示值叠加
     */
    private final StoreDisplayDomain storeDisplayDomain;

    @Override
    public List<DatasetSummaryRes> summary(DatasetStoreQuery query) {
        Long accountId = SecurityUtils.getAccountId();
        List<DatasetSummaryRes> res =
                datasetStatDomain.summary(accountId, validatedStoreId(accountId, query.getStoreId()));
        // 决策 2: 选中门店(或名下含选中门店的全量口径)叠加同一份演示值, 其余口径纯真实
        if (shouldOverlaySummary(accountId, query.getStoreId())) {
            res = storeDisplayDomain.overlayDatasetSummary(res);
        }
        return res;
    }

    @Override
    public List<DatasetTrendRes> trend(DatasetTrendQuery query) {
        Long accountId = SecurityUtils.getAccountId();
        return datasetStatDomain.trend(accountId, query.getDays(), validatedStoreId(accountId, query.getStoreId()));
    }

    @Override
    public DatasetOverviewRes detailOverview(DatasetOverviewQuery query) {
        Long accountId = SecurityUtils.getAccountId();
        return datasetStatDomain.overview(accountId, query.getDatasetType(), validatedStoreId(accountId, query.getStoreId()));
    }

    @Override
    public Page<DatasetRecordRes> detailPage(DatasetRecordPageQuery query) {
        Long accountId = SecurityUtils.getAccountId();
        long pageNum = query.getPageNum() == null || query.getPageNum() < 1 ? 1 : query.getPageNum();
        long pageSize = query.getPageSize() == null || query.getPageSize() < 1 ? 10 : query.getPageSize();
        return datasetStatDomain.page(accountId, query.getDatasetType(), validatedStoreId(accountId, query.getStoreId()), pageNum, pageSize);
    }

    @Override
    public List<DatasetDynamicRes> dynamic(DatasetStoreQuery query) {
        Long accountId = SecurityUtils.getAccountId();
        return datasetStatDomain.dynamic(accountId, validatedStoreId(accountId, query.getStoreId()));
    }

    /**
     * 门店归属校验 (fail-closed): 传入 storeId 不在当前渠道商名下直接拒绝, 防越权拉取他店数据
     *
     * @param accountId 当前登录渠道商
     * @param storeId   请求门店 id (可空)
     * @return 校验通过的门店 id (未传返回 null = 渠道商全部门店口径)
     */
    private Long validatedStoreId(Long accountId, Long storeId) {
        if (storeId == null) {
            return null;
        }
        List<StoreBrief> stores = storeContextApi.listByChannel(accountId);
        // 不在名下(含名下无门店)即拒绝; 原 isTrue 条件反相, 会让名下门店被拒、越权门店放行(fail-open)
        ThrowsException.isFalse(CollUtil.isNotEmpty(stores) && stores.stream().anyMatch(store -> storeId.equals(store.getStoreId())),
                BaseErrorCode.PARAM,
                "门店不属于当前渠道商");
        return storeId;
    }

    /**
     * 数据集概要是否叠加演示值
     *
     * <p>指定门店按选中门店判定; 全量口径(storeId 空)按渠道商名下门店与选中门店交集非空判定,
     * 交集非空时全量汇总叠加同一份演示值(决策 2)</p>
     *
     * @param accountId 当前登录渠道商
     * @param storeId   请求门店 id, 可空
     * @return 是否叠加
     */
    private boolean shouldOverlaySummary(Long accountId, Long storeId) {
        if (storeId != null) {
            return storeDisplayDomain.isSelectedStore(storeId);
        }
        List<StoreBrief> owned = storeContextApi.listByChannel(accountId);
        if (CollUtil.isEmpty(owned)) {
            return false;
        }
        Set<Long> ownedIds = owned.stream()
                .map(StoreBrief::getStoreId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        return storeDisplayDomain.listSelectedStores().stream()
                .map(StoreDisplayStoreDTO::getStoreId)
                .filter(Objects::nonNull)
                .anyMatch(ownedIds::contains);
    }
}
