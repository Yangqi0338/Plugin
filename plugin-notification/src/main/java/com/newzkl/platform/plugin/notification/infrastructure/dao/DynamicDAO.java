package com.newzkl.platform.plugin.notification.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.notification.infrastructure.entity.DynamicDO;
import com.newzkl.platform.plugin.notification.model.enums.DynamicEnum;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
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
     * 按类型与日期统计可见原始行数
     *
     * @param typeCodes 类型编码集合
     * @param eventDate 事件日期
     * @return 行数 (kind=RAW 且 visible)
     */
    default long countVisibleRaw(Collection<Integer> typeCodes, String eventDate) {
        Long count = selectCount(new BaseLambdaQueryWrapper<DynamicDO>()
                .in(DynamicDO::getEventType, typeCodes)
                .eq(DynamicDO::getEventDate, eventDate)
                .eq(DynamicDO::getKind, DynamicEnum.Kind.RAW)
                .eq(DynamicDO::getVisible, true));
        return count == null ? 0L : count;
    }

    /**
     * 按类型与日期去重业务单号统计可见原始行数
     *
     * @param typeCodes 类型编码集合
     * @param eventDate 事件日期
     * @return 去重业务单号数 (kind=RAW 且 visible)
     */
    @Select("""
            <script>
            SELECT COUNT(DISTINCT biz_no) FROM notification_dynamic
            WHERE kind = 1 AND visible = 1 AND event_date = #{eventDate}
              AND event_type IN
              <foreach collection="typeCodes" item="code" open="(" separator="," close=")">#{code}</foreach>
            </script>
            """)
    long countDistinctBizNo(@Param("typeCodes") Collection<Integer> typeCodes, @Param("eventDate") String eventDate);

    /**
     * 按类型与日期取可见原始行统计数值最大值
     *
     * @param typeCodes 类型编码集合
     * @param eventDate 事件日期
     * @return metric_value 最大值, 无非空值返回 null
     */
    @Select("""
            <script>
            SELECT MAX(metric_value) FROM notification_dynamic
            WHERE kind = 1 AND visible = 1 AND event_date = #{eventDate} AND metric_value IS NOT NULL
              AND event_type IN
              <foreach collection="typeCodes" item="code" open="(" separator="," close=")">#{code}</foreach>
            </script>
            """)
    Long maxMetricValue(@Param("typeCodes") Collection<Integer> typeCodes, @Param("eventDate") String eventDate);

    /**
     * 任务计次聚合: 一般任务按去重业务单号计 1 次, 视频批次事件按批次条数(metric_value)计
     *
     * @param typeCodes     类型编码集合
     * @param videoTypeCode 视频批次类型编码, 命中该类型的业务单按条数计次
     * @param eventDate     事件日期
     * @return 任务次数
     */
    @Select("""
            <script>
            SELECT COALESCE(SUM(per_event), 0) FROM (
                SELECT biz_no,
                       CASE WHEN MAX(event_type = #{videoTypeCode}) = 1
                            THEN MAX(CASE WHEN event_type = #{videoTypeCode} THEN metric_value ELSE 0 END)
                            ELSE 1 END AS per_event
                FROM notification_dynamic
                WHERE kind = 1 AND visible = 1 AND event_date = #{eventDate}
                  AND event_type IN
                  <foreach collection="typeCodes" item="code" open="(" separator="," close=")">#{code}</foreach>
                GROUP BY biz_no
            ) t
            </script>
            """)
    long sumTaskCount(@Param("typeCodes") Collection<Integer> typeCodes,
                      @Param("videoTypeCode") Integer videoTypeCode, @Param("eventDate") String eventDate);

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
