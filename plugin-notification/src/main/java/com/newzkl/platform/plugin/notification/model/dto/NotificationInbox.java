package com.newzkl.platform.plugin.notification.model.dto;

import com.newzkl.platform.plugin.notification.model.enums.NotificationEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 收件箱条目
 *
 * @author KC
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationInbox {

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
     */
    private String title;

    /**
     * 文章ID
     */
    private Long articleId;

    /**
     * 发布时间
     */
    private LocalDateTime publishTime;

    /**
     * 是否已读
     */
    private Boolean read;

    /**
     * 已读时间
     */
    private LocalDateTime readTime;
}
