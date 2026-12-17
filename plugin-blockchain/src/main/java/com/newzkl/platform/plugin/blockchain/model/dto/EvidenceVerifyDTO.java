package com.newzkl.platform.plugin.blockchain.model.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 存证核验结果 DTO
 *
 * <p>链上核验通过与已核验记录查询共用出参, 字段对齐核验结果卡片</p>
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
     * 证书编号 (证书类型存证专用, 通用存证为 null)
     */
    private String certNo;

    /**
     * 链上交易 hash (伪存证阶段为 null)
     */
    private String chainTxHash;

    /**
     * 上链时间
     */
    private LocalDateTime evidenceTime;

    /**
     * 区块高度
     */
    private Long blockHeight;

    /**
     * 存证主体 clientId (存证介质客户端标识)
     */
    private String clientId;

    /**
     * 链名称 (按存证介质静态映射)
     */
    private String chainName;

    /**
     * 主体快照原值 (组装时点定格, 透传不解析)
     *
     * @ext 结构化 JSON, 结构按存证业务类型各自定义 (如商品类 name/spuId/img/title/code/tags),
     * 前端按 bizType 判断解析; 老数据为纯名称串, 记录缺失主体时为 null
     */
    private String subject;
}
