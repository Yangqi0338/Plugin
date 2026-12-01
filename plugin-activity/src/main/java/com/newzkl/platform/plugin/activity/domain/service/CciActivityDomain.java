package com.newzkl.platform.plugin.activity.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityAggregateDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityGoodsDTO;
import com.newzkl.platform.plugin.activity.model.query.CciActivityQuery;
import com.newzkl.platform.plugin.activity.model.req.CciActivitySaveReq;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;

import java.time.LocalDateTime;
import java.util.List;

/**
 * CCI 分销活动领域服务
 *
 * <p>活动保存为多表原子写 (活动 + 奖励行 + 商品行), 事务落本领域服务;
 * 下单/C 端高频读走 Redis 缓存聚合, 活动保存/状态流转/选品变更后写后删</p>
 *
 * @author noah
 */
public interface CciActivityDomain {

    /**
     * 新建活动
     *
     * <p>奖励 5 行 (代际 0-4) 必填, 选品商品快照按当刻商品信息固化, 活动置 NOT_START</p>
     *
     * @param req 保存入参
     * @return 新活动ID
     */
    Long create(CciActivitySaveReq req);

    /**
     * 编辑活动
     *
     * <p>仅未开始/进行中/已暂停可编辑, 奖励行与商品行整体替换, 写后删缓存</p>
     *
     * @param req 保存入参 (id 必带)
     */
    void update(CciActivitySaveReq req);

    /**
     * 暂停活动
     *
     * <p>未开始/进行中可暂停, 写后删缓存</p>
     *
     * @param id 活动ID
     */
    void pause(Long id);

    /**
     * 恢复活动
     *
     * <p>已暂停恢复, 按当前时间推算回 NOT_START/RUNNING/ENDED, 写后删缓存</p>
     *
     * @param id 活动ID
     */
    void resume(Long id);

    /**
     * 作废活动
     *
     * <p>未开始/进行中/已暂停可作废, 终态不可逆, 写后删缓存</p>
     *
     * @param id 活动ID
     */
    void invalid(Long id);

    /**
     * 分页查询活动
     *
     * @param query 活动查询
     * @return 活动分页
     */
    Page<CciActivityDTO> page(CciActivityQuery query);

    /**
     * 活动详情 (含奖励配置)
     *
     * @param id 活动ID
     * @return 活动聚合, 不存在返回 null
     */
    CciActivityAggregateDTO detailAggregate(Long id);

    /**
     * 活动详情 (按编号, 含奖励配置)
     *
     * @param activityNo 活动编号
     * @return 活动聚合, 不存在返回 null
     */
    CciActivityAggregateDTO detailAggregateByNo(String activityNo);

    /**
     * 判断活动当前是否可用
     *
     * <p>可用 = 存在且状态为进行中 (或未开始但已到开始时间) 且当前时间未过结束时间;
     * 走缓存聚合。失败原因细分由调用方取 {@link #detailAggregate} 自行判断</p>
     *
     * @param activityId 活动ID
     * @return 可用返回 true
     */
    boolean checkActivityUsable(Long activityId);

    /**
     * 判断活动聚合在指定时点是否可用
     *
     * <p>纯判定函数, 供状态机与单测复用</p>
     *
     * @param aggregate 活动聚合
     * @param now 判定时点
     * @return 可用返回 true
     */
    boolean usableAt(CciActivityAggregateDTO aggregate, LocalDateTime now);

    /**
     * 活动有效商品的 SPU ID 集
     *
     * @param activityId 活动ID
     * @return SPU ID 集, 活动无有效商品返回空集
     */
    List<Long> validSpuIds(Long activityId);

    /**
     * 活动有效商品集
     *
     * @param activityId 活动ID
     * @return 有效商品行, 无则空集
     */
    List<CciActivityGoodsDTO> listGoods(Long activityId);

    /**
     * 按铺货 SPU 行 ID 集查有效商品
     *
     * <p>C 端活动专区按铺货 SPU 行 ID (goodsId) 集批量取数用</p>
     *
     * @param goodsIds 铺货 SPU 行 ID (store_goods 主键) 集
     * @return 有效商品行, 无则空集
     */
    List<CciActivityGoodsDTO> listGoodsByIds(List<Long> goodsIds);

    /**
     * 活动有效商品数
     *
     * @param activityId 活动ID
     * @return 商品数
     */
    long goodsCount(Long activityId);

    /**
     * 按时间推算批量流转活动状态 (定时任务入口)
     *
     * <p>到点未开始 (startTime<=now) 置进行中; 已过结束时间 (endTime<now) 的
     * 未开始/进行中活动置已结束; C 端可用性由 usableAt 时间窗判定兜底</p>
     *
     * @param now 判定时点
     * @return 流转行数
     */
    int advanceStateByTime(LocalDateTime now);

    /**
     * 按 SPU 商品销售状态联动活动商品失效标记
     *
     * <p>商品上下架事件入口: 在售恢复 NORMAL, 其余状态 (平台下架/供应商下架/仓库中等) 置 INVALID,
     * 覆盖写幂等, 不区分行 state (人工移除与失效标记解耦)</p>
     *
     * @param spuIds SPU ID 集
     * @param newState 商品新销售状态
     */
    void syncGoodsValidFlag(List<Long> spuIds, SpuEnum.State newState);
}
