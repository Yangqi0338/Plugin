package com.newzkl.platform.plugin.bi.model.query;

import lombok.Data;

import java.io.Serializable;

/**
 * 数据资源门店范围查询
 *
 * <p>/dataset/summary 与 /dataset/dynamic 共用入参 (两接口筛选字段完全一致);
 * userId 由应用层从登录态注入, 不由前端传入</p>
 *
 * @author noah
 */
@Data
public class DatasetStoreQuery implements Serializable {

    /**
     * 门店 id (可空, 不传=渠道商全部门店汇总; 传入时校验归属)
     */
    private Long storeId;
}
