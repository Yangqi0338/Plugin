package com.newzkl.platform.plugin.bi.model.req;

import com.newzkl.platform.plugin.bi.model.enums.BiClientEventType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 客户端 BI 事件上报请求
 */
@Data
public class BiEventReportReq implements Serializable {

    /**
     * 商品主键
     */
    @NotNull(message = "商品主键不能为空")
    private Long spuId;

    /**
     * 客户端事件类型
     */
    @NotNull(message = "事件类型不能为空")
    private BiClientEventType eventType;
}
