package com.newzkl.platform.plugin.notification.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.notification.model.enums.NotificationEnum;
import com.newzkl.platform.plugin.notification.model.query.NotificationInboxQuery;
import com.newzkl.platform.plugin.notification.model.res.NotificationDetailRes;
import com.newzkl.platform.plugin.notification.model.res.NotificationInboxRes;
import com.newzkl.platform.plugin.notification.model.vo.NotificationReceiverVO;

/**
 * 站内信收件箱领域服务
 *
 * <p>接收方由入口层从登录态构造; 账号或身份缺失时直接报错, 不放宽为无条件查询</p>
 *
 * @author KC
 */
public interface NotificationInboxDomain {

    /**
     * 收件箱分页
     *
     * @param query    筛选条件
     * @param receiver 接收方
     * @return 收件箱分页
     */
    Page<NotificationInboxRes> page(NotificationInboxQuery query, NotificationReceiverVO receiver);

    /**
     * 未读数
     *
     * @param receiver 接收方
     * @return 未读数
     */
    long unreadCount(NotificationReceiverVO receiver);

    /**
     * 查看通知详情并记为已读
     *
     * @param id       通知ID
     * @param receiver 接收方
     * @return 通知详情, 含文章实时正文
     */
    NotificationDetailRes detail(Long id, NotificationReceiverVO receiver);

    /**
     * 全部已读
     *
     * @param category 类别, 为空表示全部类别
     * @param receiver 接收方
     */
    void readAll(NotificationEnum.Category category, NotificationReceiverVO receiver);
}
