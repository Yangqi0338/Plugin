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
 * 一条消息等价于该归属角色该存证上链 +1, 按 eventId 幂等</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiBlockchainOnChainEvent implements Serializable {

    /**
     * 归属账号 (该条存证记录的供应商/渠道商/客户账号)
     * @ext 数据归属主体, 消费侧据此归集对应端侧宽表行, 不再反查存证域
     */
    private Long accountId;

    /**
     * 归属角色 (PurseEnum.User code: 0会员/1供应商/2渠道商/3脉脉通渠道商)
     * @ext 端侧统计路由键, 供应商写供应商宽表, 其余角色 BI 宽表未建前仅写平台端
     */
    private Integer accountType;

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

    /**
     * 业务单据编号(单据号/SPU 编码原文, 明细快照追溯)
     */
    private String bizNo;

    /**
     * 展示快照原文 (block_evidence.subject 同源, 明细快照页原样吐出)
     */
    private String subject;

    /**
     * 门店 id (门店级统计维度, 渠道商级/无门店语义的节点为 null)
     */
    private Long storeId;
}
