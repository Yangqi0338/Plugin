package com.newzkl.platform.plugin.notification.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.notification.domain.adapt.api.ArticleApi;
import com.newzkl.platform.plugin.notification.domain.adapt.repository.NotificationReadRepository;
import com.newzkl.platform.plugin.notification.domain.adapt.repository.NotificationRepository;
import com.newzkl.platform.plugin.notification.domain.service.NotificationInboxDomain;
import com.newzkl.platform.plugin.notification.model.dto.ArticleRef;
import com.newzkl.platform.plugin.notification.model.dto.Notification;
import com.newzkl.platform.plugin.notification.model.enums.NotificationEnum;
import com.newzkl.platform.plugin.notification.model.query.NotificationInboxQuery;
import com.newzkl.platform.plugin.notification.model.res.NotificationDetailRes;
import com.newzkl.platform.plugin.notification.model.res.NotificationInboxRes;
import com.newzkl.platform.plugin.notification.model.vo.NotificationReceiverVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 站内信收件箱领域服务实现
 *
 * <p>可见性由仓储按接收方条件判定, 不可见与不存在同一报错, 不泄露通知存在性; 已读回执读时懒建</p>
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class NotificationInboxDomainImpl implements NotificationInboxDomain {

    private final NotificationRepository notificationRepository;
    private final NotificationReadRepository notificationReadRepository;
    private final ArticleApi articleApi;

    @Override
    public Page<NotificationInboxRes> page(NotificationInboxQuery query, NotificationReceiverVO receiver) {
        requireReceiver(receiver);
        return TransferUtils.transferPage(notificationRepository.pageInbox(query, receiver), NotificationInboxRes.class);
    }

    @Override
    public long unreadCount(NotificationReceiverVO receiver) {
        requireReceiver(receiver);
        return notificationRepository.countUnread(receiver);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public NotificationDetailRes detail(Long id, NotificationReceiverVO receiver) {
        requireReceiver(receiver);
        Notification notification = notificationRepository.getVisible(id, receiver);
        ThrowsException.isNull(notification, BaseErrorCode.NODATA, "通知不存在");
        notificationReadRepository.markRead(id, receiver, LocalDateTime.now());

        ArticleRef article = articleApi.getArticle(notification.getArticleId());
        boolean available = article != null && Boolean.TRUE.equals(article.getVisible());
        NotificationDetailRes res = new NotificationDetailRes();
        res.setId(notification.getId());
        res.setCategory(notification.getCategory());
        res.setTitle(notification.getTitle());
        res.setPublishTime(notification.getPublishTime());
        res.setArticleAvailable(available);
        if (available) {
            res.setCoverImage(article.getCoverImage());
            res.setContent(article.getContent());
        }
        return res;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void readAll(NotificationEnum.Category category, NotificationReceiverVO receiver) {
        requireReceiver(receiver);
        List<Long> unreadIds = notificationRepository.listUnreadIds(category, receiver);
        if (unreadIds.isEmpty()) {
            return;
        }
        notificationReadRepository.markReadBatch(unreadIds, receiver, LocalDateTime.now());
    }

    /**
     * 接收方账号与身份必填, 缺失时拒绝而非放宽查询条件
     */
    private static void requireReceiver(NotificationReceiverVO receiver) {
        if (receiver == null || receiver.accountId() == null || receiver.identity() == null) {
            ThrowsException.platform(BaseErrorCode.USER_NOT_LOGIN, "缺少接收方账号或身份");
        }
    }
}
