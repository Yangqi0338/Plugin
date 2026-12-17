package com.newzkl.platform.plugin.bi.model.dto;

import lombok.Builder;
import lombok.Data;

import java.io.Serializable;

/**
 * 门店概要信息(门店上下文出站端口出参)
 */
@Data
@Builder
public class StoreBrief implements Serializable {

    /**
     * 门店ID
     */
    private Long storeId;

    /**
     * 门店名称
     */
    private String storeName;
}
