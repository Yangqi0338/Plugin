package com.newzkl.platform.plugin.notification.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.notification.domain.adapt.api.ArticleApi;
import com.newzkl.platform.plugin.notification.domain.adapt.api.NotificationPushApi;
import com.newzkl.platform.plugin.notification.domain.adapt.repository.NotificationRepository;
import com.newzkl.platform.plugin.notification.domain.adapt.repository.NotificationTargetRepository;
import com.newzkl.platform.plugin.notification.domain.service.NotificationDomain;
import com.newzkl.platform.plugin.notification.model.dto.ArticleRef;
import com.newzkl.platform.plugin.notification.model.dto.Notification;
import com.newzkl.platform.plugin.notification.model.dto.NotificationTarget;
import com.newzkl.platform.plugin.notification.model.enums.NotificationEnum;
import com.newzkl.platform.plugin.notification.model.query.NotificationAdminQuery;
import com.newzkl.platform.plugin.notification.model.req.NotificationReq;
import com.newzkl.platform.plugin.notification.model.res.NotificationAdminRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * 站内信管理领域服务实现
 *
 * <p>草稿字段按范围归一: 非 FILTER 范围的筛选列表置空数组, 非 ACCOUNT 范围不写指定接收方;
 * 状态流转以当前状态为更新条件, 并发冲突时报错不覆盖</p>
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationDomainImpl implements NotificationDomain {

    private final NotificationRepository notificationRepository;
    private final NotificationTargetRepository notificationTargetRepository;
    private final ArticleApi articleApi;
    private final NotificationPushApi notificationPushApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(NotificationReq req) {
        Notification notification = draftOf(req);
        notification.setCategory(NotificationEnum.Category.NOTICE);
        notification.setStatus(NotificationEnum.Status.DRAFT);
        Long id = notificationRepository.save(notification);
        notificationTargetRepository.saveBatch(targetsOf(id, req));
        return id;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(NotificationReq req) {
        requireDraft(req.getId(), "仅草稿可修改");
        Notification notification = draftOf(req);
        notification.setId(req.getId());
        notificationRepository.update(notification);
        notificationTargetRepository.deleteByNotificationId(req.getId());
        notificationTargetRepository.saveBatch(targetsOf(req.getId(), req));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        requireDraft(id, "仅草稿可修改");
        notificationRepository.delete(id);
        notificationTargetRepository.deleteByNotificationId(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publish(Long id) {
        Notification notification = requireDraft(id, "仅草稿可发布");
        switch (notification.getScope()) {
            case FILTER -> ThrowsException.isTrue(
                    CollUtil.isEmpty(notification.getTargetIdentities()) && CollUtil.isEmpty(notification.getTargetClients()),
                    BaseErrorCode.EXECUTE, "按身份/客户端下发时至少选择一项筛选");
            case ACCOUNT -> ThrowsException.isTrue(notificationTargetRepository.count(id) == 0,
                    BaseErrorCode.EXECUTE, "指定账号下发时至少选择一个接收方");
            default -> {
            }
        }
        transit(id, NotificationEnum.Status.DRAFT, NotificationEnum.Status.PUBLISHED);
        afterCommit(() -> notificationPushApi.published(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void revoke(Long id) {
        Notification notification = require(id);
        ThrowsException.isTrue(notification.getStatus() != NotificationEnum.Status.PUBLISHED,
                BaseErrorCode.EXECUTE, "仅已发布通知可撤回");
        transit(id, NotificationEnum.Status.PUBLISHED, NotificationEnum.Status.REVOKED);
    }

    @Override
    public Page<NotificationAdminRes> page(NotificationAdminQuery query) {
        return TransferUtils.transferPage(notificationRepository.page(query), NotificationAdminRes.class);
    }

    @Override
    public NotificationAdminRes detail(Long id) {
        NotificationAdminRes res = TransferUtils.transfer(require(id), NotificationAdminRes.class);
        res.setTargets(notificationTargetRepository.list(id));
        return res;
    }

    @Override
    public Notification get(Long id) {
        return notificationRepository.get(id);
    }

    @Override
    public List<NotificationTarget> targets(Long id) {
        return notificationTargetRepository.list(id);
    }

    /**
     * 校验文章并按范围归一草稿字段
     */
    private Notification draftOf(NotificationReq req) {
        ArticleRef article = articleApi.getArticle(req.getArticleId());
        ThrowsException.isTrue(article == null || !Boolean.TRUE.equals(article.getVisible()),
                BaseErrorCode.EXECUTE, "文章不存在或未显示");
        boolean filter = req.getScope() == NotificationEnum.Scope.FILTER;
        return Notification.builder()
                .title(article.getTitle())
                .articleId(req.getArticleId())
                .scope(req.getScope())
                .targetIdentities(filter && req.getTargetIdentities() != null ? req.getTargetIdentities() : Collections.emptyList())
                .targetClients(filter && req.getTargetClients() != null ? req.getTargetClients() : Collections.emptyList())
                .build();
    }

    /**
     * 指定账号范围的接收方, 其他范围为空
     */
    private static List<NotificationTarget> targetsOf(Long notificationId, NotificationReq req) {
        if (req.getScope() != NotificationEnum.Scope.ACCOUNT || CollUtil.isEmpty(req.getTargets())) {
            return Collections.emptyList();
        }
        return req.getTargets().stream()
                .map(t -> NotificationTarget.builder()
                        .notificationId(notificationId)
                        .accountId(t.getAccountId())
                        .identity(t.getIdentity())
                        .build())
                .distinct()
                .toList();
    }

    private Notification require(Long id) {
        Notification notification = notificationRepository.get(id);
        ThrowsException.isNull(notification, BaseErrorCode.NODATA, "通知不存在");
        return notification;
    }

    private Notification requireDraft(Long id, String message) {
        Notification notification = require(id);
        ThrowsException.isTrue(notification.getStatus() != NotificationEnum.Status.DRAFT, BaseErrorCode.EXECUTE, message);
        return notification;
    }

    private void transit(Long id, NotificationEnum.Status from, NotificationEnum.Status to) {
        int rows = notificationRepository.transit(id, from, to, LocalDateTime.now());
        ThrowsException.isTrue(rows == 0, BaseErrorCode.EXECUTE, "通知状态已变更, 请刷新后重试");
    }

    /**
     * 事务提交后执行, 无事务时立即执行
     */
    private static void afterCommit(Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            action.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    action.run();
                } catch (RuntimeException e) {
                    // 推送失败不影响已提交的数据; 调用方不感知, 接收方轮询未读数兜底
                    log.warn("[afterCommit] 推送动作执行失败", e);
                }
            }
        });
    }
}
