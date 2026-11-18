package com.newzkl.platform.plugin.bi.infrastructure.dao.tag;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.plugin.bi.infrastructure.entity.tag.SpuTagOrderFactDO;
import com.newzkl.platform.plugin.bi.model.dto.tag.SpuTagMetricRow;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;
import java.util.List;

/**
 * SPU 统计标的事实数据访问
 */
@Mapper
public interface SpuTagOrderFactDAO extends BaseMapper<SpuTagOrderFactDO> {
    /**
     * 幂等写入支付事实
     *
     * <p>联合唯一键挡住重复支付事件, 已存在时不覆盖</p>
     *
     * @param fact 支付事实
     * @return 命中行数
     */
    @Insert("""
            INSERT INTO bi_spu_tag_order_fact
                (id, order_id, order_no, spu_id, biz_date, ordered_count, refunded_count,
                 full_refund, after_sale_status, create_time, update_time)
            VALUES (#{id}, #{orderId}, #{orderNo}, #{spuId}, #{bizDate}, #{orderedCount}, 0, 0, 0,
                    CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            ON DUPLICATE KEY UPDATE update_time = update_time
            """)
    int insertIgnore(SpuTagOrderFactDO fact);

    /**
     * 累计退款件数并刷新全额退款标记
     *
     * @param orderId 订单主键
     * @param spuId   商品主键
     * @param count   本次退款件数
     * @return 命中行数
     */
    @Update("""
            UPDATE bi_spu_tag_order_fact
            SET refunded_count = LEAST(ordered_count, refunded_count + #{count}),
                full_refund = IF(refunded_count >= ordered_count, 1, 0),
                update_time = CURRENT_TIMESTAMP
            WHERE order_id = #{orderId} AND spu_id = #{spuId}
            """)
    int addRefundedCount(@Param("orderId") Long orderId, @Param("spuId") Long spuId,
                         @Param("count") int count);

    /**
     * 更新售后状态
     *
     * @param orderId       订单主键
     * @param spuId         商品主键
     * @param status        1 售后进行中, 0 已撤销/关闭
     * @param afterSaleDate 发起日期, 撤销时传 null
     * @return 命中行数
     */
    @Update("""
            UPDATE bi_spu_tag_order_fact
            SET after_sale_status = #{status},
                after_sale_date = IF(#{status} = 1, #{afterSaleDate}, after_sale_date),
                update_time = CURRENT_TIMESTAMP
            WHERE order_id = #{orderId} AND spu_id = #{spuId}
            """)
    int updateAfterSale(@Param("orderId") Long orderId, @Param("spuId") Long spuId,
                        @Param("status") int status, @Param("afterSaleDate") LocalDate afterSaleDate);

    /**
     * 聚合窗口内的支付与售后订单数
     *
     * @param start 起始日期(含)
     * @param end   结束日期(含)
     * @return 按 SPU 聚合的指标
     */
    @Select("""
            SELECT spu_id AS spuId,
                   SUM(CASE WHEN full_refund = 0 THEN 1 ELSE 0 END) AS payOrderCount,
                   SUM(CASE WHEN full_refund = 0 AND after_sale_status = 1 THEN 1 ELSE 0 END)
                       AS afterSaleOrderCount
            FROM bi_spu_tag_order_fact
            WHERE biz_date BETWEEN #{start} AND #{end}
            GROUP BY spu_id
            """)
    List<SpuTagMetricRow> aggregate(@Param("start") LocalDate start, @Param("end") LocalDate end);
}
