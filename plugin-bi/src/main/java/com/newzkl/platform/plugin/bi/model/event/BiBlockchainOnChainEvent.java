package com.newzkl.platform.plugin.bi.model.event;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 上链成功事件
 *
 * <p>BI 侧镜像 blockchain 域的 {@code BlockchainOnChainEvent}, 只保留统计需要的字段, 按字段名反序列化;
 * 一条消息等价于该供应商该存证上链 +1, 按 eventId 幂等</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiBlockchainOnChainEvent implements Serializable {

    /**
     * 归属供应商账号
     * @ext 数据归属主体, 消费侧据此归集供应商端宽表行, 不再反查存证域
     */
    private Long supplierId;

    /**
     * 存证记录主键 (block_evidence.id)
     */
    private Long evidenceId;

    /**
     * 存证业务类型
     * @ext {@link com.newzkl.platform.base.common.ddd.model.enums.blockchain.BizType},
     * 按 code 数值反序列化, 消费侧按类型维度归集
     */
    private BizType bizType;

    /**
     * 业务真实发生时间(上链成功时刻, 由生产方携带)
     */
    private LocalDateTime occurredAt;
}
