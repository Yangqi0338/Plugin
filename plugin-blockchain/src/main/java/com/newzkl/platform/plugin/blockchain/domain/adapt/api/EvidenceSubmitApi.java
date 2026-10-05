package com.newzkl.platform.plugin.blockchain.domain.adapt.api;

/**
 * 存证提交出站端口
 *
 * <p>domain 对存证介质的抽象, infra 以 {@code EvidenceClient} 实现; 真链切换只换 infra 实现</p>
 *
 * @author noah
 */
public interface EvidenceSubmitApi {

    /**
     * 提交内容摘要至存证介质
     *
     * @param bizNo       存证业务编号 (真链作客户侧唯一编号/审计锚点)
     * @param contentHash 内容摘要 hash (SHA-256 十六进制)
     * @param meta        扩展信息 JSON (可空; 如 tag/bizType 追溯定位字段, 不放原文)
     * @return 链上交易 hash (伪存证阶段为 null)
     */
    String submit(String bizNo, String contentHash, String meta);
}
