package com.newzkl.platform.plugin.scm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.facade.ApiCategoryVO;
import com.newzkl.platform.base.common.ddd.facade.ApiChannelSpuRelationVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.scm.model.PalletCategoryQuery;
import com.newzkl.platform.plugin.scm.model.PalletSpuQuery;
import com.newzkl.platform.plugin.scm.service.PalletGoodsService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 货盘选品控制器（platform 渠道）
 *
 * <p>对接 platform openapi，提供与 plugin-hdh 一致的货盘选品接口</p>
 *
 * @author KC
 */
@RestController("platformPalletController")
@RequestMapping("/api/platform/pallet")
@RequiredArgsConstructor
public class PalletController {

    private final PalletGoodsService palletGoodsService;

    /**
     * 货盘 SPU 分页查询 (仅平台角色)
     *
     * @param spuQuery 查询条件
     * @return SPU 分页
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    @PostMapping("/spu/palletSpuPage")
    public PlatformResult<Page<ApiChannelSpuRelationVO>> palletSpuPage(@RequestBody @Validated PalletSpuQuery spuQuery) {
        return PlatformResult.success(palletGoodsService.palletSpuPage(spuQuery));
    }

    /**
     * 货盘 SPU 详情 (仅平台角色)
     *
     * @param spuQuery 查询条件 (需 outSpuId)
     * @return SPU 详情
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    @PostMapping("/spu/palletSpu")
    public PlatformResult<ApiSpuDetailVO> palletSpu(@RequestBody PalletSpuQuery spuQuery) {
        return PlatformResult.success(palletGoodsService.palletSpu(spuQuery));
    }

    /**
     * 货盘分类列表
     *
     * @param categoryQuery 查询条件
     * @return 分类列表
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    @PostMapping("/category/palletCategoryList")
    public PlatformResult<List<ApiCategoryVO>> palletCategoryList(@RequestBody @Validated PalletCategoryQuery categoryQuery) {
        return PlatformResult.success(palletGoodsService.palletCategoryList(categoryQuery));
    }
}
