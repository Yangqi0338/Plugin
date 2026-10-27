package com.newzkl.platform.plugin.blockchain.model.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 存证核验结果 DTO
 *
 * <p>链上核验通过与已核验记录查询共用出参, 字段对齐核验结果卡片;
 * 区块高度待链侧查询响应解析后映射, 存证主体名称数据源未接, 两字段本期返回 null</p>
 *
 * @author noah
 */
@Data
public class EvidenceVerifyDTO implements Serializable {

    /**
     * 存证编号
     */
    private String evidenceNo;

    /**
     * 存证类型 (业务类型描述, 如 商品审核通过)
     */
    private String bizTypeDesc;

    /**
     * 数据哈希 (内容摘要)
     */
    private String contentHash;

    /**
     * 链上交易 hash (伪存证阶段为 null)
     */
    private String chainTxHash;

    /**
     * 上链时间
     */
    private LocalDateTime evidenceTime;

    /**
     * 区块高度 (链侧查询响应未解析, 联调后补)
     */
    private Long blockHeight;

    /**
     * 存证主体名称 (数据源未接, 本期留空)
     */
    private String subject;

    /**
     * 链名称 (按存证介质静态映射)
     */
    private String chainName;
}
