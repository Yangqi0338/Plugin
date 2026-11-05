package com.newzkl.platform.plugin.notification.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.notification.domain.adapt.repository.NotificationRepository;
import com.newzkl.platform.plugin.notification.infrastructure.dao.NotificationDAO;
import com.newzkl.platform.plugin.notification.infrastructure.entity.NotificationDO;
import com.newzkl.platform.plugin.notification.model.dto.Notification;
import com.newzkl.platform.plugin.notification.model.dto.NotificationInbox;
import com.newzkl.platform.plugin.notification.model.enums.NotificationEnum;
import com.newzkl.platform.plugin.notification.model.query.NotificationAdminQuery;
import com.newzkl.platform.plugin.notification.model.query.NotificationInboxQuery;
import com.newzkl.platform.plugin.notification.model.vo.NotificationReceiverVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 站内信仓储实现
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class NotificationRepositoryImpl extends RepositorySupport implements NotificationRepository {

    private final NotificationDAO notificationDAO;

    @Override
    public Long save(Notification notification) {
        NotificationDO notificationDO = TransferUtils.transfer(notification, NotificationDO.class);
        notificationDAO.insert(notificationDO);
        return notificationDO.getId();
    }

    @Override
    public int update(Notification notification) {
        return notificationDAO.updateById(TransferUtils.transfer(notification, NotificationDO.class));
    }

    @Override
    public int delete(Long id) {
        return notificationDAO.deleteById(id);
    }

    @Override
    public Notification get(Long id) {
        NotificationDO notificationDO = notificationDAO.selectById(id);
        return notificationDO == null ? null : TransferUtils.transfer(notificationDO, Notification.class);
    }

    @Override
    public Page<Notification> page(NotificationAdminQuery query) {
        Page<NotificationDO> page = notificationDAO.selectPage(RepositorySupport.page(query), notificationDAO.getLw(query));
        return TransferUtils.transferPage(page, Notification.class);
    }

    @Override
    public int transit(Long id, NotificationEnum.Status from, NotificationEnum.Status to, LocalDateTime time) {
        return notificationDAO.transit(id, from, to, time);
    }

    @Override
    public Page<NotificationInbox> pageInbox(NotificationInboxQuery query, NotificationReceiverVO receiver) {
        return notificationDAO.pageInbox(RepositorySupport.page(query), query, receiver.accountId(),
                receiver.identity().getCode(), receiver.identityJson(), receiver.clientJson());
    }

    @Override
    public long countUnread(NotificationReceiverVO receiver) {
        return notificationDAO.countUnread(receiver.accountId(), receiver.identity().getCode(),
                receiver.identityJson(), receiver.clientJson());
    }

    @Override
    public Notification getVisible(Long id, NotificationReceiverVO receiver) {
        NotificationDO notificationDO = notificationDAO.getVisible(id, receiver.accountId(),
                receiver.identity().getCode(), receiver.identityJson(), receiver.clientJson());
        return notificationDO == null ? null : TransferUtils.transfer(notificationDO, Notification.class);
    }

    @Override
    public List<Long> listUnreadIds(NotificationEnum.Category category, NotificationReceiverVO receiver) {
        return notificationDAO.listUnreadIds(category == null ? null : category.getCode(), receiver.accountId(),
                receiver.identity().getCode(), receiver.identityJson(), receiver.clientJson());
    }
}
