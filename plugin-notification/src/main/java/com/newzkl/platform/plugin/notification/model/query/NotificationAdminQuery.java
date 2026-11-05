package com.newzkl.platform.plugin.notification.model.query;

import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.plugin.notification.model.enums.NotificationEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 平台通知管理查询
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class NotificationAdminQuery extends BizPageQuery {

    /**
     * 状态
     */
    private NotificationEnum.Status status;

    /**
     * 下发范围
     */
    private NotificationEnum.Scope scope;

    /**
     * 标题
     * @ext 模糊匹配
     */
    private String title;
}
