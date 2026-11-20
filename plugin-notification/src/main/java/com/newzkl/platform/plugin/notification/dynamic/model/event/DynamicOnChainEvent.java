package com.newzkl.platform.plugin.notification.dynamic.model.event;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 上链成功事件(动态侧镜像)
 *
 * <p>镜像 blockchain 域的 {@code BlockchainOnChainEvent}, 保留动态写入需要的字段, 按字段名反序列化;
 * 与 blockchain 域事件类物理隔离, 防枚举 JSON 序列化口径互相牵连</p>
 *
 * @author noah
 */
@Data
@NoArgsConstructor
public class DynamicOnChainEvent implements Serializable {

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
     * @ext {@link BizType}, 按 code 数值反序列化
     */
    private BizType bizType;

    /**
     * 业务真实发生时间(上链成功时刻)
     */
    private LocalDateTime occurredAt;

    /**
     * 业务单据编号(单据号/SPU 编码原文)
     */
    private String bizNo;

    /**
     * 展示主体名 (组装时点的业务主体名称快照, 如商品名; 存量事件为 null)
     */
    private String subject;

    /**
     * 区块高度(链上预查命中中断窗口的补取路径为 null)
     */
    private Long blockHeight;
}
