package com.newzkl.platform.plugin.platform.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.plugin.openapi.model.constants.Constants;
import com.newzkl.platform.plugin.openapi.model.util.DeveloperContextUtil;
import com.newzkl.platform.plugin.openapi.platform.constant.OpenapiConstants;
import com.newzkl.platform.plugin.openapi.platform.model.SpuPageReq;
import com.newzkl.platform.plugin.openapi.platform.model.SpuSelectReq;
import com.newzkl.platform.plugin.openapi.platform.model.SupplierSpuEditReq;
import com.newzkl.platform.plugin.platform.application.service.PlatformOpenapiSpuService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 渠道供应商商品开放接口
 *
 * @author KC
 */
@RestController("platformOpenapiSpuController")
@RequestMapping(OpenapiConstants.API_BASE_PATH + OpenapiConstants.SpuAPI.BASE)
@RequiredArgsConstructor
public class PlatformOpenapiSpuController {

    private final PlatformOpenapiSpuService spuService;

    /**
     * 查询当前渠道租户供应商待审核商品
     *
     * @param request 分页与商品筛选条件
     * @return 待审核商品分页
     */
    @PostMapping(OpenapiConstants.SpuAPI.SUPPLIER_PENDING_PAGE)
    public PlatformResult<Page<ApiSpuDetailVO>> supplierPendingPage(@Valid @RequestBody SpuPageReq request) {
        Long channelId = DeveloperContextUtil.get(Constants.ACCOUNT_ID, Long.class);
        return PlatformResult.success(spuService.supplierPendingPage(channelId, request));
    }

    /**
     * 查询当前渠道租户自有供应商商品和授权商品
     *
     * @param request 分页与商品筛选条件
     * @return 可选商品分页
     */
    @PostMapping(OpenapiConstants.SpuAPI.SUPPLIER_PAGE)
    public PlatformResult<Page<ApiSpuDetailVO>> supplierPage(@Valid @RequestBody SpuPageReq request) {
        Long channelId = DeveloperContextUtil.get(Constants.ACCOUNT_ID, Long.class);
        return PlatformResult.success(spuService.supplierPage(channelId, request));
    }

    /**
     * 将商品加入当前渠道租户的选品
     *
     * @param request 商品 SPU ID 集合
     * @return 操作成功标记
     */
    @PostMapping(OpenapiConstants.SpuAPI.SELECT)
    public PlatformResult<Boolean> select(@Valid @RequestBody SpuSelectReq request) {
        Long channelId = DeveloperContextUtil.get(Constants.ACCOUNT_ID, Long.class);
        spuService.select(channelId, request);
        return PlatformResult.success(Boolean.TRUE);
    }

    /**
     * A 侧审核通过的商品修改同步
     *
     * @param supplierId 供应商账号 ID
     * @param spuId      SPU ID
     * @param request    修改数据
     * @return 是否成功
     */
    @PostMapping(OpenapiConstants.SupplierAPI.EDIT_SPU)
    public PlatformResult<Boolean> syncEdit(@PathVariable("id") Long supplierId,
                                            @PathVariable("spuId") Long spuId,
                                            @RequestBody SupplierSpuEditReq request) {
        Long channelId = DeveloperContextUtil.get(Constants.ACCOUNT_ID, Long.class);
        request.setSupplierId(supplierId);
        request.setSpuId(spuId);
        return PlatformResult.success(spuService.syncSupplierSpuEdit(channelId, request));
    }
}
