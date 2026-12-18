package com.newzkl.platform.plugin.bi.model.query;

import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 数据集明细页概览查询
 *
 * <p>/dataset/detail/overview 专用入参; userId 由应用层从登录态注入, 不由前端传入</p>
 *
 * @author noah
 */
@Data
public class DatasetOverviewQuery implements Serializable {

    /**
     * 数据集类型 (必传)
     */
    private DatasetTypeEnum datasetType;

    /**
     * 门店 id (可空, 不传=渠道商全部门店汇总, 可信存证记录卡片出 null; 传入时校验归属)
     */
    private Long storeId;
}
