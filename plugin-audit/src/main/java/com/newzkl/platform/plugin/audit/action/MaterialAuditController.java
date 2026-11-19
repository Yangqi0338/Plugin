package com.newzkl.platform.plugin.audit.action;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.facade.model.MaterialVideoVO;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.audit.action.cmd.MaterialAuditPassCommand;
import com.newzkl.platform.plugin.audit.action.cmd.MaterialAuditRefuseCommand;
import com.newzkl.platform.plugin.audit.application.MaterialAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 视频素材审核控制器
 *
 * @author KC
 */
@RoleLimit(client = AccountEnum.Client.ADMIN)
@RestController("auditPluginMaterialAuditController")
@RequestMapping("/audit/material")
@RequiredArgsConstructor
public class MaterialAuditController {

    private final MaterialAuditService materialAuditService;

    /**
     * 分页查询素材审核数据
     *
     * @param command 查询条件
     * @return 审核分页
     */
    @PostMapping("/page")
    public PlatformResult<Page<MaterialVideoVO>> page(@RequestBody MaterialQuery command) {
        return PlatformResult.success(materialAuditService.page(command));
    }

    /**
     * 查询素材审核详情
     *
     * @param materialId 素材主键
     * @return 审核详情
     */
    @GetMapping("/detail")
    public PlatformResult<MaterialVideoVO> detail(@RequestParam Long materialId) {
        return PlatformResult.success(materialAuditService.detail(materialId));
    }

    /**
     * 通过素材审核
     *
     * @param command 素材主键
     * @return 空结果
     */
    @PostMapping("/pass")
    public PlatformResult<Void> pass(@Validated @RequestBody MaterialAuditPassCommand command) {
        materialAuditService.pass(command.materialId());
        return PlatformResult.success();
    }

    /**
     * 拒绝素材审核
     *
     * @param command 素材主键与拒绝原因
     * @return 空结果
     */
    @PostMapping("/refuse")
    public PlatformResult<Void> refuse(@Validated @RequestBody MaterialAuditRefuseCommand command) {
        materialAuditService.refuse(command.materialId(), command.reason());
        return PlatformResult.success();
    }
}
