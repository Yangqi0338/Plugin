package com.newzkl.platform.plugin.wxapp.action.controller;

import com.newzkl.platform.base.biz.store.application.service.StoreService;
import com.newzkl.platform.base.biz.store.model.res.StoreRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.plugin.wxapp.action.cmd.StoreIdCommand;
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

    /**
     * 门店详情
     *
     * @param command 门店ID命令
     * @return 门店详情
     */
    @PostMapping("/store")
    public PlatformResult<StoreRes> store(@RequestBody StoreIdCommand command) {
        return PlatformResult.success(storeService.store(command.storeId()));
    }
}
