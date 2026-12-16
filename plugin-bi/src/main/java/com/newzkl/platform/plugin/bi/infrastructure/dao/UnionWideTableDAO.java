package com.newzkl.platform.plugin.bi.infrastructure.dao;

import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 跨表宽表 DAO(MyBatis + XML)
 *
 * <p>把实时宽表与日宽表 UNION ALL 之后在**合并集合**上做分组/排序/限制, 供需要跨表 TOP-N 的指标使用。
 * 表名由调用方经 {@link TableNameResolver} 解析后传入; 两侧列清单见 {@link #allColumns(Class)}</p>
 */
@Repository
public interface UnionWideTableDAO {

    /**
     * 跨表分组聚合: {@code (SELECT ... FROM 实时表 [条件] UNION ALL SELECT ... FROM 日表 [条件])} 外层
     * 再按 {@code query} 声明做 GROUP BY / ORDER BY / LIMIT
     *
     * @param realtimeTable 实时宽表名
     * @param dayTable      日宽表名
     * @param columns       两侧共用的列清单(逗号分隔, 见 {@link #allColumns(Class)})
     * @param dimFilters    维度列等值过滤(为 null 或空不按维度过滤)
     * @param inFilters     维度列集合过滤(空集合落恒假条件)
     * @param fromTime      实时表事件时间下界(含), 为 null 不限
     * @param toTime        实时表事件时间上界(含), 为 null 不限
     * @param fromDate      日表业务日期下界(含), 为 null 不限
     * @param toDate        日表业务日期上界(含), 为 null 不限
     * @param query         字段/分组/排序/限制声明
     * @return 聚合结果(行顺序即 SQL 的 order by 结果)
     */
    BizCountMap sumUnionMapOne(@Param("realtimeTable") String realtimeTable,
                               @Param("dayTable") String dayTable,
                               @Param("columns") String columns,
                               @Param("dimFilters") Map<String, Object> dimFilters,
                               @Param("inFilters") Map<String, Collection<?>> inFilters,
                               @Param("fromTime") LocalDateTime fromTime,
                               @Param("toTime") LocalDateTime toTime,
                               @Param("fromDate") LocalDate fromDate,
                               @Param("toDate") LocalDate toDate,
                               @Param("query") QuerySupport query);

    /**
     * 实体全部列(蛇形, 排除 {@code id})
     *
     * <p>实时表与日表的**共有列**: 日表只比实时表多业务日期, 而该列不在实体上, 故两侧可共用本清单。
     * 与 {@link RealtimeWideTableDAO#entityColumns} 用同一套驼峰转下划线规则, 保证与插入时的列名一致</p>
     */
    static Set<String> allColumns(Class<? extends BIBaseDO> entityClass) {
        Set<String> columns = new LinkedHashSet<>();
        Class<?> cur = entityClass;
        while (cur != null && cur != Object.class) {
            for (Field field : cur.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || Modifier.isTransient(field.getModifiers())) {
                    continue;
                }
                if ("id".equals(field.getName())) {
                    continue;
                }
                columns.add(StringUtils.camelToUnderline(field.getName()));
            }
            cur = cur.getSuperclass();
        }
        return columns;
    }
}
