package com.newzkl.platform.plugin.bi.model.req.store;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 添加选中门店请求
 *
 * <p>门店展示配置页选择门店专用入参; 重复添加由应用层幂等处理</p>
 *
 * @author noah
 */
@Data
public class StoreDisplayStoreAddReq implements Serializable {

    /**
     * 门店ID
     */
    @NotNull
    private Long storeId;

    /**
     * 门店名称
     *
     * @ext 添加时名称快照, 不随门店改名同步
     */
    private String storeName;
}
