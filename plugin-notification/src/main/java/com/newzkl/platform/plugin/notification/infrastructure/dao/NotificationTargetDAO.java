package com.newzkl.platform.plugin.notification.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.notification.infrastructure.entity.NotificationTargetDO;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 站内信指定接收方 DAO
 *
 * @author KC
 */
@Mapper
@Repository
public interface NotificationTargetDAO extends BaseMapper<NotificationTargetDO> {

    /**
     * 构建按通知查询条件
     *
     * @param notificationId 通知ID
     * @return lambda 查询包装器
     */
    default BaseLambdaQueryWrapper<NotificationTargetDO> getLw(Long notificationId) {
        BaseLambdaQueryWrapper<NotificationTargetDO> lw = new BaseLambdaQueryWrapper<>();
        lw.eq(NotificationTargetDO::getNotificationId, notificationId);
        return lw;
    }
}
