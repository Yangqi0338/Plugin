package com.newzkl.platform.plugin.scm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.openapi.platform.model.SpuPageReq;
import com.newzkl.platform.plugin.openapi.platform.model.SpuSelectReq;
import com.newzkl.platform.plugin.scm.service.PalletGoodsService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 渠道供应商审核与选品
 *
 * @author KC
 */
@RestController("platformPalletController")
@RequestMapping("/platform/pallet")
@RequiredArgsConstructor
public class PalletController {

    private final PalletGoodsService palletGoodsService;

    /**
     * 查询当前渠道租户供应商待审核商品
     *
     * @param request 分页筛选条件
     * @return 待审核商品分页
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    @PostMapping("/spu/supplierPendingPage")
    public PlatformResult<Page<ApiSpuDetailVO>> supplierPendingSpuPage(
            @RequestBody @Validated SpuPageReq request) {
        return PlatformResult.success(palletGoodsService.supplierPendingSpuPage(request));
    }

    /**
     * 查询当前渠道租户自有供应商及授权商品
     *
     * @param request 分页筛选条件
     * @return 可选商品分页
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    @PostMapping("/spu/supplierSpuPage")
    public PlatformResult<Page<ApiSpuDetailVO>> supplierSpuPage(@RequestBody @Validated SpuPageReq request) {
        return PlatformResult.success(palletGoodsService.supplierSpuPage(request));
    }

    /**
     * 将商品加入当前渠道选品
     *
     * @param request 商品 SPU ID 集合
     * @return 操作成功标记
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    @PostMapping("/spu/select")
    public PlatformResult<Boolean> selectSupplierSpus(@RequestBody @Validated SpuSelectReq request) {
        return PlatformResult.success(palletGoodsService.selectSupplierSpus(request));
    }
}
