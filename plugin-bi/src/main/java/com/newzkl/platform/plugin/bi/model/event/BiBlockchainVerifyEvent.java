package com.newzkl.platform.plugin.bi.model.event;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.VerifyChannel;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.VerifyResult;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 存证核验事件
 *
 * <p>BI 侧镜像 blockchain 域的 {@code BlockchainVerifyEvent}, 只保留统计需要的字段, 按字段名反序列化;
 * 一条消息等价于该供应商该存证核验查询 +1 (含拦截), 按 eventId 幂等</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiBlockchainVerifyEvent implements Serializable {

    /**
     * 数据归属供应商账号 (存证记录 accountId, 非核验登录人)
     */
    private Long supplierId;

    /**
     * 存证记录主键 (block_evidence.id)
     */
    private Long evidenceId;

    /**
     * 核验渠道 ({@code VerifyChannel}, 按 code 数值反序列化)
     */
    private VerifyChannel channel;

    /**
     * 核验结果 ({@code VerifyResult}, 按 code 数值反序列化)
     */
    private VerifyResult result;

    /**
     * 业务真实发生时间(核验发起时刻, 由生产方携带)
     */
    private LocalDateTime occurredAt;

    /**
     * 归属门店id
     * @ext 非门店维度存证(如账号级证书)为 null, 订阅方照渠道商级行落表(65 号先例)
     */
    private Long storeId;

    /**
     * 存证归属角色 (PurseEnum.User code, 门店维度统计按渠道商存证路由)
     */
    private Integer accountType;
}
