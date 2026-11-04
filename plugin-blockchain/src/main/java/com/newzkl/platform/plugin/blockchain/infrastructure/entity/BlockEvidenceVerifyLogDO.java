package com.newzkl.platform.plugin.blockchain.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseIdDO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 存证核验历史记录 DO
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("block_evidence_verify_log")
public class BlockEvidenceVerifyLogDO extends BaseIdDO {
    /**
     * 存证记录id (block_evidence.id)
     */
    private Long evidenceId;

    /**
     * 存证编号 (唯一)
     */
    private String evidenceNo;

    /**
     * 存证业务类型码
     */
    private BizType bizType;

    /**
     * 客户id (链账户口径, 登录人数据圈定)
     */
    private Long accountId;

    /**
     * 客户类型 (链账户口径 0会员 1供应商 2渠道商 3快快通渠道商)
     */
    private Integer accountType;

    /**
     * 最近核验时间
     */
    private LocalDateTime verifyTime;
}
