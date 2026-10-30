package com.newzkl.platform.plugin.blockchain.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 存证核验事件
 *
 * <p>核验入口逐次投递一条, 通过(result=1)/拦截(result=2)同 tag, 见 EvidenceDomainImpl#verify;
 * 语义 = 该供应商该存证核验查询 +1 (含拦截), 订阅方按 eventId 幂等</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BlockchainVerifyEvent implements Serializable {
    /**
     * 数据归属供应商账号 (存证记录 accountId, 非核验登录人)
     */
    private Long supplierId;
    /**
     * 存证记录主键 (block_evidence.id)
     */
    private Long evidenceId;
    /**
     * 核验渠道码 (2 供应商核验 / 4 监管审计, 按登录身份解析; 扫码/API 入口落地后扩展)
     */
    private Integer channel;
    /**
     * 核验结果码 (1 通过 / 2 异常拦截)
     */
    private Integer result;
    /**
     * 业务真实发生时间(核验发起时刻)
     */
    private LocalDateTime occurredAt;
}
