package com.newzkl.platform.plugin.bi.model.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * MMT 排行门店当前资料
 */
@Data
public class MmtStoreBrief implements Serializable {

    /** 门店主键 */
    private Long storeId;

    /** 门店编号 */
    private String storeCode;

    /** 门店名称 */
    private String name;

    /** 门店 logo */
    private String logo;

    /** 是否自营 */
    private Boolean selfOperated;
}
