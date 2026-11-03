package com.newzkl.platform.plugin.audit.action;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.application.goods.service.goods.GoodsQueryService;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.goods.res.spu.SpuAuditRes;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.audit.action.cmd.SpuAuditPassCommand;
import com.newzkl.platform.plugin.audit.action.cmd.SpuAuditRefuseCommand;
import com.newzkl.platform.plugin.audit.application.SpuAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * SPU审核控制器
 *
 * <p>提交/列表/详情/通过/拒绝/终止六端点统一在本插件, 本类只做参数接收与薄委托。</p>
 *
 * @author KC
 */
@RoleLimit(client = AccountEnum.Client.ADMIN)
@RestController("auditPluginSpuAuditController")
@RequestMapping("/audit/spu")
@RequiredArgsConstructor
public class SpuAuditController {

    private final SpuAuditService spuAuditService;
    private final SpuDomain spuDomain;
    private final GoodsQueryService goodsQueryService;

    /**
     * 供应商提交SPU审核
     *
     * @param spuId SPU主键
     * @return SPU主键
     */
    @RoleLimit(client = AccountEnum.Client.SUPPLIER)
    @PostMapping("/submit")
    public PlatformResult<Long> submit(@RequestParam("spuId") Long spuId) {
        return PlatformResult.success(spuAuditService.submit(spuId));
    }

    /**
     * 平台侧SPU审核列表
     *
     * <p>强制过滤审核态为 待审核/已通过/已拒绝, 排除 CUSTOM 未提交与 STOP 已终止两类可重编辑数据。
     * 出参为审核专用瘦出参 {@link SpuAuditRes}, 不带销量/销售额/SKU 列表等详情类冗余</p>
     *
     * @param query SPU查询条件
     * @return SPU审核出参分页
     */
    @PostMapping("/page")
    public PlatformResult<Page<SpuAuditRes>> page(@RequestBody SpuQuery query) {
        // 审核列表排除未提交态: 前端未指定审核态时兜底去 CUSTOM
        if (CollUtil.isEmpty(query.getAuditStateList())) {
            query.setAuditStateList(List.of(AuditEnum.State.AUDITING, AuditEnum.State.SUCCESS, AuditEnum.State.FAIL));
        }
        return PlatformResult.success(spuDomain.spuAuditPage(query));
    }

    /**
     * 平台侧SPU审核详情
     *
     * @param spuId SPU主键
     * @return SPU详情, 含SKU与属性等关联数据
     */
    @GetMapping("/detail")
    public PlatformResult<SpuVO> detail(@RequestParam("spuId") Long spuId) {
        return PlatformResult.success(goodsQueryService.spuVO(spuId, true));
    }

    /**
     * 平台侧SPU审核通过
     *
     * @param command SPU审核通过命令
     * @return 空
     */
    @PostMapping("/pass")
    public PlatformResult<String> pass(@Validated @RequestBody SpuAuditPassCommand command) {
        spuAuditService.pass(command.spuId(), command.skuSalePriceJson());
        return PlatformResult.success();
    }

    /**
     * 平台侧SPU审核拒绝
     *
     * @param command SPU审核拒绝命令
     * @return 空
     */
    @PostMapping("/refuse")
    public PlatformResult<String> refuse(@Validated @RequestBody SpuAuditRefuseCommand command) {
        spuAuditService.refuse(command.spuId(), command.reason());
        return PlatformResult.success();
    }

    /**
     * 平台侧终止SPU审核
     *
     * @param spuId SPU主键
     * @return 空
     */
    @PostMapping("/stop")
    public PlatformResult<String> stop(@RequestParam("spuId") Long spuId) {
        spuAuditService.stop(spuId);
        return PlatformResult.success();
    }
}
