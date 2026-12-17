package com.newzkl.platform.plugin.blockchain.model.event;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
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
     * 核验渠道
     * 按登录身份解析; 序列化为 code 数值; 扫码/API 入口落地后扩展)
     */
    private VerifyChannel channel;
    /**
     * 核验结果
     * 序列化为 code 数值)
     */
    private VerifyResult result;
    /**
     * 业务真实发生时间(核验发起时刻)
     */
    private LocalDateTime occurredAt;
    /**
     * 业务单据编号(单据号/SPU 编码原文, 跑马灯动态消费用)
     */
    private String bizNo;
    /**
     * 存证凭证编号(跑马灯动态消费用)
     */
    private String evidenceNo;
    /**
     * 存证业务类型(跑马灯动态消费用, 序列化为 code 数值)
     */
    private BizType bizType;
    /**
     * 归属门店id
     * @ext 取自存证记录归属门店; 非门店维度存证(如账号级证书)为 null, 订阅方按空值跳过门店维度落表
     */
    private Long storeId;
    /**
     * 存证归属角色 (PurseEnum.User code, 门店维度统计按渠道商存证路由)
     */
    private Integer accountType;
}
