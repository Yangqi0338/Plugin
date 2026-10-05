package com.newzkl.platform.plugin.blockchain.infrastructure.client.ckc;

import lombok.Data;

/**
 * CKC 平台通用响应壳
 *
 * <p>平台约定返回 {@code {code, msg, data}}, code=200 视为业务成功, 业务数据在 data</p>
 *
 * @author noah
 *
 * @param <T> 业务数据类型
 */
@Data
public class CKCResponse<T> {

    /**
     * 返回码 (200 成功)
     */
    private Integer code;

    /**
     * 提示信息 (成功或错误原因描述)
     */
    private String msg;

    /**
     * 业务数据
     */
    private T data;
}
