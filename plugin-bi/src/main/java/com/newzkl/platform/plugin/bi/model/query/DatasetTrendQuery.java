package com.newzkl.platform.plugin.bi.model.query;

import lombok.Data;

import java.io.Serializable;

/**
 * 数据集趋势查询
 *
 * <p>/dataset/trend 专用入参; userId 由应用层从登录态注入, 不由前端传入</p>
 *
 * @author noah
 */
@Data
public class DatasetTrendQuery implements Serializable {

    /**
     * 门店 id (可空, 不传=渠道商全部门店汇总; 传入时校验归属)
     */
    private Long storeId;

    /**
     * 趋势天数 (默认 30)
     */
    private Integer days;
}
