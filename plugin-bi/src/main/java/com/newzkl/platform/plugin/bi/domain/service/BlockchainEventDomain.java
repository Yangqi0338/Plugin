package com.newzkl.platform.plugin.bi.domain.service;

import java.time.LocalDateTime;

/**
 * 存证链事件写入领域服务
 *
 * <p>一个业务事实同时写平台端与供应商端两个统计投影; supplierId 为必填事实归属,
 * 缺失视为上游契约缺陷, 整次跳过。幂等键 eventId 由调用方传入, 同一事件的多表写入复用同一 eventId。</p>
 */
public interface BlockchainEventDomain {

    /**
     * 存证上链: 平台端 + 供应商端同时写
     *
     * @param supplierId 供应商账号(必填, 数据归属)
     * @param evidenceId 存证记录主键(事实单据主键)
     * @param bizType    存证业务类型码
     * @param occurredAt 业务真实发生时间
     * @param eventId    幂等键(调用方传入)
     */
    void onEvidenceOnChain(Long supplierId, Long evidenceId, Integer bizType,
                           LocalDateTime occurredAt, String eventId);

    /**
     * 证书签发: 平台端 + 供应商端同时写
     *
     * @param supplierId 供应商账号(必填, 数据归属)
     * @param certId     证书主键(事实单据主键)
     * @param occurredAt 业务真实发生时间
     * @param eventId    幂等键(调用方传入)
     */
    void onCertificateIssued(Long supplierId, Long certId,
                             LocalDateTime occurredAt, String eventId);

    /**
     * 核验查询: 平台端(总览+明细) + 供应商端(总览) 同时写
     *
     * @param supplierId 供应商账号(必填, 数据归属)
     * @param evidenceId 存证记录主键(事实单据主键)
     * @param channel    核验渠道码(1~4, 平台明细必填)
     * @param result     核验结果码(1 通过 / 2 异常拦截, 必填)
     * @param occurredAt 业务真实发生时间
     * @param eventId    幂等键(调用方传入)
     */
    void onVerifyQueried(Long supplierId, Long evidenceId, Integer channel,
                         Integer result, LocalDateTime occurredAt, String eventId);
}
