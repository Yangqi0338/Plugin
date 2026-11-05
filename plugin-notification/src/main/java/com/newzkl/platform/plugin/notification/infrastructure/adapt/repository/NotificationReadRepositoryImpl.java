package com.newzkl.platform.plugin.notification.infrastructure.adapt.repository;

import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.plugin.notification.domain.adapt.repository.NotificationReadRepository;
import com.newzkl.platform.plugin.notification.infrastructure.dao.NotificationReadDAO;
import com.newzkl.platform.plugin.notification.infrastructure.entity.NotificationReadDO;
import com.newzkl.platform.plugin.notification.model.vo.NotificationReceiverVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 站内信已读回执仓储实现
 *
 * <p>回执依赖唯一索引 (notificationId, accountId, identity) 幂等, 主键冲突视为已读</p>
 *
 * @author KC
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class NotificationReadRepositoryImpl extends RepositorySupport implements NotificationReadRepository {

    private final NotificationReadDAO notificationReadDAO;

    @Override
    public boolean markRead(Long notificationId, NotificationReceiverVO receiver, LocalDateTime readTime) {
        try {
            notificationReadDAO.insert(toDO(notificationId, receiver, readTime));
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    @Override
    public void markReadBatch(List<Long> notificationIds, NotificationReceiverVO receiver, LocalDateTime readTime) {
        if (notificationIds == null || notificationIds.isEmpty()) {
            return;
        }
        // 逐条 INSERT 忽略唯一索引冲突(保留首读时间); read-all 通常数十条, 成本可接受
        notificationIds.forEach(id -> markRead(id, receiver, readTime));
    }

    private static NotificationReadDO toDO(Long notificationId, NotificationReceiverVO receiver, LocalDateTime readTime) {
        NotificationReadDO readDO = new NotificationReadDO();
        readDO.setNotificationId(notificationId);
        readDO.setAccountId(receiver.accountId());
        readDO.setIdentity(receiver.identity());
        readDO.setReadTime(readTime);
        return readDO;
    }
}
