package com.newzkl.platform.plugin.bi.model.dto;

import lombok.Builder;
import lombok.Data;

import java.io.Serializable;

/**
 * 门店展示配置选中门店 DTO
 *
 * <p>一行 = 一个被选中参与指标演示累加的门店, 累加任务对全部选中门店叠加同一份指标演示值</p>
 *
 * @author noah
 */
@Data
@Builder
public class StoreDisplayStoreDTO implements Serializable {

    /**
     * 门店ID
     */
    private Long storeId;

    /**
     * 门店名称
     *
     * @ext 添加门店时的名称快照, 不随门店改名同步
     */
    private String storeName;
}
