package com.newzkl.platform.plugin.notification.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.notification.domain.service.NotificationInboxDomain;
import com.newzkl.platform.plugin.notification.model.query.NotificationInboxQuery;
import com.newzkl.platform.plugin.notification.model.req.NotificationReadAllReq;
import com.newzkl.platform.plugin.notification.model.res.NotificationDetailRes;
import com.newzkl.platform.plugin.notification.model.res.NotificationInboxRes;
import com.newzkl.platform.plugin.notification.model.vo.NotificationReceiverVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 站内信收件箱控制器
 *
 * <p>各端登录用户共用; 接收方账号、身份、客户端只取登录态, 请求参数不含任何身份字段</p>
 *
 * @author KC
 */
@RestController("notificationPluginInboxController")
@RequestMapping("/notification")
@RequiredArgsConstructor
public class NotificationInboxController {

    private final NotificationInboxDomain notificationInboxDomain;

    /**
     * 收件箱分页
     *
     * @param query 筛选条件
     * @return 收件箱分页, 按发布时间倒序
     */
    @PostMapping("/page")
    public PlatformResult<Page<NotificationInboxRes>> page(@RequestBody NotificationInboxQuery query) {
        return PlatformResult.success(notificationInboxDomain.page(query, currentReceiver()));
    }

    /**
     * 未读数
     *
     * @return 未读数
     */
    @PostMapping("/unread-count")
    public PlatformResult<Long> unreadCount() {
        return PlatformResult.success(notificationInboxDomain.unreadCount(currentReceiver()));
    }

    /**
     * 查看通知详情并记为已读
     *
     * @param id 通知ID
     * @return 通知详情, 含文章实时正文
     */
    @PostMapping("/detail/{id}")
    public PlatformResult<NotificationDetailRes> detail(@PathVariable Long id) {
        return PlatformResult.success(notificationInboxDomain.detail(id, currentReceiver()));
    }

    /**
     * 全部已读
     *
     * @param req 全部已读入参, 可按类别
     * @return 空
     */
    @PostMapping("/read-all")
    public PlatformResult<Void> readAll(@RequestBody(required = false) NotificationReadAllReq req) {
        notificationInboxDomain.readAll(req == null ? null : req.getCategory(), currentReceiver());
        return PlatformResult.success();
    }

    /**
     * 从登录态构造接收方
     *
     * <p>客户端由 token 内身份推导, 不取 {@code SecurityUtils.getClient()}: 后者优先读可被前端伪造的请求头,
     * 会让用户借客户端筛选读取其他端的通知</p>
     *
     * @return 当前接收方
     */
    public static NotificationReceiverVO currentReceiver() {
        AccountEnum.Identity identity = SecurityUtils.getIdentity();
        return new NotificationReceiverVO(SecurityUtils.getAccountId(), identity, identity == null ? null : identity.getClient());
    }
}
