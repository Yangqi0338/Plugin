package com.newzkl.platform.plugin.notification.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.notification.infrastructure.entity.DynamicDO;
import com.newzkl.platform.plugin.notification.model.enums.DynamicEnum;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * 智能可信动态 DAO
 *
 * @author noah
 */
@Mapper
@Repository
public interface DynamicDAO extends BaseMapper<DynamicDO> {

    /**
     * 构造查询条件
     *
     * @param visible  是否可见, 可空
     * @param lastTime 上一条动态的业务事件时间, 增量拉取游标, 可空
     * @return 查询条件
     */
    default BaseLambdaQueryWrapper<DynamicDO> getLw(Boolean visible, LocalDateTime lastTime) {
        BaseLambdaQueryWrapper<DynamicDO> lw = new BaseLambdaQueryWrapper<>();
        lw.eq(visible != null, DynamicDO::getVisible, visible)
                .lt(lastTime != null, DynamicDO::getBizTime, lastTime)
                .orderByDesc(DynamicDO::getBizTime);
        return lw;
    }

    /**
     * 查最新可见动态, 按类型编码过滤
     *
     * @param limit     条数
     * @param typeCodes 启用的类型编码集合
     * @return 可见动态集合, 按业务事件时间倒序
     */
    default List<DynamicDO> listLatest(int limit, Collection<Integer> typeCodes) {
        BaseLambdaQueryWrapper<DynamicDO> lw = getLw(true, null);
        lw.notEmptyIn(DynamicDO::getEventType, typeCodes);
        lw.last("limit " + limit);
        return selectList(lw);
    }

    /**
     * 按类型与日期查隐藏原始行
     *
     * @param eventType 动态类型
     * @param eventDate 事件日期
     * @return 原始行集合, 不含已删除数据
     */
    default List<DynamicDO> listInvisibleRaw(DynamicEnum.Type eventType, String eventDate) {
        return selectList(new BaseLambdaQueryWrapper<DynamicDO>()
                .eq(DynamicDO::getEventType, eventType)
                .eq(DynamicDO::getEventDate, eventDate)
                .eq(DynamicDO::getKind, DynamicEnum.Kind.RAW)
                .eq(DynamicDO::getVisible, false));
    }

    /**
     * 汇总行插入或按唯一键更新
     *
     * @param summaryRow 汇总行
     */
    @Insert("""
            INSERT INTO notification_dynamic (id, event_type, kind, visible, biz_no, metric_value,
                                             biz_time, event_date, create_time)
            VALUES (#{row.id}, #{row.eventType}, #{row.kind}, #{row.visible}, #{row.bizNo},
                    #{row.metricValue}, #{row.bizTime}, #{row.eventDate}, CURRENT_TIMESTAMP)
            ON DUPLICATE KEY UPDATE metric_value = VALUES(metric_value),
                update_time = CURRENT_TIMESTAMP
            """)
    void upsertSummary(@Param("row") DynamicDO summaryRow);
}
