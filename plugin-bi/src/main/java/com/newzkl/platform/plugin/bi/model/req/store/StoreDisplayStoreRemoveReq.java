package com.newzkl.platform.plugin.bi.model.req.store;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 移除选中门店请求
 *
 * <p>门店展示配置页移除门店专用入参 (一接口一入参, 不与添加请求共用)</p>
 *
 * @author noah
 */
@Data
public class StoreDisplayStoreRemoveReq implements Serializable {

    /**
     * 门店ID
     */
    @NotNull
    private Long storeId;
}
