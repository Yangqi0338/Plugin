package com.newzkl.platform.plugin.blockchain.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseIdDO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.State;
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
     */
    private BizType bizType;

    /**
     * 存证业务编号 (订单号/商品ID/用户ID)
     */
    private String bizNo;

    /**
     * 存证状态码
     */
    private State evidenceState;

    /**
     * 业务发生时间 (业务单据发生时点, 存证写入时落值)
     */
    private LocalDateTime bizTime;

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
     * 存证编号 CKC-{yyyyMMdd}-{雪花ID36进制} (落库时即生成, 双射唯一可反解)
     */
    private String evidenceNo;

    /**
     * 链上交易 hash (伪存证阶段为 null)
     */
    private String chainTxHash;

    /**
     * 区块高度 (上链成功链上返回, 伪存证为 null)
     */
    private Long blockHeight;

    /**
     * 存证时间
     */
    private LocalDateTime evidenceTime;
}
