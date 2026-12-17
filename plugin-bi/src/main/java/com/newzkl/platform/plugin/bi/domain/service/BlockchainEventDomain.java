package com.newzkl.platform.plugin.bi.domain.service;

import java.time.LocalDateTime;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.VerifyChannel;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.VerifyResult;

/**
 * 存证链事件写入领域服务
 *
 * <p>一个业务事实同时写平台端与供应商端两个统计投影; supplierId 为必填事实归属,
 * 缺失视为上游契约缺陷, 整次跳过。幂等键 eventId 由调用方传入, 同一事件的多表写入复用同一 eventId。
 * 枚举入参由消费端从消息码解析, 未知码/缺失在写入口径告警跳过。</p>
 */
public interface BlockchainEventDomain {

    /**
     * 存证上链: 平台端每条必写(存证总览/类型分布 + 首页概况/趋势), 端侧按归属角色路由
     * (供应商写供应商宽表; 渠道商按 bizType 归集写数据集宽表与明细快照, 其余角色仅平台端)
     *
     * @param accountType 归属角色码 (PurseEnum.User, 必填)
     * @param accountId   归属账号(必填, 数据归属)
     * @param evidenceId  存证记录主键(事实单据主键)
     * @param bizType     存证业务类型(必填)
     * @param occurredAt  业务真实发生时间
     * @param eventId     幂等键(调用方传入)
     * @param storeId     门店 id (门店级统计维度, 渠道商级/无门店语义为 null)
     * @param bizNo       存证业务编号 (明细快照追溯, 可空)
     * @param subject     展示快照原文 (block_evidence.subject 同源, 可空)
     */
    void onEvidenceOnChain(Integer accountType, Long accountId, Long evidenceId,
                           BizType bizType, LocalDateTime occurredAt, String eventId,
                           Long storeId, String bizNo, String subject);

    /**
     * 证书签发: 平台端 + 供应商端同时写
     *
     * @param supplierId 供应商账号(必填, 数据归属)
     * @param certId     证书主键(事实单据主键)
     * @param occurredAt 业务真实发生时间
     * @param eventId    幂等键(调用方传入)
     */
    void onCertificateIssued(Long supplierId, Long certId, LocalDateTime occurredAt, String eventId);

    /**
     * 核验查询: 平台端(总览+明细) + 供应商端(总览) 同时写
     *
     * @param supplierId 供应商账号(必填, 数据归属)
     * @param evidenceId 存证记录主键(事实单据主键)
     * @param channel    核验渠道(平台明细必填)
     * @param result     核验结果(必填)
     * @param occurredAt 业务真实发生时间
     * @param eventId    幂等键(调用方传入)
     */
    void onVerifyQueried(Long supplierId, Long evidenceId, VerifyChannel channel,
                         VerifyResult result, LocalDateTime occurredAt, String eventId);
}
