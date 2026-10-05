package com.newzkl.platform.plugin.blockchain.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseIdDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 知链存证记录
 *
 * <p>一条业务数据的存证快照, 存内容摘要 hash + 存证编号。伪存证阶段 chainTxHash 为 null,
 * 真链阶段回填链上交易 hash</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("block_evidence")
public class BlockEvidenceDO extends BaseIdDO {

    /**
     * 存证客户端标识 (mysql/真链名)
     */
    private String clientId;

    /**
     * 存证业务类型码
     *
     * @ext 取值见 {@code EvidenceBizType}; 与 bizNo 联合唯一作幂等键, 同一事件重发据此判重跳过
     */
    private Integer bizType;

    /**
     * 存证业务编号 (订单号/商品ID/用户ID)
     */
    private String bizNo;

    /**
     * 存证状态 (WAIT/SUCCESS/FAIL)
     *
     * @ext 取值见 EvidenceStateEnum; 存量行为"成功才插", 默认值按 SUCCESS 兼容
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
     *
     * @ext 定时任务重试提交时的存证内容来源, 与发送时事件保持一致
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
