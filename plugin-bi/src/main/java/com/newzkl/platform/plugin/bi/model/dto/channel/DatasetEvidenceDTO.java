package com.newzkl.platform.plugin.bi.model.dto.channel;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 数据集存证明细 DTO (数据资源中心明细页行来源)
 *
 * <p>数据记录直查存证表 (block_evidence), 本 DTO 为存证行到 BI 域的防腐载体,
 * 只携带明细行展示要素; 账号隔离由存证域按登录身份圈定</p>
 */
@Data
public class DatasetEvidenceDTO implements Serializable {

    /**
     * 存证记录主键 (block_evidence.id)
     */
    private Long id;

    /**
     * 存证业务类型
     */
    private BizType bizType;

    /**
     * 存证业务类型描述 (上链节点展示名, 组装时点快照)
     */
    private String bizTypeDesc;

    /**
     * 存证业务编号 (单据号/SPU 编码原文)
     */
    private String bizNo;

    /**
     * 存证业务聚合编号 (交易单号/SPU 主键)
     */
    private String bizGroupNo;

    /**
     * 展示快照原文 (subject JSON 明文, 读侧解析为脱敏字段列表, 不出网)
     */
    private String subject;

    /**
     * 业务真实发生时间 (handler 组装时点定格)
     */
    private LocalDateTime bizTime;

    /**
     * 上链成功时间 (存证时间)
     */
    private LocalDateTime evidenceTime;

    /**
     * 存证编码 (明文, 读侧展示脱敏)
     */
    private String evidenceNo;

    /**
     * 信息载要 (上链场景摘要原文)
     */
    private String summary;

    /**
     * 门店 id (渠道商级/无门店语义节点为 null)
     */
    private Long storeId;
}
