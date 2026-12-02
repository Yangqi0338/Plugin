package com.newzkl.platform.plugin.activity.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.activity.infrastructure.entity.CciActivityOrderRelationDO;
import com.newzkl.platform.plugin.activity.model.dto.CciMonthAggregationDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciMonthRevenueRowDTO;
import com.newzkl.platform.plugin.activity.model.query.CciBillOrderQuery;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * CCI 活动订单关联 DAO
 *
 * @author noah
 */
@Mapper
public interface CciActivityOrderRelationDAO extends BaseMapper<CciActivityOrderRelationDO> {

    /**
     * 构建单订单关联查询条件
     *
     * @param orderId 订单ID
     * @return 查询条件包装
     */
    default BaseLambdaQueryWrapper<CciActivityOrderRelationDO> getLw(Long orderId) {
        BaseLambdaQueryWrapper<CciActivityOrderRelationDO> wrapper = new BaseLambdaQueryWrapper<>(CciActivityOrderRelationDO.class);
        wrapper.eq(CciActivityOrderRelationDO::getOrderId, orderId);
        return wrapper;
    }

    /**
     * 构建订单集关联查询条件
     *
     * @param orderIds 订单ID集合
     * @return 查询条件包装
     */
    default BaseLambdaQueryWrapper<CciActivityOrderRelationDO> getLwIn(List<Long> orderIds) {
        BaseLambdaQueryWrapper<CciActivityOrderRelationDO> wrapper = new BaseLambdaQueryWrapper<>(CciActivityOrderRelationDO.class);
        wrapper.in(CciActivityOrderRelationDO::getOrderId, orderIds);
        return wrapper;
    }

    /**
     * 按时间窗口聚合订单汇总
     *
     * @param start 窗口起点 (含)
     * @param end 窗口终点 (不含)
     * @return 聚合结果 (窗口无订单时计数为 0, 金额为 0)
     */
    @Select("SELECT COUNT(*) AS orderCount, COUNT(DISTINCT spu_id) AS goodsCount, "
            + "COUNT(DISTINCT reporter_account_id) AS userCount, IFNULL(SUM(goods_amount), 0) AS goodsAmountTotal "
            + "FROM cci_activity_order_relation "
            + "WHERE del_flag = 0 AND create_time >= #{start} AND create_time < #{end}")
    CciMonthAggregationDTO aggregateByWindow(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    /**
     * 按时间窗口游标分批读营收统计行
     *
     * @param start 窗口起点 (含)
     * @param end 窗口终点 (不含)
     * @param lastOrderId 游标 (上一批最后一条的订单ID, 首批传 0)
     * @param limit 批大小
     * @return 营收统计行 (orderId 升序, 仅携商品金额快照非空行)
     */
    @Select("SELECT order_id AS orderId, reporter_account_id AS reporterAccountId, goods_amount AS goodsAmount "
            + "FROM cci_activity_order_relation "
            + "WHERE del_flag = 0 AND create_time >= #{start} AND create_time < #{end} "
            + "AND goods_amount IS NOT NULL AND reporter_account_id IS NOT NULL AND order_id > #{lastOrderId} "
            + "ORDER BY order_id ASC LIMIT #{limit}")
    List<CciMonthRevenueRowDTO> listRevenueWindow(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end,
                                                  @Param("lastOrderId") Long lastOrderId, @Param("limit") int limit);

    /**
     * 判断下单人是否已出现在时间窗口 (实时累加人数去重; 当前订单关联行已落库, 按订单ID排除自身)
     *
     * @param start 窗口起点 (含)
     * @param end 窗口终点 (不含)
     * @param orderId 当前订单ID (排除自身)
     * @param accountId 下单人账号ID
     * @return 1 = 已出现, 0 = 窗口首单
     */
    @Select("SELECT EXISTS(SELECT 1 FROM cci_activity_order_relation "
            + "WHERE del_flag = 0 AND create_time >= #{start} AND create_time < #{end} "
            + "AND reporter_account_id = #{accountId} AND order_id <> #{orderId})")
    int existsBuyerInWindow(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end,
                            @Param("orderId") Long orderId, @Param("accountId") Long accountId);

    /**
     * 判断商品是否已出现在时间窗口 (实时累加商品数去重; 当前订单关联行已落库, 按订单ID排除自身)
     *
     * @param start 窗口起点 (含)
     * @param end 窗口终点 (不含)
     * @param orderId 当前订单ID (排除自身)
     * @param spuId 商品 SPU ID
     * @return 1 = 已出现, 0 = 窗口首单
     */
    @Select("SELECT EXISTS(SELECT 1 FROM cci_activity_order_relation "
            + "WHERE del_flag = 0 AND create_time >= #{start} AND create_time < #{end} "
            + "AND spu_id = #{spuId} AND order_id <> #{orderId})")
    int existsSpuInWindow(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end,
                          @Param("orderId") Long orderId, @Param("spuId") Long spuId);

    /**
     * 构建月账单订单明细分页查询条件
     *
     * @param query 订单明细查询
     * @param start 窗口起点 (含)
     * @param end 窗口终点 (不含)
     * @return 查询条件包装 (orderId 倒序)
     */
    default BaseLambdaQueryWrapper<CciActivityOrderRelationDO> getLw(CciBillOrderQuery query, LocalDateTime start, LocalDateTime end) {
        BaseLambdaQueryWrapper<CciActivityOrderRelationDO> wrapper = new BaseLambdaQueryWrapper<>(CciActivityOrderRelationDO.class);
        wrapper.ge(CciActivityOrderRelationDO::getCreateTime, start);
        wrapper.lt(CciActivityOrderRelationDO::getCreateTime, end);
        wrapper.eq(query.getAccountId() != null, CciActivityOrderRelationDO::getReporterAccountId, query.getAccountId());
        wrapper.orderByDesc(CciActivityOrderRelationDO::getOrderId);
        wrapper.orderBy(query);
        return wrapper;
    }
}
