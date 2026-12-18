package com.newzkl.platform.plugin.bi.model.res.channel;

import lombok.Data;

import java.io.Serializable;

/**
 * 可信存证记录卡片出参
 *
 * <p>数据集明细页可信存证记录区块; 数据集版本前端写死不出参, 处理批次/摘要指纹为读侧
 * 确定性生成的展示值(非链上真数据), 权属主体取门店名称</p>
 *
 * @author noah
 */
@Data
public class DatasetEvidenceCardRes implements Serializable {

    /**
     * 处理批次 (X##-yyyyMMdd-#### 格式, 门店级每日更新, 种子含当日日期)
     */
    private String batchNo;

    /**
     * 摘要指纹 (20 位数字字母确定性生成, 门店级固定, 已按前6后4脱敏的展示串)
     */
    private String fingerprint;

    /**
     * 权属主体 (门店名称)
     */
    private String subject;
}
