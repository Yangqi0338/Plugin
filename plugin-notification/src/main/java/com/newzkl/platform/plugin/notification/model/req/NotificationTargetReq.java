package com.newzkl.platform.plugin.notification.model.req;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 指定接收方入参
 *
 * @author KC
 */
@Data
public class NotificationTargetReq implements Serializable {

    /**
     * 账号ID
     */
    @NotNull
    private Long accountId;

    /**
     * 身份
     */
    @NotNull
    private AccountEnum.Identity identity;
}
