package com.newzkl.platform.plugin.notification.model.res;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import com.newzkl.platform.plugin.notification.model.dto.NotificationTarget;
import com.newzkl.platform.plugin.notification.model.enums.NotificationEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 平台通知管理视图
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class NotificationAdminRes extends BaseRes {

    /**
     * 类别
     */
    private NotificationEnum.Category category;

    /**
     * 标题
     */
    private String title;

    /**
     * 文章ID
     */
    private Long articleId;

    /**
     * 下发范围
     */
    private NotificationEnum.Scope scope;

    /**
     * 目标身份列表
     */
    private List<AccountEnum.Identity> targetIdentities;

    /**
     * 目标客户端列表
     */
    private List<AccountEnum.Client> targetClients;

    /**
     * 指定接收方列表
     * @ext 仅详情返回, 分页列表为空
     */
    private List<NotificationTarget> targets;

    /**
     * 状态
     */
    private NotificationEnum.Status status;

    /**
     * 发布时间
     */
    private LocalDateTime publishTime;

    /**
     * 撤回时间
     */
    private LocalDateTime revokeTime;
}
