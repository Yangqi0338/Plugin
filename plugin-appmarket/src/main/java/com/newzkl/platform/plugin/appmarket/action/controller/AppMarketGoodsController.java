package com.newzkl.platform.plugin.appmarket.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.action.evidence.ChainEvidenceView;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketGoodsDomain;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketGoodsSelectQuery;
import com.newzkl.platform.plugin.appmarket.model.req.AppMarketGoodsCardListReq;
import com.newzkl.platform.plugin.appmarket.model.res.AppMarketGoodsCardRes;
import com.newzkl.platform.plugin.appmarket.model.res.AppMarketGoodsSelectRes;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 应用市场商品控制器
 *
 * <p>装修选品 (管理端) 与 C 端商品卡查询; 数据口径为「应用 × 铺货 SPU 行」,
 * 同一商品被多个应用选中时各自成行</p>
 *
 * @author noah
 */
@RestController
@RequestMapping("/appmarket/goods")
@RequiredArgsConstructor
public class AppMarketGoodsController {

    private final AppMarketGoodsDomain appMarketGoodsDomain;

    /**
     * 装修选品分页
     *
     * <p>MMT 后台装修选品弹窗用, 数据源为启用且已生效应用的商品配置,
     * 商品信息取铺货侧并带应用信息; 同一铺货行多个应用时出多行</p>
     *
     * @param query 选品查询
     * @return 选品行分页
     */
    @PostMapping("/select")
    @FuncPermission(value = "应用市场商品选品", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL, AccountEnum.Client.CHANNEL})
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL, AccountEnum.Client.CHANNEL})
    @ChainEvidenceView
    public PlatformResult<Page<AppMarketGoodsSelectRes>> select(@Valid @RequestBody AppMarketGoodsSelectQuery query) {
        return PlatformResult.success(appMarketGoodsDomain.select(query));
    }

    /**
     * C 端商品卡批量查询
     *
     * <p>按页面保存的「应用 × 铺货行」卡片清单批量取数, 剔除无效行; 角标按所属应用奖励配置与
     * 当前用户在该应用下的已购状态计算 (未购报单者, 已购直推), CCI 为只读换算的预算数量;
     * 行内带下单上下文 bizType/bizParam, 前端下单原样回传</p>
     *
     * @param req 商品卡片查询项列表
     * @return 商品卡行列表, 顺序与入参一致
     */
    @PostMapping("/listByIds")
    @ChainEvidenceView
    public PlatformResult<List<AppMarketGoodsCardRes>> listByIds(@Valid @RequestBody AppMarketGoodsCardListReq req) {
        return PlatformResult.success(appMarketGoodsDomain.listCards(req.getItems()));
    }
}
