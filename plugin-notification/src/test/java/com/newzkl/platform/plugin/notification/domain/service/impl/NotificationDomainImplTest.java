package com.newzkl.platform.plugin.notification.domain.service.impl;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.notification.domain.adapt.api.ArticleApi;
import com.newzkl.platform.plugin.notification.domain.adapt.api.NotificationPushApi;
import com.newzkl.platform.plugin.notification.domain.adapt.repository.NotificationRepository;
import com.newzkl.platform.plugin.notification.domain.adapt.repository.NotificationTargetRepository;
import com.newzkl.platform.plugin.notification.model.dto.ArticleRef;
import com.newzkl.platform.plugin.notification.model.dto.Notification;
import com.newzkl.platform.plugin.notification.model.dto.NotificationTarget;
import com.newzkl.platform.plugin.notification.model.enums.NotificationEnum;
import com.newzkl.platform.plugin.notification.model.req.NotificationReq;
import com.newzkl.platform.plugin.notification.model.req.NotificationTargetReq;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code NotificationDomainImpl} 通知管理测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("通知管理")
class NotificationDomainImplTest {

    /** 通知ID */
    private static final Long ID = 80001L;

    /** 文章ID */
    private static final Long ARTICLE_ID = 70001L;

    /** 站内信仓储 */
    @Mock
    private NotificationRepository notificationRepository;

    /** 指定接收方仓储 */
    @Mock
    private NotificationTargetRepository notificationTargetRepository;

    /** 文章端口 */
    @Mock
    private ArticleApi articleApi;

    /** 推送端口 */
    @Mock
    private NotificationPushApi notificationPushApi;

    /** 被测领域服务 */
    @InjectMocks
    private NotificationDomainImpl notificationDomain;

    @AfterEach
    void clearSynchronization() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Nested
    @DisplayName("创建草稿")
    class Create {

        @Test
        @DisplayName("可见文章建草稿, 类别 NOTICE, 标题取文章快照")
        void visibleArticle() {
            when(articleApi.getArticle(ARTICLE_ID)).thenReturn(article(true));
            when(notificationRepository.save(any())).thenReturn(ID);

            Long id = notificationDomain.create(req(NotificationEnum.Scope.ALL));

            ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
            verify(notificationRepository).save(captor.capture());
            Notification saved = captor.getValue();
            assertEquals(ID, id);
            assertEquals(NotificationEnum.Category.NOTICE, saved.getCategory());
            assertEquals(NotificationEnum.Status.DRAFT, saved.getStatus());
            assertEquals("平台公告", saved.getTitle());
            assertEquals(ARTICLE_ID, saved.getArticleId());
            assertTrue(saved.getTargetIdentities().isEmpty());
            assertTrue(saved.getTargetClients().isEmpty());
        }

        @Test
        @DisplayName("文章不存在报错且不写入")
        void missingArticle() {
            when(articleApi.getArticle(ARTICLE_ID)).thenReturn(null);

            assertThrows(BusinessException.class, () -> notificationDomain.create(req(NotificationEnum.Scope.ALL)));
            verify(notificationRepository, never()).save(any());
        }

        @Test
        @DisplayName("文章隐藏报错且不写入")
        void hiddenArticle() {
            when(articleApi.getArticle(ARTICLE_ID)).thenReturn(article(false));

            assertThrows(BusinessException.class, () -> notificationDomain.create(req(NotificationEnum.Scope.ALL)));
            verify(notificationRepository, never()).save(any());
        }

        @Test
        @DisplayName("指定账号范围写入接收方并回填通知ID")
        @SuppressWarnings("unchecked")
        void accountTargets() {
            when(articleApi.getArticle(ARTICLE_ID)).thenReturn(article(true));
            when(notificationRepository.save(any())).thenReturn(ID);
            NotificationReq req = req(NotificationEnum.Scope.ACCOUNT);
            NotificationTargetReq target = new NotificationTargetReq();
            target.setAccountId(90001L);
            target.setIdentity(AccountEnum.Identity.CHANNEL);
            req.setTargets(List.of(target));

            notificationDomain.create(req);

            ArgumentCaptor<List<NotificationTarget>> captor = ArgumentCaptor.forClass(List.class);
            verify(notificationTargetRepository).saveBatch(captor.capture());
            NotificationTarget saved = captor.getValue().getFirst();
            assertEquals(ID, saved.getNotificationId());
            assertEquals(90001L, saved.getAccountId());
            assertEquals(AccountEnum.Identity.CHANNEL, saved.getIdentity());
        }
    }

    @Nested
    @DisplayName("草稿维护")
    class Maintain {

        @Test
        @DisplayName("已发布通知不可编辑")
        void updatePublished() {
            when(notificationRepository.get(ID)).thenReturn(notification(NotificationEnum.Status.PUBLISHED, NotificationEnum.Scope.ALL));
            NotificationReq req = req(NotificationEnum.Scope.ALL);
            req.setId(ID);

            assertThrows(BusinessException.class, () -> notificationDomain.update(req));
            verify(notificationRepository, never()).update(any());
        }

        @Test
        @DisplayName("草稿编辑重写标题快照并替换接收方")
        void updateDraft() {
            when(notificationRepository.get(ID)).thenReturn(notification(NotificationEnum.Status.DRAFT, NotificationEnum.Scope.ALL));
            when(articleApi.getArticle(ARTICLE_ID)).thenReturn(article(true));
            NotificationReq req = req(NotificationEnum.Scope.ALL);
            req.setId(ID);

            notificationDomain.update(req);

            ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
            verify(notificationRepository).update(captor.capture());
            assertEquals(ID, captor.getValue().getId());
            assertEquals("平台公告", captor.getValue().getTitle());
            verify(notificationTargetRepository).deleteByNotificationId(ID);
        }

        @Test
        @DisplayName("已撤回通知不可删除")
        void deleteRevoked() {
            when(notificationRepository.get(ID)).thenReturn(notification(NotificationEnum.Status.REVOKED, NotificationEnum.Scope.ALL));

            assertThrows(BusinessException.class, () -> notificationDomain.delete(ID));
            verify(notificationRepository, never()).delete(anyLong());
        }

        @Test
        @DisplayName("通知不存在报错")
        void deleteMissing() {
            when(notificationRepository.get(ID)).thenReturn(null);

            assertThrows(BusinessException.class, () -> notificationDomain.delete(ID));
        }
    }

    @Nested
    @DisplayName("发布与撤回")
    class Lifecycle {

        @Test
        @DisplayName("筛选范围无任何筛选时发布报错")
        void publishEmptyFilter() {
            when(notificationRepository.get(ID)).thenReturn(notification(NotificationEnum.Status.DRAFT, NotificationEnum.Scope.FILTER));

            assertThrows(BusinessException.class, () -> notificationDomain.publish(ID));
            verify(notificationRepository, never()).transit(anyLong(), any(), any(), any());
        }

        @Test
        @DisplayName("指定账号范围无接收方时发布报错")
        void publishNoTargets() {
            when(notificationRepository.get(ID)).thenReturn(notification(NotificationEnum.Status.DRAFT, NotificationEnum.Scope.ACCOUNT));
            when(notificationTargetRepository.count(ID)).thenReturn(0L);

            assertThrows(BusinessException.class, () -> notificationDomain.publish(ID));
            verify(notificationRepository, never()).transit(anyLong(), any(), any(), any());
        }

        @Test
        @DisplayName("已发布通知不可再次发布")
        void publishPublished() {
            when(notificationRepository.get(ID)).thenReturn(notification(NotificationEnum.Status.PUBLISHED, NotificationEnum.Scope.ALL));

            assertThrows(BusinessException.class, () -> notificationDomain.publish(ID));
        }

        @Test
        @DisplayName("并发下状态已变更时发布报错")
        void publishConcurrent() {
            when(notificationRepository.get(ID)).thenReturn(notification(NotificationEnum.Status.DRAFT, NotificationEnum.Scope.ALL));
            when(notificationRepository.transit(eq(ID), eq(NotificationEnum.Status.DRAFT), eq(NotificationEnum.Status.PUBLISHED), any()))
                    .thenReturn(0);

            assertThrows(BusinessException.class, () -> notificationDomain.publish(ID));
            verify(notificationPushApi, never()).published(anyLong());
        }

        @Test
        @DisplayName("发布后事务提交才广播")
        void publishPushAfterCommit() {
            TransactionSynchronizationManager.initSynchronization();
            when(notificationRepository.get(ID)).thenReturn(notification(NotificationEnum.Status.DRAFT, NotificationEnum.Scope.ALL));
            when(notificationRepository.transit(eq(ID), eq(NotificationEnum.Status.DRAFT), eq(NotificationEnum.Status.PUBLISHED), any()))
                    .thenReturn(1);

            notificationDomain.publish(ID);

            verify(notificationPushApi, never()).published(anyLong());
            TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
            verify(notificationPushApi).published(ID);
        }

        @Test
        @DisplayName("发布事务回滚不广播")
        void publishRollbackNoPush() {
            TransactionSynchronizationManager.initSynchronization();
            when(notificationRepository.get(ID)).thenReturn(notification(NotificationEnum.Status.DRAFT, NotificationEnum.Scope.ALL));
            when(notificationRepository.transit(eq(ID), eq(NotificationEnum.Status.DRAFT), eq(NotificationEnum.Status.PUBLISHED), any()))
                    .thenReturn(1);

            notificationDomain.publish(ID);
            TransactionSynchronizationManager.getSynchronizations()
                    .forEach(s -> s.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));

            verify(notificationPushApi, never()).published(anyLong());
        }

        @Test
        @DisplayName("草稿不可撤回")
        void revokeDraft() {
            when(notificationRepository.get(ID)).thenReturn(notification(NotificationEnum.Status.DRAFT, NotificationEnum.Scope.ALL));

            assertThrows(BusinessException.class, () -> notificationDomain.revoke(ID));
            verify(notificationRepository, never()).transit(anyLong(), any(), any(), any());
        }

        @Test
        @DisplayName("已发布通知撤回为 REVOKED")
        void revokePublished() {
            when(notificationRepository.get(ID)).thenReturn(notification(NotificationEnum.Status.PUBLISHED, NotificationEnum.Scope.ALL));
            when(notificationRepository.transit(eq(ID), eq(NotificationEnum.Status.PUBLISHED), eq(NotificationEnum.Status.REVOKED), any()))
                    .thenReturn(1);

            notificationDomain.revoke(ID);

            verify(notificationRepository).transit(eq(ID), eq(NotificationEnum.Status.PUBLISHED), eq(NotificationEnum.Status.REVOKED), any());
        }
    }

    private static NotificationReq req(NotificationEnum.Scope scope) {
        NotificationReq req = new NotificationReq();
        req.setArticleId(ARTICLE_ID);
        req.setScope(scope);
        return req;
    }

    private static ArticleRef article(boolean visible) {
        return ArticleRef.builder().id(ARTICLE_ID).title("平台公告").content("<p>正文</p>").visible(visible).build();
    }

    private static Notification notification(NotificationEnum.Status status, NotificationEnum.Scope scope) {
        return Notification.builder()
                .id(ID)
                .category(NotificationEnum.Category.NOTICE)
                .title("平台公告")
                .articleId(ARTICLE_ID)
                .scope(scope)
                .targetIdentities(List.of())
                .targetClients(List.of())
                .status(status)
                .build();
    }
}
