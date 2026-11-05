package com.newzkl.platform.plugin.notification.model.dto;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.notification.model.enums.NotificationEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 站内信
 *
 * @author KC
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notification {

    /**
     * 通知ID
     */
    private Long id;

    /**
     * 类别
     */
    private NotificationEnum.Category category;

    /**
     * 标题
     * @ext 文章标题快照, 创建或编辑草稿时写入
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
     * @ext 仅 FILTER 范围使用, 与目标客户端取并集
     */
    private List<AccountEnum.Identity> targetIdentities;

    /**
     * 目标客户端列表
     * @ext 仅 FILTER 范围使用, 与目标身份取并集
     */
    private List<AccountEnum.Client> targetClients;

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

    /**
     * 创建人ID
     */
    private Long creatorId;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
