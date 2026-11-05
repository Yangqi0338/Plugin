package com.newzkl.platform.plugin.notification.infrastructure.adapt.repository;

import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.notification.domain.adapt.repository.NotificationTargetRepository;
import com.newzkl.platform.plugin.notification.infrastructure.dao.NotificationTargetDAO;
import com.newzkl.platform.plugin.notification.infrastructure.entity.NotificationTargetDO;
import com.newzkl.platform.plugin.notification.model.dto.NotificationTarget;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.List;

/**
 * 站内信指定接收方仓储实现
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class NotificationTargetRepositoryImpl extends RepositorySupport implements NotificationTargetRepository {

    private final NotificationTargetDAO notificationTargetDAO;

    @Override
    public void saveBatch(List<NotificationTarget> targets) {
        if (targets == null || targets.isEmpty()) {
            return;
        }
        notificationTargetDAO.insert(TransferUtils.transfers(targets, NotificationTargetDO.class));
    }

    @Override
    public int deleteByNotificationId(Long notificationId) {
        return notificationTargetDAO.delete(notificationTargetDAO.getLw(notificationId));
    }

    @Override
    public List<NotificationTarget> list(Long notificationId) {
        List<NotificationTargetDO> list = notificationTargetDAO.selectList(notificationTargetDAO.getLw(notificationId));
        return list == null ? Collections.emptyList() : TransferUtils.transfers(list, NotificationTarget.class);
    }

    @Override
    public long count(Long notificationId) {
        return notificationTargetDAO.selectCount(notificationTargetDAO.getLw(notificationId));
    }
}
