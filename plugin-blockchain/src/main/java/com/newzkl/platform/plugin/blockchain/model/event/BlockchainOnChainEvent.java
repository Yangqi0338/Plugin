package com.newzkl.platform.plugin.blockchain.model.event;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 上链成功事件
 *
 * <p>按存证记录逐条投递: 同一业务单据按上链角色 (供应商/渠道商/客户) 可能产生多条记录,
 * 每条成功各投一次, 消费侧按 accountType 路由端侧统计口径</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BlockchainOnChainEvent implements Serializable {
    /**
     * 归属账号 (该条存证记录的供应商/渠道商/客户账号)
     */
    private Long accountId;
    /**
     * 归属角色 (PurseEnum.User code: 0会员/1供应商/2渠道商/3脉脉通渠道商)
     */
    private Integer accountType;
    /**
     * 存证记录主键 (block_evidence.id)
     */
    private Long evidenceId;
    /**
     * 存证业务类型
     */
    private BizType bizType;
    /**
     * 业务真实发生时间(上链成功时刻)
     */
    private LocalDateTime occurredAt;
    /**
     * 业务单据编号(单据号/SPU 编码原文, 跑马灯动态消费用)
     */
    private String bizNo;
    /**
     * 展示主体名 (组装时点的业务主体名称快照, 如商品名, 跑马灯动态消费用)
     */
    private String subject;
    /**
     * 区块高度(链上预查命中中断窗口的补取路径为 null, 跑马灯动态消费用)
     */
    private Long blockHeight;
    /**
     * 门店 id (门店级统计维度, 事件归属门店; 渠道商级/无门店语义的节点为 null)
     */
    private Long storeId;
}
