package com.newzkl.platform.plugin.blockchain.infrastructure.client;

import com.newzkl.platform.plugin.blockchain.domain.adapt.api.EvidenceSubmitResult;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;

/**
 * 存证底层客户端 SPI (内部)
 *
 * <p>抽象"把内容 hash 提交到存证介质"这一步。实现类按
 * {@code blockchain.evidence.chain.provider} 条件装配 (mysql=伪存证默认 / ckc=中国知链),
 * 换链只增删实现类, 调用方与上层 domain 零改动</p>
 *
 * @author noah
 */
public interface EvidenceClient {

    /**
     * 客户端标识 (落 block_evidence.client_id 供追溯存证介质; 兼作存证编号前缀的大写来源)
     */
    String clientId();

    /**
     * 链展示名 (核验结果卡片展示用; 伪存证不出链返回 null)
     */
    String chainName();

    /**
     * 提交内容 hash 到存证介质 (伪存证返回确定性伪造交易 hash; 真链按业务类型路由介质侧接口)
     *
     * @return 提交结果 (链上交易 hash + 区块高度, 高度介质未返回时为 null)
     */
    EvidenceSubmitResult submit(BizType bizType, String evidenceNo, String contentHash, String meta);

    /**
     * 按存证编号查询链上交易 hash (提交前预查防中断后重复上链; empty=链上不存在)
     */
    default java.util.Optional<String> queryChainTxHash(BizType bizType, String evidenceNo) {
        return java.util.Optional.empty();
    }
}
