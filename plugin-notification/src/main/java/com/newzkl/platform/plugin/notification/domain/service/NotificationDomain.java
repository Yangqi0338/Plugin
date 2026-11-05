package com.newzkl.platform.plugin.notification.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.notification.model.dto.Notification;
import com.newzkl.platform.plugin.notification.model.dto.NotificationTarget;
import com.newzkl.platform.plugin.notification.model.query.NotificationAdminQuery;
import com.newzkl.platform.plugin.notification.model.req.NotificationReq;
import com.newzkl.platform.plugin.notification.model.res.NotificationAdminRes;

import java.util.List;

/**
 * 站内信管理领域服务
 *
 * <p>平台侧通知的草稿维护与 DRAFT → PUBLISHED → REVOKED 流转; 提醒、预警后续复用本服务落库</p>
 *
 * @author KC
 */
public interface NotificationDomain {

    /**
     * 基于文章创建通知草稿
     *
     * @param req 草稿入参
     * @return 通知ID
     */
    Long create(NotificationReq req);

    /**
     * 编辑通知草稿
     *
     * @param req 草稿入参, id 必填
     */
    void update(NotificationReq req);

    /**
     * 删除通知草稿
     *
     * @param id 通知ID
     */
    void delete(Long id);

    /**
     * 发布通知
     *
     * <p>事务提交后广播, 回滚不广播</p>
     *
     * @param id 通知ID
     */
    void publish(Long id);

    /**
     * 撤回已发布通知
     *
     * @param id 通知ID
     */
    void revoke(Long id);

    /**
     * 平台管理分页
     *
     * @param query 查询条件
     * @return 通知分页
     */
    Page<NotificationAdminRes> page(NotificationAdminQuery query);

    /**
     * 平台管理详情
     *
     * @param id 通知ID
     * @return 通知详情, 含指定接收方
     */
    NotificationAdminRes detail(Long id);

    /**
     * 读取通知
     *
     * @param id 通知ID
     * @return 通知, 不存在时返回 null
     */
    Notification get(Long id);

    /**
     * 列出通知的指定接收方
     *
     * @param id 通知ID
     * @return 指定接收方列表
     */
    List<NotificationTarget> targets(Long id);
}
