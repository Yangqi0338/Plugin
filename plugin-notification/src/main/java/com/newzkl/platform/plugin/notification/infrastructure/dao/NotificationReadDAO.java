package com.newzkl.platform.plugin.notification.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.plugin.notification.infrastructure.entity.NotificationReadDO;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 站内信已读回执 DAO
 *
 * @author KC
 */
@Mapper
@Repository
public interface NotificationReadDAO extends BaseMapper<NotificationReadDO> {
}
