package com.newzkl.platform.plugin.blockchain.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 上链成功事件
 *
 * <p>存证记录回填 SUCCESS 后投递一条, 语义 = 该供应商该存证上链 +1,
 * 见 EvidenceDomainImpl#commitSuccess; 负载四字段即 BI 统计契约, 订阅方按 eventId 幂等</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BlockchainOnChainEvent implements Serializable {
    /**
     * 归属供应商账号
     * @ext 数据归属主体, 订阅方据此归集供应商端宽表行, 不再反查存证域
     */
    private Long supplierId;
    /**
     * 存证记录主键 (block_evidence.id)
     */
    private Long evidenceId;
    /**
     * 存证业务类型码
     * @ext EvidenceBizType 的 code, 订阅方按码归集类型维度
     */
    private Integer bizType;
    /**
     * 业务真实发生时间(上链成功时刻)
     */
    private LocalDateTime occurredAt;
}
