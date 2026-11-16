package com.newzkl.platform.plugin.blockchain.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;

import java.util.Optional;

/**
 * 存证提交出站端口
 * @author noah
 */
public interface EvidenceSubmitApi {

    /**
     * 提交内容摘要至存证介质 (meta 可空, 不放原文; 伪存证阶段返回确定性伪造 hash 与伪区块高度)
     *
     * @return 提交结果 (链上交易 hash + 区块高度, 高度介质未返回时为 null)
     */
    EvidenceSubmitResult submit(BizType bizType, String evidenceNo, String contentHash, String meta);

    /**
     * 按存证编号查询链上交易 hash (提交前预查防重复上链; empty 表示链上不存在, 伪存证提交后按提交记录命中)
     */
    Optional<String> queryChainTxHash(BizType bizType, String evidenceNo);

    /**
     * 存证介质客户端标识 (block_evidence.client_id 同源; 兼作存证编号前缀的大写来源)
     */
    String clientId();

    /**
     * 按存证介质标识查链展示名 (核验卡片展示用; 未收录返回 null, 伪存证仿真真链返回同值)
     */
    String chainName(String clientId);
}
