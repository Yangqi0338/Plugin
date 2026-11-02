package com.newzkl.platform.plugin.blockchain.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;

import java.util.Optional;

/**
 * 存证提交出站端口
 *
 * <p>domain 对存证介质的抽象, infra 以 {@code EvidenceClient} 实现; 真链切换只换 infra 实现</p>
 *
 * @author noah
 */
public interface EvidenceSubmitApi {

    /**
     * 提交内容摘要至存证介质 (meta 可空, 不放原文; 伪存证阶段返回 null)
     */
    String submit(BizType bizType, String evidenceNo, String contentHash, String meta);

    /**
     * 按存证编号查询链上交易 hash (提交前预查防重复上链; empty 表示链上不存在, 伪存证恒 empty)
     */
    Optional<String> queryChainTxHash(BizType bizType, String evidenceNo);

    /**
     * 存证介质客户端标识 (block_evidence.client_id 同源; 兼作存证编号前缀的大写来源)
     */
    String clientId();

    /**
     * 按存证介质标识查链展示名 (核验卡片展示用; 未收录/伪存证返回 null)
     */
    String chainName(String clientId);
}
