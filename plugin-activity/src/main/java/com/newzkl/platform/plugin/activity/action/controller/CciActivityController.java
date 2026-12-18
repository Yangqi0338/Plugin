package com.newzkl.platform.plugin.activity.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.action.evidence.ChainEvidenceView;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.activity.application.service.CciActivityService;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityAggregateDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciChannelGoodsDTO;
import com.newzkl.platform.plugin.activity.model.query.CciActivityQuery;
import com.newzkl.platform.plugin.activity.model.query.CciChannelGoodsQuery;
import com.newzkl.platform.plugin.activity.model.req.CciActivitySaveReq;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * CCI 分销活动控制器 (管理端)
 *
 * <p>运营侧创建/编辑/状态流转活动, 选品自渠道商已选 SPU; 等级/奖项名称默认值
 * 读 /admin/config/cciActivityConfigGet (plans/01), 活动保存页面值落活动级覆盖</p>
 *
 * @author noah
 */
@RestController
@RequestMapping("/cci/activity")
@RequiredArgsConstructor
@Slf4j
@FuncPermission(value = "CCI分销活动")
public class CciActivityController {

    private final CciActivityService cciActivityService;

    /**
     * 活动分页
     *
     * @param query 活动查询
     * @return 活动分页 (含有效商品数)
     */
    @PostMapping("/page")
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.CHANNEL, AccountEnum.Client.MMT_CHANNEL})
    @FuncPermission(value = "CCI分销活动分页")
    public PlatformResult<Page<CciActivityDTO>> page(@RequestBody CciActivityQuery query) {
        return PlatformResult.success(cciActivityService.page(query));
    }

    /**
     * 活动详情
     *
     * <p>商品行按存证三元组 (GOODS_AUDIT + SUPPLIER + spuId) 注入 chain 展示对象</p>
     *
     * @param id 活动ID
     * @return 活动聚合 (活动 + 奖励 5 行 + 有效商品集)
     */
    @GetMapping("/detail/{id}")
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.CHANNEL, AccountEnum.Client.MMT_CHANNEL})
    @FuncPermission(value = "CCI分销活动详情")
    @ChainEvidenceView
    public PlatformResult<CciActivityAggregateDTO> detail(@PathVariable("id") Long id) {
        return PlatformResult.success(cciActivityService.detail(id));
    }

    /**
     * 新建活动
     *
     * @param req 保存入参
     * @return 新活动ID
     */
    @PostMapping("/create")
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.CHANNEL, AccountEnum.Client.MMT_CHANNEL})
    @FuncPermission(value = "新建CCI分销活动")
    public PlatformResult<Long> create(@Valid @RequestBody CciActivitySaveReq req) {
        return PlatformResult.success(cciActivityService.create(req));
    }

    /**
     * 编辑活动
     *
     * @param req 保存入参 (id 必带)
     * @return 操作结果
     */
    @PostMapping("/update")
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.CHANNEL, AccountEnum.Client.MMT_CHANNEL})
    @FuncPermission(value = "编辑CCI分销活动")
    public PlatformResult<Object> update(@Valid @RequestBody CciActivitySaveReq req) {
        cciActivityService.update(req);
        return PlatformResult.success();
    }

    /**
     * 暂停活动
     *
     * @param id 活动ID
     * @return 操作结果
     */
    @PostMapping("/pause")
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.CHANNEL, AccountEnum.Client.MMT_CHANNEL})
    @FuncPermission(value = "暂停CCI分销活动")
    public PlatformResult<Object> pause(@RequestParam("id") Long id) {
        cciActivityService.pause(id);
        return PlatformResult.success();
    }

    /**
     * 恢复活动
     *
     * @param id 活动ID
     * @return 操作结果
     */
    @PostMapping("/resume")
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.CHANNEL, AccountEnum.Client.MMT_CHANNEL})
    @FuncPermission(value = "恢复CCI分销活动")
    public PlatformResult<Object> resume(@RequestParam("id") Long id) {
        cciActivityService.resume(id);
        return PlatformResult.success();
    }

    /**
     * 作废活动
     *
     * @param id 活动ID
     * @return 操作结果
     */
    @PostMapping("/invalid")
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.CHANNEL, AccountEnum.Client.MMT_CHANNEL})
    @FuncPermission(value = "作废CCI分销活动")
    public PlatformResult<Object> invalid(@RequestParam("id") Long id) {
        cciActivityService.invalid(id);
        return PlatformResult.success();
    }

    /**
     * 选品分页 (渠道商已选 SPU)
     *
     * @param query 选品查询
     * @return 已选 SPU 分页 (含是否已在活动标记)
     */
    @PostMapping("/goods/selectPage")
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.CHANNEL, AccountEnum.Client.MMT_CHANNEL})
    @FuncPermission(value = "CCI分销选品分页")
    public PlatformResult<Page<CciChannelGoodsDTO>> goodsSelectPage(@Valid @RequestBody CciChannelGoodsQuery query) {
        return PlatformResult.success(cciActivityService.channelGoods(query));
    }
}
