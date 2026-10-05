package com.newzkl.platform.plugin.blockchain.model.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 知链存证记录 DTO
 *
 * <p>domain 与 infra 之间的存证记录收发载体, 字段与 block_evidence 表镜像</p>
 *
 * @author noah
 */
@Data
public class BlockEvidenceDTO implements Serializable {

    /**
     * 记录 id
     */
    private Long id;

    /**
     * 存证客户端标识 (mysql/真链名)
     */
    private String clientId;

    /**
     * 存证业务类型码
     *
     * @ext 取值见 {@code EvidenceBizType} (1 商品审核/2 订单支付/3 供应商注册/4 渠道商注册);
     * 来源事件经枚举反查, 不再单独落库
     */
    private Integer bizType;

    /**
     * 存证业务编号 (spuId/订单号/accountId)
     */
    private String bizNo;

    /**
     * 存证状态 (WAIT/SUCCESS/FAIL)
     */
    private String evidenceState;

    /**
     * 失败重试次数
     */
    private Integer retryCount;

    /**
     * 最近一次失败原因
     */
    private String failReason;

    /**
     * 事件原文 JSON 快照
     */
    private String content;

    /**
     * 关联租户ID
     */
    private Long tenantId;

    /**
     * 关联用户ID
     */
    private Long userId;

    /**
     * 内容摘要 hash (SHA-256 十六进制)
     */
    private String contentHash;

    /**
     * 存证摘要 (人可读)
     */
    private String summary;

    /**
     * 存证编号 CKC-{yyyyMMdd}-{雪花ID36进制} (落库时即生成, 双射唯一可反解)
     */
    private String evidenceNo;

    /**
     * 链上交易 hash (伪存证阶段为 null)
     */
    private String chainTxHash;

    /**
     * 存证时间
     */
    private LocalDateTime evidenceTime;
}
