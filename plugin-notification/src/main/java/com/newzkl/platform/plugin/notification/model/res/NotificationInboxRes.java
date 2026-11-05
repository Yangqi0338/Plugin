package com.newzkl.platform.plugin.notification.model.res;

import com.newzkl.platform.plugin.notification.model.enums.NotificationEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 收件箱条目视图
 *
 * @author KC
 */
@Data
public class NotificationInboxRes implements Serializable {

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
