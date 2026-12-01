package com.newzkl.platform.plugin.activity.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityDTO;
import com.newzkl.platform.plugin.activity.model.query.CciActivityQuery;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;

import java.time.LocalDateTime;
import java.util.List;

/**
 * CCI 分销活动仓储
 *
 * @author noah
 */
public interface CciActivityRepository {

    /**
     * 新建活动
     *
     * @param dto 活动领域对象
     * @return 新活动ID
     */
    Long create(CciActivityDTO dto);

    /**
     * 编辑活动 (按 id 全量更新)
     *
     * @param dto 活动领域对象 (id 必带)
     * @return 更新行数
     */
    int update(CciActivityDTO dto);

    /**
     * 活动详情
     *
     * @param id 活动ID
     * @return 活动领域对象, 不存在返回 null
     */
    CciActivityDTO detail(Long id);

    /**
     * 活动详情 (按编号)
     *
     * @param activityNo 活动编号
     * @return 活动领域对象, 不存在返回 null
     */
    CciActivityDTO detailByNo(String activityNo);

    /**
     * 分页查询活动
     *
     * @param query 活动查询
     * @return 活动分页
     */
    Page<CciActivityDTO> page(CciActivityQuery query);

    /**
     * 按 ID 集批量查活动
     *
     * @param ids 活动 ID 集
     * @return 活动列表, 无则空列表
     */
    List<CciActivityDTO> listByIds(List<Long> ids);

    /**
     * 更新活动状态
     *
     * @param id 活动ID
     * @param state 目标状态
     * @return 更新行数
     */
    int updateState(Long id, CciActivityEnum.State state);

    /**
     * 到点未开始的活动批量置进行中
     *
     * @param now 判定时点
     * @return 更新行数
     */
    int startDueActivities(LocalDateTime now);

    /**
     * 已过结束时间的未开始/进行中活动批量置已结束
     *
     * @param now 判定时点
     * @return 更新行数
     */
    int endExpiredActivities(LocalDateTime now);
}
