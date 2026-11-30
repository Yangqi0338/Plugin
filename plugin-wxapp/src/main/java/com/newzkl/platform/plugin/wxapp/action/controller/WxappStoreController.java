package com.newzkl.platform.plugin.wxapp.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.application.service.StoreService;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.res.StoreRes;
import com.newzkl.platform.base.biz.store.model.res.StoreSearchRes;
import com.newzkl.platform.base.common.core.model.properties.SysProperties;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序门店接口
 */
@RestController
@RequestMapping("/wxapi/store")
@RequiredArgsConstructor
public class WxappStoreController {

    private final StoreService storeService;
    private final StoreDomain storeDomain;

    /**
     * 门店分页搜索
     *
     * @param query 查询条件
     * @return 门店搜索分页
     */
    @PostMapping("/storeSearchPage")
    public PlatformResult<Page<StoreSearchRes>> storeSearchPage(@RequestBody StoreQuery query) {
        return PlatformResult.success(storeDomain.storeSearchPage(query));
    }


    /**
     * 门店详情
     *
     * @return 门店详情
     */
    @PostMapping("/store")
    public PlatformResult<StoreRes> store() {
        return PlatformResult.success(storeService.store(SysProperties.officialChannelId));
    }
}
