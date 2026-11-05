package com.newzkl.platform.plugin.notification.model.req;

import com.newzkl.platform.plugin.notification.model.enums.NotificationEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 全部已读入参
 *
 * @author KC
 */
@Data
public class NotificationReadAllReq implements Serializable {

    /**
     * 类别
     * @ext 为空表示全部类别
     */
    private NotificationEnum.Category category;
}
