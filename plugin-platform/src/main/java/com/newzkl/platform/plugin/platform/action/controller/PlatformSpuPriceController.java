package com.newzkl.platform.plugin.platform.action.controller;

import com.newzkl.platform.plugin.openapi.platform.constant.OpenapiConstants;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.plugin.platform.application.service.impl.PlatformSpuPriceServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * SPU 价格管理接口 (仅总平台可用)
 *
 * @author KC
 */
@RestController
@RequestMapping(OpenapiConstants.API_BASE_PATH + "/platform/spus")
@RequiredArgsConstructor
public class PlatformSpuPriceController {

    private final PlatformSpuPriceServiceImpl spuPriceService;

    /**
     * 总平台设置平台销售价 (platformSalePrice)
     */
    @PostMapping("/{spuId}/platform-price")
    public PlatformResult<Void> setPlatformPrice(@PathVariable Long spuId,
                                                 @RequestParam long price) {
        spuPriceService.setPlatformSalePrice(spuId, price);
        return PlatformResult.success();
    }

    /**
     * 渠道平台设置渠道销售价 (salePrice)
     */
    @PostMapping("/{spuId}/channel-price")
    public PlatformResult<Void> setChannelPrice(@PathVariable Long spuId,
                                                 @RequestParam long price) {
        spuPriceService.setChannelSalePrice(spuId, price);
        return PlatformResult.success();
    }

    /**
     * 查询对外展示价 (clientId 为空 = 总平台视角)
     */
    @GetMapping("/{spuId}/display-price")
    public PlatformResult<Long> displayPrice(@PathVariable Long spuId,
                                             @RequestParam(required = false) Long clientId) {
        return PlatformResult.success(spuPriceService.queryDisplayPrice(spuId, clientId));
    }
}
