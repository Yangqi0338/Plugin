package com.newzkl.platform.plugin.openapi.platform.model;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 渠道商选品请求
 *
 * @author KC
 */
@Data
public class SpuSelectReq implements Serializable {

    /**
     * 商品 SPU ID 集合，SCM 端透传分页结果中的 outSpuId
     */
    @NotEmpty
    private List<@NotBlank String> spuIdList;
}
