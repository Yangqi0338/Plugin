package com.newzkl.platform.plugin.blockchain.model.dto;

import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import com.newzkl.platform.base.common.core.model.enums.EvidenceStateEnum;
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
     * 来源事件经枚举反查
     */
    private EvidenceBizType bizType;

    /**
     * 存证业务编号 (spuId/订单号/accountId)
     */
    private String bizNo;

    /**
     * 存证状态码
     *
     * @ext 取值见 {@code EvidenceStateEnum} (1 待上链/2 已上链/3 上链失败/4 上链中)
     */
    private EvidenceStateEnum evidenceState;

    /**
     * 上链费用 (分, 扣费段落库; null=免费上链, 终态退款金额以此为准)
     */
    private Long feeCent;

    /**
     * 失败重试次数
     */
    private Integer retryCount;

    /**
     * 最近一次失败原因
     */
    private String failReason;

    /**
     * 关联租户ID
     */
    private Long tenantId;

    /**
     * 关联用户ID
     */
    private Long userId;

    /**
     * 客户id (链账户表 account_id, 扣链账户费用时定位账户用)
     */
    private Long accountId;

    /**
     * 客户类型 (链账户口径 0会员 1供应商 2渠道商 3快快通渠道商)
     */
    private Integer accountType;

    /**
     * 内容摘要 hash (SHA-256 十六进制)
     */
    private String contentHash;

    /**
     * 存证摘要 (人可读)
     */
    private String summary;

    /**
     * 存证编号 CKC-{yyyyMMdd}-{雪花ID36进制} (生成后唯一可反解)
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
