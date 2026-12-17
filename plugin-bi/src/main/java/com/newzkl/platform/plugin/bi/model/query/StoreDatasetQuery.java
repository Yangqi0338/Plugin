package com.newzkl.platform.plugin.bi.model.query;

import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 门店数据资源数据集查询
 *
 * <p>summary/trend/dynamic/detail-overview/detail-page 各接口共用筛选入参, 按接口取用各自字段;
 * userId 由应用层从登录态注入, 不由前端传入</p>
 */
@Data
public class StoreDatasetQuery implements Serializable {

    /**
     * 数据集类型 (detail 接口必传)
     */
    private DatasetTypeEnum datasetType;

    /**
     * 门店 id (可空, 不传=渠道商全部门店汇总; 传入时校验归属)
     */
    private Long storeId;

    /**
     * 趋势天数 (trend 接口, 默认 30)
     */
    private Integer days;

    /**
     * 页码 (detail-page 接口, 从 1 开始)
     */
    private Long pageNum;

    /**
     * 页大小 (detail-page 接口)
     */
    private Long pageSize;
}
