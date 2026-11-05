package com.newzkl.platform.plugin.notification.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.notification.model.dto.Notification;
import com.newzkl.platform.plugin.notification.model.dto.NotificationInbox;
import com.newzkl.platform.plugin.notification.model.enums.NotificationEnum;
import com.newzkl.platform.plugin.notification.model.query.NotificationAdminQuery;
import com.newzkl.platform.plugin.notification.model.query.NotificationInboxQuery;
import com.newzkl.platform.plugin.notification.model.vo.NotificationReceiverVO;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 站内信仓储
 *
 * @author KC
 */
public interface NotificationRepository {

    /**
     * 新增通知
     *
     * @param notification 通知
     * @return 通知ID
     */
    Long save(Notification notification);

    /**
     * 按ID更新通知非空字段
     *
     * @param notification 通知, id 必填
     * @return 影响行数
     */
    int update(Notification notification);

    /**
     * 按ID逻辑删除通知
     *
     * @param id 通知ID
     * @return 影响行数
     */
    int delete(Long id);

    /**
     * 按ID读取通知
     *
     * @param id 通知ID
     * @return 通知, 不存在时返回 null
     */
    Notification get(Long id);

    /**
     * 平台管理分页
     *
     * @param query 查询条件
     * @return 通知分页
     */
    Page<Notification> page(NotificationAdminQuery query);

    /**
     * 按当前状态条件流转状态
     *
     * @param id   通知ID
     * @param from 期望的当前状态
     * @param to   目标状态
     * @param time 流转时间
     * @return 影响行数, 0 表示当前状态不符
     */
    int transit(Long id, NotificationEnum.Status from, NotificationEnum.Status to, LocalDateTime time);

    /**
     * 接收方收件箱分页
     *
     * @param query    筛选条件
     * @param receiver 接收方
     * @return 收件箱分页
     */
    Page<NotificationInbox> pageInbox(NotificationInboxQuery query, NotificationReceiverVO receiver);

    /**
     * 接收方未读数
     *
     * @param receiver 接收方
     * @return 未读数
     */
    long countUnread(NotificationReceiverVO receiver);

    /**
     * 读取接收方可见的单条通知
     *
     * @param id       通知ID
     * @param receiver 接收方
     * @return 通知, 不可见时返回 null
     */
    Notification getVisible(Long id, NotificationReceiverVO receiver);

    /**
     * 列出接收方可见且未读的通知ID
     *
     * @param category 类别, 为空不限
     * @param receiver 接收方
     * @return 通知ID列表
     */
    List<Long> listUnreadIds(NotificationEnum.Category category, NotificationReceiverVO receiver);
}
