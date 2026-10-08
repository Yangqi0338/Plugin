package com.newzkl.platform.plugin.blockchain.facade.model;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 存证状态视图
 *
 * <p>按存证编号查询返回, 供核验/展示</p>
 *
 * @author noah
 */
@Data
public class EvidenceStatusVO implements Serializable {

    /**
     * 存证编号
     */
    private String evidenceNo;

    /**
     * 存证业务类型码
     *
     * @ext 取值见 {@code EvidenceBizType} (1 商品审核/2 订单支付/3 供应商注册/4 渠道商注册)
     */
    private Integer bizType;

    /**
     * 存证业务编号
     */
    private String bizNo;

    /**
     * 内容摘要 hash
     */
    private String contentHash;

    /**
     * 链上交易 hash (伪存证阶段为 null)
     */
    private String chainTxHash;

    /**
     * 存证摘要
     */
    private String summary;

    /**
     * 存证时间
     */
    private LocalDateTime evidenceTime;
}
