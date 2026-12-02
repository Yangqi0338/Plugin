package com.newzkl.platform.plugin.activity.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.activity.application.service.CciActivityGoodsService;
import com.newzkl.platform.plugin.activity.model.query.CciActivityGoodsSelectQuery;
import com.newzkl.platform.plugin.activity.model.req.CciActivityGoodsListReq;
import com.newzkl.platform.plugin.activity.model.res.CciActivityGoodsSelectRes;
import com.newzkl.platform.plugin.activity.model.res.CciActivityGoodsShowRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.action.evidence.ChainEvidenceView;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 分销活动商品控制器
 *
 * <p>会员端浏览活动商品, 活动不可用返回空页不报错</p>
 *
 * @author noah
 */
@RestController
@RequestMapping("/cci/goods")
@RequiredArgsConstructor
@Slf4j
@FuncPermission(value = "CCI活动商品查询")
public class CciActivityGoodsController {
    private final CciActivityGoodsService cciActivityGoodsService;

    /**
     * MMT 后台选活动商品分页
     *
     * <p>装修选择商品弹窗用, 数据源为全部进行中活动的有效商品, 商品信息取铺货侧 (queryDistributions 同源) 并带活动ID</p>
     *
     * @param query 选品查询
     * @return 活动商品分页 (铺货侧富化信息)
     */
    @PostMapping("/select")
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.CHANNEL, AccountEnum.Client.MMT_CHANNEL})
    @ChainEvidenceView
    public PlatformResult<Page<CciActivityGoodsSelectRes>> select(@Valid @RequestBody CciActivityGoodsSelectQuery query) {
        return PlatformResult.success(cciActivityGoodsService.select(query));
    }

    /**
     * 按铺货 SPU 行 ID 集查 C 端展示行
     *
     * <p>活动专区商品卡批量取数, 剔除无效行, CCI 与佣金按第一代奖励配置计算并带活动ID;
     * 每行带当前用户已购标识 (支付过即算, 未登录恒 false) 供前端角标展示</p>
     *
     * @param req 铺货 SPU 行 ID 集入参
     * @return 展示行列表
     */
    @PostMapping("/listByIds")
    @ChainEvidenceView
    public PlatformResult<List<CciActivityGoodsShowRes>> listByIds(@Valid @RequestBody CciActivityGoodsListReq req) {
        return PlatformResult.success(cciActivityGoodsService.listByIds(req));
    }
}
