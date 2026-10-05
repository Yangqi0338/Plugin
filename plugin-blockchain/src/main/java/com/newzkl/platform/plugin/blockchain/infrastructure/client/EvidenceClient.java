package com.newzkl.platform.plugin.blockchain.infrastructure.client;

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
     * 客户端标识 (落 block_evidence.client_id, 供追溯存证介质)
     *
     * @return 客户端标识
     */
    String clientId();

    /**
     * 提交内容 hash 到存证介质
     *
     * <p>伪存证阶段无实际提交(返回 null); 真链阶段返回链上交易 hash</p>
     *
     * @param bizNo       存证业务编号 (真链作客户侧唯一编号/审计锚点)
     * @param contentHash 内容摘要 hash
     * @param meta        扩展信息 JSON (可空; 追溯定位字段, 不放原文)
     * @return 链上交易 hash (伪存证阶段为 null)
     */
    String submit(String bizNo, String contentHash, String meta);
}
