package com.newzkl.platform.plugin.bi.infrastructure.dao;

import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import org.apache.ibatis.annotations.Param;
import org.checkerframework.checker.units.qual.A;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 实时宽表通用 DAO(MyBatis + XML)
 *
 * <p>表名由调用方传入(经 {@link TableNameResolver} 解析), insert 按实体非 null 字段动态拼接列。
 * 不包含租户/端的查询条件 —— client 是宽表归属端(由 @BITableName 决定), 不是租户过滤条件。</p>
 */
@Repository
public interface RealtimeWideTableDAO {

    /**
     * 动态列插入(不带 IGNORE)
     *
     * @return 影响行数; event_id 唯一键冲突会抛 {@code DuplicateKeyException}, 由仓储层判定为幂等命中并返回 0
     */
    int insert(String tableName, Set<String> columns, Collection<Object> values);

    /** SUM(指定字段), 通用所有数值字段 */
    Money sumField(String tableName, String fieldName);
    
    BizCountMap sumMapOne(String tableName, @Param(Constants.WRAPPER) AbstractWrapper<?, ?, ?> wrapper, @Param("query") QuerySupport querySupport);

    /** 行数 */
    int count(String tableName);

    /** 查询全部行(无条件, 供归档) */
    List<Map<String, Object>> selectAll(String tableName);

    /** 清空表 */
    void deleteAll(String tableName);

    /**
     * 按 eventTime 分批查询待归档记录
     *
     * <p>归档用: {@code event_time < cutoff} 即"今天 00:00 之前发生"的历史数据;
     * {@code event_time} 为 NULL 的记录不满足比较条件, 不会被选中(也无法归档)。</p>
     *
     * @param tableName 实时宽表名
     * @param cutoff    归档截止时间(当天 00:00:00), 严格小于
     * @param limit     单批条数
     */
    List<Map<String, Object>> selectByEventTimeBefore(String tableName, LocalDateTime cutoff, int limit);

    /**
     * 按主键精确删除(归档成功后清理本批次)
     *
     * @param tableName 实时宽表名
     * @param ids       本批次已成功写入日表的主键
     */
    void deleteByIds(String tableName, Collection<Long> ids);

    /**
     * 实体转列名 Map(列名 -> 非 null 值)
     * 列名用 MyBatis-Plus 内置 camelToUnderline 转换, 过滤 class
     *
     * <p>主键在落库前补齐: 宽表插入走自定义 XML(非 MyBatis-Plus insert), 不会触发
     * {@code @TableId(ASSIGN_ID)} 的主键填充, 而 id 列 NOT NULL 且无 AUTO_INCREMENT,
     * 缺列会直接触发约束错误</p>
     */
    static Map<String, Object> entityColumns(BIBaseDO entity) {
        if (entity.getId() == null) {
            entity.setId(SnowflakeGenerator.getSnowflakeId());
        }
        Map<String, Object> map = new LinkedHashMap<>();
        try {
            java.beans.BeanInfo bi = java.beans.Introspector.getBeanInfo(entity.getClass());
            for (java.beans.PropertyDescriptor pd : bi.getPropertyDescriptors()) {
                String name = pd.getName();
                if ("class".equals(name)) {
                    continue;
                }
                Object val = pd.getReadMethod().invoke(entity);
                if (val != null) {
                    map.put(StringUtils.camelToUnderline(name), val);
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("BIBaseDO 字段反射失败", e);
        }
        return map;
    }
}
