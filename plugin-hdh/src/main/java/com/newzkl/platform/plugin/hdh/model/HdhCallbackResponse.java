package com.newzkl.platform.plugin.hdh.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 会订货回调响应
 *
 * <p>会订货文档要求回调响应体为 {@code {"success":1}} 或 {@code {"success":0}}</p>
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HdhCallbackResponse implements Serializable {

    /**
     * 1 成功 0 失败
     */
    private Integer success;

    /**
     * 成功响应
     *
     * @return success=1
     */
    public static HdhCallbackResponse success() {
        return new HdhCallbackResponse(1);
    }

    /**
     * 失败响应
     *
     * @return success=0
     */
    public static HdhCallbackResponse fail() {
        return new HdhCallbackResponse(0);
    }
}
