package com.newzkl.platform.plugin.notification.model.dto;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 站内信指定接收方
 *
 * @author KC
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationTarget {

    /**
     * 通知ID
     */
    private Long notificationId;

    /**
     * 账号ID
     */
    private Long accountId;

    /**
     * 身份
     */
    private AccountEnum.Identity identity;
}
