package com.newzkl.platform.plugin.bi.application.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.plugin.bi.application.service.StoreDatasetService;
import com.newzkl.platform.plugin.bi.domain.adapt.api.StoreContextApi;
import com.newzkl.platform.plugin.bi.domain.service.DatasetStatDomain;
import com.newzkl.platform.plugin.bi.model.dto.StoreBrief;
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

    @Override
    public List<DatasetSummaryRes> summary(DatasetStoreQuery query) {
        Long accountId = SecurityUtils.getAccountId();
        return datasetStatDomain.summary(accountId, validatedStoreId(accountId, query.getStoreId()));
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
        ThrowsException.isTrue(CollUtil.isNotEmpty(stores) && stores.stream().anyMatch(store -> storeId.equals(store.getStoreId())),
                BaseErrorCode.PARAM,
                "门店不属于当前渠道商");
        return storeId;
    }
}
