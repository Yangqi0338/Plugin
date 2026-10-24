package com.newzkl.platform.plugin.blockchain.infrastructure.adapt.api;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.sys.facade.IDictFacade;
import com.newzkl.platform.base.biz.sys.facade.model.DictRpcQuery;
import com.newzkl.platform.base.biz.sys.facade.model.DictRpcReq;
import com.newzkl.platform.base.common.ddd.model.enums.sys.DictEnum;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.BlockchainConfigApi;
import com.newzkl.platform.plugin.blockchain.facade.model.BlockchainConfigVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * {@code BlockchainConfigApi} 的跨域实现
 *
 * <p>经 {@link IDictFacade} 调 biz-sys 字典能力。Base 当前为单体, facade 实现与本类
 * 同上下文, 直接按接口注入即可; 将来拆服务时改为远程 consumer, 本类与领域层零改动</p>
 */
@Slf4j
@Component("blockchainConfigApi")
public class BlockchainConfigApiImpl implements BlockchainConfigApi {

    @RpcReference
    private IDictFacade dictFacade;

    @Override
    public BlockchainConfigVO queryConfig() {
        BlockchainConfigVO configVO = new BlockchainConfigVO();
        // 兜底: 未配置 = 场景全关 + 价 0, 读侧永不报错
        defaultFallback(configVO);
        try {
            String value = dictFacade.get(DictRpcQuery.of(DictEnum.Key.BLOCKCHAIN_CONFIG.getCode()));
            if (StrUtil.isNotBlank(value)) {
                configVO = JSONUtil.toBean(value, BlockchainConfigVO.class);
            }
        } catch (Exception e) {
            // 字典值损坏不能把配置读入口打挂: 记日志后按兜底值继续
            log.error("[blockchain][config] 区块链配置解析失败, 回退兜底值", e);
        }
        if (configVO == null) {
            configVO = new BlockchainConfigVO();
            defaultFallback(configVO);
        }
        // 存量/半截 JSON 缺开关字段时补 false, 保证读侧布尔恒非 null
        if (configVO.getSpuAudit() == null) {
            configVO.setSpuAudit(false);
        }
        if (configVO.getOrderPay() == null) {
            configVO.setOrderPay(false);
        }
        if (configVO.getLogisticsDelivery() == null) {
            configVO.setLogisticsDelivery(false);
        }
        return configVO;
    }

    @Override
    public void saveConfig(BlockchainConfigVO configVO) {
        dictFacade.set(DictRpcReq.of(DictEnum.Key.BLOCKCHAIN_CONFIG.getCode(), JSONUtil.toJsonStr(configVO)));
    }

    /**
     * 兜底值: 场景全关 + 价 0
     *
     * @param configVO 待填充的空对象
     */
    private void defaultFallback(BlockchainConfigVO configVO) {
        configVO.setSpuAudit(false);
        configVO.setOrderPay(false);
        configVO.setLogisticsDelivery(false);
        configVO.setChainPrice(0L);
    }
}
