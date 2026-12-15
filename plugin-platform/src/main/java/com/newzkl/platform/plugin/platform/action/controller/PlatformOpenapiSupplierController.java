package com.newzkl.platform.plugin.platform.action.controller;

import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.plugin.openapi.model.constants.Constants;
import com.newzkl.platform.plugin.openapi.model.util.DeveloperContextUtil;
import com.newzkl.platform.plugin.openapi.platform.constant.OpenapiConstants;
import com.newzkl.platform.plugin.openapi.platform.model.SupplierSpuApproveReq;
import com.newzkl.platform.plugin.platform.application.service.PlatformOpenapiSpuService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 开放平台供应商 SPU 审核接口
 *
 * <p>供 SCM 入口在 A 侧渠道审核后同步平台状态，并发布到租户专属市场。</p>
 *
 * @author KC
 */
@RestController("platformOpenapiSupplierController")
@RequestMapping(OpenapiConstants.API_BASE_PATH)
@RequiredArgsConstructor
public class PlatformOpenapiSupplierController {

    private final PlatformOpenapiSpuService spuService;

    /**
     * A 侧审核通过同步
     *
     * @param supplierId 供应商账号 ID
     * @param spuId      SPU ID
     * @return 是否成功
     */
    @PostMapping("/suppliers/{id}/spus/{spuId}/approve")
    public PlatformResult<Boolean> approve(@PathVariable("id") Long supplierId,
                                           @PathVariable("spuId") Long spuId,
                                           @RequestBody(required = false) SupplierSpuApproveReq request) {
        Long channelId = DeveloperContextUtil.get(Constants.ACCOUNT_ID, Long.class);
        java.util.Map<Long, String> skuSalePriceMap = request == null
                ? java.util.Map.of() : request.getSkuSalePriceMap();
        return PlatformResult.success(
                spuService.approveSupplierSpu(channelId, supplierId, spuId, skuSalePriceMap));
    }

    /**
     * A 侧审核通过后创建 P 侧零利润铺货记录
     *
     * @param supplierId 供应商账号 ID
     * @param spuId      SPU ID
     * @return 是否成功
     */
    @PostMapping("/suppliers/{id}/spus/{spuId}/store-goods")
    public PlatformResult<Boolean> createStoreGoods(@PathVariable("id") Long supplierId,
                                                    @PathVariable("spuId") Long spuId) {
        Long channelId = DeveloperContextUtil.get(Constants.ACCOUNT_ID, Long.class);
        return PlatformResult.success(spuService.createZeroProfitStoreGoods(channelId, supplierId, spuId));
    }

    /**
     * A 侧审核拒绝同步
     *
     * @param supplierId 供应商账号 ID
     * @param spuId      SPU ID
     * @param reason     拒绝原因
     * @return 是否成功
     */
    @PostMapping("/suppliers/{id}/spus/{spuId}/reject")
    public PlatformResult<Boolean> reject(@PathVariable("id") Long supplierId,
                                          @PathVariable("spuId") Long spuId,
                                          @RequestParam(value = "reason", required = false) String reason) {
        Long channelId = DeveloperContextUtil.get(Constants.ACCOUNT_ID, Long.class);
        return PlatformResult.success(spuService.rejectSupplierSpu(channelId, supplierId, spuId, reason));
    }
}
