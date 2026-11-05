package com.newzkl.platform.plugin.notification.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.check.UpdateCommand;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.notification.domain.service.NotificationDomain;
import com.newzkl.platform.plugin.notification.model.query.NotificationAdminQuery;
import com.newzkl.platform.plugin.notification.model.req.NotificationReq;
import com.newzkl.platform.plugin.notification.model.res.NotificationAdminRes;
import jakarta.validation.groups.Default;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 平台通知管理控制器
 *
 * <p>仅平台端可调; 通知正文只能选择文章, 草稿可改可删, 发布后只能撤回</p>
 *
 * @author KC
 */
@RoleLimit(client = AccountEnum.Client.ADMIN)
@RestController("notificationPluginAdminController")
@RequestMapping("/admin/notification")
@RequiredArgsConstructor
public class NotificationAdminController {

    private final NotificationDomain notificationDomain;

    /**
     * 通知分页
     *
     * @param query 查询条件
     * @return 通知分页
     */
    @PostMapping("/page")
    public PlatformResult<Page<NotificationAdminRes>> page(@RequestBody NotificationAdminQuery query) {
        return PlatformResult.success(notificationDomain.page(query));
    }

    /**
     * 基于文章创建通知草稿
     *
     * @param req 草稿入参
     * @return 通知ID
     */
    @PostMapping("/create")
    public PlatformResult<Long> create(@Validated @RequestBody NotificationReq req) {
        return PlatformResult.success(notificationDomain.create(req));
    }

    /**
     * 编辑通知草稿
     *
     * @param req 草稿入参, id 必填
     * @return 空
     */
    @PostMapping("/update")
    public PlatformResult<Void> update(@Validated({Default.class, UpdateCommand.class}) @RequestBody NotificationReq req) {
        notificationDomain.update(req);
        return PlatformResult.success();
    }

    /**
     * 通知详情
     *
     * @param id 通知ID
     * @return 通知详情, 含指定接收方
     */
    @PostMapping("/detail/{id}")
    public PlatformResult<NotificationAdminRes> detail(@PathVariable Long id) {
        return PlatformResult.success(notificationDomain.detail(id));
    }

    /**
     * 删除通知草稿
     *
     * @param id 通知ID
     * @return 空
     */
    @PostMapping("/delete/{id}")
    public PlatformResult<Void> delete(@PathVariable Long id) {
        notificationDomain.delete(id);
        return PlatformResult.success();
    }

    /**
     * 发布通知
     *
     * @param id 通知ID
     * @return 空
     */
    @PostMapping("/publish/{id}")
    public PlatformResult<Void> publish(@PathVariable Long id) {
        notificationDomain.publish(id);
        return PlatformResult.success();
    }

    /**
     * 撤回已发布通知
     *
     * @param id 通知ID
     * @return 空
     */
    @PostMapping("/revoke/{id}")
    public PlatformResult<Void> revoke(@PathVariable Long id) {
        notificationDomain.revoke(id);
        return PlatformResult.success();
    }
}
