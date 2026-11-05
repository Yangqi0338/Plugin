package com.newzkl.platform.plugin.notification.domain.service;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.notification.model.dto.Notification;
import com.newzkl.platform.plugin.notification.model.dto.NotificationTarget;
import com.newzkl.platform.plugin.notification.model.enums.NotificationEnum;
import com.newzkl.platform.plugin.notification.model.vo.NotificationReceiverVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link NotificationVisibility} 可见性判定测试
 *
 * @author KC
 */
@DisplayName("站内信可见性")
class NotificationVisibilityTest {

    /** 渠道商接收方 */
    private static final NotificationReceiverVO CHANNEL =
            new NotificationReceiverVO(90001L, AccountEnum.Identity.CHANNEL, AccountEnum.Client.CHANNEL);

    /** 同账号供应商身份接收方 */
    private static final NotificationReceiverVO SAME_ACCOUNT_SUPPLIER =
            new NotificationReceiverVO(90001L, AccountEnum.Identity.SUPPLIER, AccountEnum.Client.SUPPLIER);

    /** 服务商接收方 */
    private static final NotificationReceiverVO PARTNER =
            new NotificationReceiverVO(90002L, AccountEnum.Identity.PARTNER, AccountEnum.Client.PARTNER);

    @Test
    @DisplayName("全站已发布对任意身份可见")
    void all() {
        assertTrue(NotificationVisibility.visible(published(NotificationEnum.Scope.ALL, List.of(), List.of()), List.of(), PARTNER));
    }

    @Test
    @DisplayName("筛选命中身份可见, 未命中不可见")
    void filterIdentity() {
        Notification n = published(NotificationEnum.Scope.FILTER, List.of(AccountEnum.Identity.CHANNEL), List.of());

        assertTrue(NotificationVisibility.visible(n, List.of(), CHANNEL));
        assertFalse(NotificationVisibility.visible(n, List.of(), SAME_ACCOUNT_SUPPLIER));
    }

    @Test
    @DisplayName("身份与客户端筛选取并集")
    void filterUnion() {
        Notification n = published(NotificationEnum.Scope.FILTER,
                List.of(AccountEnum.Identity.SUPPLIER), List.of(AccountEnum.Client.PARTNER));

        assertTrue(NotificationVisibility.visible(n, List.of(), SAME_ACCOUNT_SUPPLIER));
        assertTrue(NotificationVisibility.visible(n, List.of(), PARTNER));
        assertFalse(NotificationVisibility.visible(n, List.of(), CHANNEL));
    }

    @Test
    @DisplayName("客户端为空时只按身份判定")
    void filterNullClient() {
        Notification n = published(NotificationEnum.Scope.FILTER, List.of(), List.of(AccountEnum.Client.CHANNEL));
        NotificationReceiverVO noClient = new NotificationReceiverVO(90001L, AccountEnum.Identity.CHANNEL, null);

        assertFalse(NotificationVisibility.visible(n, List.of(), noClient));
    }

    @Test
    @DisplayName("指定账号区分身份")
    void accountIdentity() {
        Notification n = published(NotificationEnum.Scope.ACCOUNT, List.of(), List.of());
        List<NotificationTarget> targets = List.of(NotificationTarget.builder()
                .notificationId(n.getId()).accountId(90001L).identity(AccountEnum.Identity.CHANNEL).build());

        assertTrue(NotificationVisibility.visible(n, targets, CHANNEL));
        assertFalse(NotificationVisibility.visible(n, targets, SAME_ACCOUNT_SUPPLIER));
        assertFalse(NotificationVisibility.visible(n, targets, PARTNER));
    }

    @Test
    @DisplayName("草稿与撤回不可见")
    void notPublished() {
        Notification draft = published(NotificationEnum.Scope.ALL, List.of(), List.of());
        draft.setStatus(NotificationEnum.Status.DRAFT);
        Notification revoked = published(NotificationEnum.Scope.ALL, List.of(), List.of());
        revoked.setStatus(NotificationEnum.Status.REVOKED);

        assertFalse(NotificationVisibility.visible(draft, List.of(), CHANNEL));
        assertFalse(NotificationVisibility.visible(revoked, List.of(), CHANNEL));
    }

    private static Notification published(NotificationEnum.Scope scope, List<AccountEnum.Identity> identities,
                                          List<AccountEnum.Client> clients) {
        return Notification.builder()
                .id(80001L)
                .category(NotificationEnum.Category.NOTICE)
                .scope(scope)
                .targetIdentities(identities)
                .targetClients(clients)
                .status(NotificationEnum.Status.PUBLISHED)
                .build();
    }
}
