package com.newzkl.platform.plugin.platform.action.controller;

import com.newzkl.platform.plugin.openapi.platform.constant.OpenapiConstants;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.plugin.platform.application.service.impl.PlatformSpuPriceServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;

import java.beans.PropertyEditorSupport;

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

    @InitBinder
    void bindPrice(WebDataBinder binder) {
        binder.registerCustomEditor(Money.class, new PropertyEditorSupport() {
            @Override
            public void setAsText(String text) {
                setValue(Money.of(text));
            }
        });
    }

    /**
     * 统一设置商品的平台销售价
     *
     * @param spuId 商品 ID
     * @param price 平台销售价（元）
     * @return 设置结果
     */
    @PostMapping("/{spuId}/platform-price")
    public PlatformResult<Void> setPlatformPrice(@PathVariable Long spuId,
                                                 @RequestParam Money price) {
        spuPriceService.setPlatformSalePrice(spuId, price);
        return PlatformResult.success();
    }

    /**
     * 设置商品的渠道销售价
     *
     * @param spuId 商品 ID
     * @param price 渠道销售价（元）
     * @return 设置结果
     */
    @PostMapping("/{spuId}/channel-price")
    public PlatformResult<Void> setChannelPrice(@PathVariable Long spuId,
                                                 @RequestParam Money price) {
        spuPriceService.setChannelSalePrice(spuId, price);
        return PlatformResult.success();
    }

    /**
     * 查询商品展示价
     *
     * @param spuId    商品 ID
     * @param clientId 客户 ID，留空时使用总平台视角
     * @return 商品展示价（元）
     */
    @GetMapping("/{spuId}/display-price")
    public PlatformResult<Money> displayPrice(@PathVariable Long spuId,
                                             @RequestParam(required = false) Long clientId) {
        return PlatformResult.success(spuPriceService.queryDisplayPrice(spuId, clientId));
    }
}
