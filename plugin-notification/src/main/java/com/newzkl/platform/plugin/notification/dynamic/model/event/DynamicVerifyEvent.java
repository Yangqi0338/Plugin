package com.newzkl.platform.plugin.notification.dynamic.model.event;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.VerifyChannel;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.VerifyResult;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 存证核验事件(动态侧镜像)
 *
 * <p>镜像 blockchain 域的 {@code BlockchainVerifyEvent}, 保留动态写入需要的字段, 按字段名反序列化;
 * 与 blockchain 域事件类物理隔离, 防枚举 JSON 序列化口径互相牵连</p>
 *
 * @author noah
 */
@Data
@NoArgsConstructor
public class DynamicVerifyEvent implements Serializable {

    /**
     * 数据归属供应商账号 (存证记录 accountId, 非核验登录人)
     */
    private Long supplierId;

    /**
     * 存证记录主键 (block_evidence.id)
     */
    private Long evidenceId;

    /**
     * 核验渠道
     * @ext {@link VerifyChannel}, 按 code 数值反序列化
     */
    private VerifyChannel channel;

    /**
     * 核验结果
     * @ext {@link VerifyResult}, 按 code 数值反序列化
     */
    private VerifyResult result;

    /**
     * 业务真实发生时间(核验发起时刻)
     */
    private LocalDateTime occurredAt;

    /**
     * 业务单据编号(单据号/SPU 编码原文)
     */
    private String bizNo;

    /**
     * 存证凭证编号
     */
    private String evidenceNo;

    /**
     * 存证业务类型
     * @ext {@link BizType}, 按 code 数值反序列化
     */
    private BizType bizType;
}
