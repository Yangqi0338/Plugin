package com.newzkl.platform.plugin.notification.model.res;

import com.newzkl.platform.plugin.notification.model.enums.NotificationEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 通知详情视图
 *
 * @author KC
 */
@Data
public class NotificationDetailRes implements Serializable {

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
     * 封面图URL
     */
    private String coverImage;

    /**
     * 正文
     * @ext 实时读取文章富文本HTML, 文章下线时为空
     */
    private String content;

    /**
     * 文章是否可用
     * @ext false 表示文章已删除或隐藏
     */
    private Boolean articleAvailable;
}
