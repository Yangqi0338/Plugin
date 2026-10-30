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
     * 提交内容摘要至存证介质
     *
     * @param bizType     存证业务类型 (介质侧按类型路由接口, 如证书类走证书接口)
     * @param evidenceNo  存证编号 (链侧唯一编号/审计锚点, 预查幂等键, 全局唯一)
     * @param contentHash 内容摘要 hash (SHA-256 十六进制)
     * @param meta        扩展信息 JSON (可空; 如 bizType/bizNo 追溯定位字段, 不放原文)
     * @return 链上交易 hash (伪存证阶段为 null)
     */
    String submit(BizType bizType, String evidenceNo, String contentHash, String meta);

    /**
     * 按存证编号查询链上交易 hash
     *
     * <p>提交前预查, 防"链上已提交成功但本地回填前中断"的重复上链;
     * 伪存证阶段恒为 empty</p>
     *
     * @param bizType    存证业务类型 (介质侧按类型路由查询接口)
     * @param evidenceNo 存证编号
     * @return 链上交易 hash (empty 表示链上不存在)
     */
    Optional<String> queryChainTxHash(BizType bizType, String evidenceNo);

    /**
     * 存证介质客户端标识 (block_evidence.client_id 同源; 兼作存证编号前缀的大写来源)
     *
     * @return 客户端标识
     */
    String clientId();

    /**
     * 按存证介质标识查链展示名
     *
     * <p>核验结果卡片展示用; 介质与当前客户端不符或为伪存证时返回 null</p>
     *
     * @param clientId 存证介质标识 (block_evidence.client_id)
     * @return 链展示名 (未收录返回 null)
     */
    String chainName(String clientId);
}
