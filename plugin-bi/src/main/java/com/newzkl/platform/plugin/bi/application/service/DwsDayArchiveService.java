package com.newzkl.platform.plugin.bi.application.service;

import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;

import java.time.LocalDateTime;

/**
 * BI 日宽表归档服务
 *
 * <p>把实时宽表中业务时间早于归档线的历史增量按自身业务日期搬进日宽表, 并从实时表
 * 按主键清理本批次记录。由 {@code DwsDayArchiveTask} 逐表调度, 事务边界在本服务的公开方法上。</p>
 */
public interface DwsDayArchiveService {

    /**
     * 归档单张实时表
     *
     * <p>分批查询 {@code eventTime < cutoff} 的记录, 每条按自身 {@code eventTime} 计算
     * businessDate 写入日表, 随后按本批次主键删除实时记录。
     * 任一步失败实时数据保留, 可在下次调度时补偿重跑。</p>
     *
     * @param entityClass 实时宽表实体
     * @param cutoff      归档截止时间(当天 00:00:00), 严格小于
     */
    void archiveOneTable(Class<? extends BIBaseDO> entityClass, LocalDateTime cutoff);
}
