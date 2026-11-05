package com.newzkl.platform.plugin.notification.domain.service.impl;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.notification.domain.adapt.api.ArticleApi;
import com.newzkl.platform.plugin.notification.domain.adapt.repository.NotificationReadRepository;
import com.newzkl.platform.plugin.notification.domain.adapt.repository.NotificationRepository;
import com.newzkl.platform.plugin.notification.model.dto.ArticleRef;
import com.newzkl.platform.plugin.notification.model.dto.Notification;
import com.newzkl.platform.plugin.notification.model.enums.NotificationEnum;
import com.newzkl.platform.plugin.notification.model.query.NotificationInboxQuery;
import com.newzkl.platform.plugin.notification.model.res.NotificationDetailRes;
import com.newzkl.platform.plugin.notification.model.vo.NotificationReceiverVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code NotificationInboxDomainImpl} 收件箱测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("收件箱")
class NotificationInboxDomainImplTest {

    /** 通知ID */
    private static final Long ID = 80001L;

    /** 文章ID */
    private static final Long ARTICLE_ID = 70001L;

    /** 渠道商接收方 */
    private static final NotificationReceiverVO RECEIVER =
            new NotificationReceiverVO(90001L, AccountEnum.Identity.CHANNEL, AccountEnum.Client.CHANNEL);

    /** 站内信仓储 */
    @Mock
    private NotificationRepository notificationRepository;

    /** 已读回执仓储 */
    @Mock
    private NotificationReadRepository notificationReadRepository;

    /** 文章端口 */
    @Mock
    private ArticleApi articleApi;

    /** 被测领域服务 */
    @InjectMocks
    private NotificationInboxDomainImpl inboxDomain;

    @Test
    @DisplayName("缺少账号或身份时报错且不查库")
    void missingReceiver() {
        NotificationReceiverVO noIdentity = new NotificationReceiverVO(90001L, null, null);
        NotificationReceiverVO noAccount = new NotificationReceiverVO(null, AccountEnum.Identity.CHANNEL, null);

        assertThrows(PlatformException.class, () -> inboxDomain.page(new NotificationInboxQuery(), noIdentity));
        assertThrows(PlatformException.class, () -> inboxDomain.unreadCount(noAccount));
        assertThrows(PlatformException.class, () -> inboxDomain.detail(ID, null));
        assertThrows(PlatformException.class, () -> inboxDomain.readAll(null, noIdentity));
        verifyNoInteractions(notificationRepository, notificationReadRepository);
    }

    @Test
    @DisplayName("未读数按接收方统计")
    void unreadCount() {
        when(notificationRepository.countUnread(RECEIVER)).thenReturn(3L);

        assertEquals(3L, inboxDomain.unreadCount(RECEIVER));
    }

    @Test
    @DisplayName("不可见通知详情报不存在且不写回执")
    void detailInvisible() {
        when(notificationRepository.getVisible(ID, RECEIVER)).thenReturn(null);

        BusinessException e = assertThrows(BusinessException.class, () -> inboxDomain.detail(ID, RECEIVER));
        assertEquals("通知不存在", e.getMessage());
        verify(notificationReadRepository, never()).markRead(anyLong(), any(), any());
    }

    @Test
    @DisplayName("可见通知详情返回实时正文并记已读")
    void detailVisible() {
        when(notificationRepository.getVisible(ID, RECEIVER)).thenReturn(notification());
        when(articleApi.getArticle(ARTICLE_ID)).thenReturn(ArticleRef.builder()
                .id(ARTICLE_ID).title("新标题").content("<p>最新正文</p>").coverImage("https://cdn/c.png").visible(true).build());

        NotificationDetailRes res = inboxDomain.detail(ID, RECEIVER);

        assertEquals(ID, res.getId());
        assertEquals("平台公告", res.getTitle());
        assertEquals("<p>最新正文</p>", res.getContent());
        assertEquals("https://cdn/c.png", res.getCoverImage());
        assertTrue(res.getArticleAvailable());
        verify(notificationReadRepository).markRead(eq(ID), eq(RECEIVER), any());
    }

    @Test
    @DisplayName("文章下线时正文为空仍记已读")
    void detailArticleOffline() {
        when(notificationRepository.getVisible(ID, RECEIVER)).thenReturn(notification());
        when(articleApi.getArticle(ARTICLE_ID)).thenReturn(ArticleRef.builder()
                .id(ARTICLE_ID).title("隐藏").content("<p>隐藏正文</p>").visible(false).build());

        NotificationDetailRes res = inboxDomain.detail(ID, RECEIVER);

        assertFalse(res.getArticleAvailable());
        assertNull(res.getContent());
        verify(notificationReadRepository).markRead(eq(ID), eq(RECEIVER), any());
    }

    @Test
    @DisplayName("文章已删除时正文为空")
    void detailArticleDeleted() {
        when(notificationRepository.getVisible(ID, RECEIVER)).thenReturn(notification());
        when(articleApi.getArticle(ARTICLE_ID)).thenReturn(null);

        NotificationDetailRes res = inboxDomain.detail(ID, RECEIVER);

        assertFalse(res.getArticleAvailable());
        assertNull(res.getContent());
    }

    @Test
    @DisplayName("全部已读只写当前接收方的未读回执")
    void readAll() {
        when(notificationRepository.listUnreadIds(NotificationEnum.Category.NOTICE, RECEIVER)).thenReturn(List.of(1L, 2L));

        inboxDomain.readAll(NotificationEnum.Category.NOTICE, RECEIVER);

        verify(notificationReadRepository).markReadBatch(eq(List.of(1L, 2L)), eq(RECEIVER), any());
    }

    @Test
    @DisplayName("无未读时全部已读不写回执")
    void readAllNothing() {
        when(notificationRepository.listUnreadIds(null, RECEIVER)).thenReturn(List.of());

        inboxDomain.readAll(null, RECEIVER);

        verify(notificationReadRepository, never()).markReadBatch(any(), any(), any());
    }

    private static Notification notification() {
        return Notification.builder()
                .id(ID)
                .category(NotificationEnum.Category.NOTICE)
                .title("平台公告")
                .articleId(ARTICLE_ID)
                .scope(NotificationEnum.Scope.ALL)
                .status(NotificationEnum.Status.PUBLISHED)
                .build();
    }
}
