package com.newzkl.platform.plugin.bi.model.query;

import lombok.Data;

import java.io.Serializable;

/**
 * 可选门店分页查询
 *
 * <p>门店展示配置页选择门店专用入参 (一接口一 Query); 查询结果由应用层排除已选门店后返回</p>
 *
 * @author noah
 */
@Data
public class StoreSelectableQuery implements Serializable {

    /**
     * 门店名称关键字 (可空, 不传查全部)
     */
    private String name;

    /**
     * 页码 (从 1 开始, 缺省 1)
     */
    private Long pageNum;

    /**
     * 页大小 (缺省 10)
     */
    private Long pageSize;
}
