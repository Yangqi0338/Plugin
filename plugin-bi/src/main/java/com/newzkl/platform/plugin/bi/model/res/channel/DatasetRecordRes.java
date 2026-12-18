package com.newzkl.platform.plugin.bi.model.res.channel;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 数据记录行出参 (存证表直查 + 后端脱敏)
 */
@Data
public class DatasetRecordRes implements Serializable {

    /**
     * 存证记录主键 (block_evidence.id)
     */
    private Long id;

    /**
     * 数据集类型 (本次查询的归集数据集)
     */
    private DatasetTypeEnum datasetType;

    /**
     * 存证业务类型 (BizType 枚举, 序列化为枚举名如 ORDER_PAY)
     */
    private BizType bizType;

    /**
     * 上链节点 (存证业务类型描述, 如「订单支付成功」)
     */
    private String nodeName;

    /**
     * 存证编码 (已脱敏)
     */
    private String evidenceNo;

    /**
     * 信息载要 (上链场景摘要原文)
     */
    private String summary;

    /**
     * 业务真实发生时间 (handler 组装时点定格)
     */
    private LocalDateTime eventTime;

    /**
     * 展示字段列表 (已按数据集字段目录映射并脱敏, value null 前端 "-" 兜底)
     */
    private List<DatasetFieldRes> fields;
}
