package com.newzkl.platform.plugin.notification.model.query;

import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import com.newzkl.platform.plugin.notification.model.enums.NotificationEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 收件箱查询
 *
 * <p>只含筛选条件, 接收方身份由入口层从登录态单独传入, 不进本对象</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class NotificationInboxQuery extends PageQuery {

    /**
     * 类别
     */
    private NotificationEnum.Category category;

    /**
     * 是否已读
     * @ext 为空表示不限
     */
    private Boolean read;
}
