package com.newzkl.platform.plugin.blockchain.action.controller;

import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.blockchain.domain.BlockchainConfigDomain;
import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 区块链配置控制器
 *
 * <p>平台后台「系统设置-业务参数-区块链配置」页签, 上链场景勾选 + 上链价格</p>
 */
@RestController
@RequestMapping("/blockchain/config")
@RequiredArgsConstructor
@RoleLimit(client = AccountEnum.Client.ADMIN)
@FuncPermission("区块链配置")
public class PlatformConfigController {

    private final BlockchainConfigDomain blockchainConfigDomain;

    /**
     * 查询区块链配置
     *
     * @return 区块链配置, 未配置时开关全 false + 价格 0
     */
    @PostMapping("/query")
    @FuncPermission("区块链配置查询")
    public PlatformResult<BlockchainConfigVO> queryBlockchainConfig() {
        return PlatformResult.success(blockchainConfigDomain.queryConfig());
    }

    /**
     * 保存区块链配置
     *
     * @param configVO 区块链配置
     * @return 空结果
     */
    @PostMapping("/save")
    @FuncPermission("区块链配置保存")
    public PlatformResult<Void> saveBlockchainConfig(@RequestBody BlockchainConfigVO configVO) {
        blockchainConfigDomain.saveConfig(configVO);
        return PlatformResult.success();
    }
}
