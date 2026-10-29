package com.newzkl.platform.plugin.blockchain.action.controller;

import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.blockchain.domain.SupplierBlockchainConfigDomain;
import com.newzkl.platform.plugin.blockchain.facade.model.SupplierConfigItemVO;
import com.newzkl.platform.plugin.blockchain.facade.model.SupplierConfigVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 供应商区块链配置控制器
 *
 * <p>供应商端「系统设置-平台功能开关」页签; 开关显隐取决于平台配置
 * (平台关的场景查询不返回, 前端不显示)</p>
 */
@RestController
@RequestMapping("/blockchain/supplier")
@RequiredArgsConstructor
@RoleLimit(client = AccountEnum.Client.SUPPLIER)
@FuncPermission("供应商区块链配置")
public class SupplierConfigController {

    private final SupplierBlockchainConfigDomain supplierBlockchainConfigDomain;

    /**
     * 查询供应商区块链配置 (合并平台配置)
     *
     * <p>仅平台开启的场景出现在列表中; 每项 = 场景 key + 供应商开关 + 上链价格</p>
     *
     * @return 配置项列表; 供应商未配置的开关 = false
     */
    @PostMapping("/queryConfig")
    @FuncPermission("供应商区块链配置查询")
    public PlatformResult<List<SupplierConfigItemVO>> queryConfig() {
        return PlatformResult.success(supplierBlockchainConfigDomain.querySupplierConfig(SecurityUtils.getAccountId()));
    }

    /**
     * 保存供应商区块链配置
     *
     * @param configVO 配置 (开关三字段, 平台未开启场景传 true 报参数异常)
     * @return 空结果
     */
    @PostMapping("/saveConfig")
    @FuncPermission("供应商区块链配置保存")
    public PlatformResult<Void> saveConfig(@RequestBody SupplierConfigVO configVO) {
        supplierBlockchainConfigDomain.saveSupplierConfig(SecurityUtils.getAccountId(), configVO);
        return PlatformResult.success();
    }
}
