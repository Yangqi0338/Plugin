package com.newzkl.platform.plugin.ruleTemplate.action;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.ModelShopDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.query.ModelShopDataQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.ApplyModelShopReq;
import com.newzkl.platform.plugin.ruleTemplate.model.req.AuditModelShopReq;
import com.newzkl.platform.plugin.ruleTemplate.model.req.ModelShopUpdateReq;
import com.newzkl.platform.plugin.ruleTemplate.model.query.ModelShopQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.res.ModelShopDataRes;
import com.newzkl.platform.plugin.ruleTemplate.model.res.ModelShopRes;
import com.newzkl.platform.plugin.ruleTemplate.model.res.ModelShopStyleRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 样板店相关接口 (装修模板规则引擎)
 *
 * <p>从 biz-store 迁入, 端点路径与 HTTP 方法逐字保留。</p>
 */
@RestController("ruleTemplateModelShopController")
@RequestMapping("/modelShop")
@RequiredArgsConstructor
@Slf4j
public class ModelShopController {

    private final ModelShopDomain modelShopDomain;

    /**
     * 申请成为样板店
     */
    @PostMapping("/applyModelShop")
    public PlatformResult<Void> applyModelShop(@RequestBody ApplyModelShopReq req) {
        modelShopDomain.applyModelShop(req);
        return PlatformResult.success();
    }

    /**
     * 修改样板店
     */
    @PostMapping("/updateModelShop")
    public PlatformResult<Void> updateModelShop(@RequestBody ModelShopUpdateReq req) {
        modelShopDomain.updateModelShop(req);
        return PlatformResult.success();
    }

    /**
     * 审核样板店
     */
    @PostMapping("/auditModelShop")
    public PlatformResult<Void> auditModelShop(@RequestBody AuditModelShopReq req) {
        modelShopDomain.auditModelShop(req);
        return PlatformResult.success();
    }

    /**
     * 样板店分页
     */
    @PostMapping("/queryModelShopPage")
    public PlatformResult<Page<ModelShopRes>> queryModelShopPage(@RequestBody ModelShopQuery req) {
        if (SecurityUtils.getClient() != AccountEnum.Client.ADMIN && SecurityUtils.getClient() != AccountEnum.Client.MMT_CHANNEL) {
            req.setAuditState(AuditEnum.State.SUCCESS);
        }
        return PlatformResult.success(modelShopDomain.queryModelShopPage(req));
    }

    /**
     * 样板店数据
     */
    @PostMapping("/modelShopData")
    public PlatformResult<ModelShopDataRes> modelShopData(@RequestBody ModelShopDataQuery query) {
        return PlatformResult.success(modelShopDomain.modelShopData(query));
    }

    /**
     * 删除样板店
     */
    @GetMapping("/deleteModelShop")
    public PlatformResult<Void> deleteModelShop(@RequestParam(required = false) Long id) {
        modelShopDomain.deleteModelShop(id);
        return PlatformResult.success();
    }
}