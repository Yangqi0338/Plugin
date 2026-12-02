package com.newzkl.platform.plugin.activity.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityOrderRelationDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciMonthAggregationDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciMonthRevenueRowDTO;
import com.newzkl.platform.plugin.activity.model.query.CciBillOrderQuery;

import java.time.LocalDateTime;
import java.util.List;

/**
 * CCI 活动订单关联仓储
 *
 * @author noah
 */
public interface CciActivityOrderRelationRepository {

    /**
     * 按订单 ID 查关联记录
     *
     * @param orderId 订单ID
     * @return 关联记录, 无则 null
     */
    CciActivityOrderRelationDTO byOrderId(Long orderId);

    /**
     * 新建关联记录
     *
     * @param dto 关联数据
     * @return 插入行数
     */
    int create(CciActivityOrderRelationDTO dto);

    /**
     * 补写支付快照 (仅更新非空字段, 组合支付回补与支付事件绑定竞态收敛)
     *
     * @param orderId 订单ID
     * @param reporterAccountId 下单人账号ID, 可空 (空不更新)
     * @param payAmount 组合支付总金额, 可空 (空不更新)
     * @param balancePayAmount 余额支付金额, 可空 (空不更新)
     * @param cciPayAmount CCI 支付金额, 可空 (空不更新)
     * @return 更新行数
     */
    int updatePayment(Long orderId, Long reporterAccountId, Money payAmount, Money balancePayAmount, Money cciPayAmount);

    /**
     * 补写营收快照 (仅更新非空字段, 支付事件绑定竞态收敛)
     *
     * @param orderId 订单ID
     * @param goodsAmount 订单商品金额, 可空 (空不更新)
     * @param spuId 商品 SPU 编号, 可空 (空不更新)
     * @return 更新行数
     */
    int updateRevenueSnapshot(Long orderId, Money goodsAmount, Long spuId);

    /**
     * 补写活动快照 (支付成功事件绑定; 仅更新非空字段, 已落值不被覆盖)
     *
     * @param orderId 订单ID
     * @param settleNode 结算节点快照, 可空 (空不更新)
     * @param refundLimitList 售后限制项快照, 可空 (空不更新)
     * @return 更新行数
     */
    int updateSnapshot(Long orderId, CciActivityEnum.SettleNode settleNode, List<CciActivityEnum.RefundFlag> refundLimitList);

    /**
     * 回填分佣总额 (分佣发放后回填, 幂等可重复覆盖)
     *
     * @param orderId 订单ID
     * @param commissionBalanceTotal 分佣余额总额
     * @param commissionCciTotal 分佣 CCI 总个数
     * @return 更新行数
     */
    int updateCommissionTotal(Long orderId, Money commissionBalanceTotal, Money commissionCciTotal);

    /**
     * 按订单 ID 集批量查关联记录
     *
     * @param orderIds 订单ID集, 空集合返回空集
     * @return 关联记录列表, 无则空列表
     */
    List<CciActivityOrderRelationDTO> listByOrderIds(List<Long> orderIds);

    /**
     * 按时间窗口聚合订单汇总 (订单数/商品数/人数/商品金额合计, 月度任务重算回填用)
     *
     * @param start 窗口起点 (含)
     * @param end 窗口终点 (不含)
     * @return 聚合结果 (窗口无订单时计数为 0, 金额为 0)
     */
    CciMonthAggregationDTO aggregateByWindow(LocalDateTime start, LocalDateTime end);

    /**
     * 判断下单人是否已出现在时间窗口 (实时累加人数去重; 当前订单关联行已落库, 按订单ID排除自身)
     *
     * @param start 窗口起点 (含)
     * @param end 窗口终点 (不含)
     * @param orderId 当前订单ID (排除自身)
     * @param accountId 下单人账号ID
     * @return 1 = 已出现, 0 = 窗口首单
     */
    int existsBuyerInWindow(LocalDateTime start, LocalDateTime end, Long orderId, Long accountId);

    /**
     * 判断商品是否已出现在时间窗口 (实时累加商品数去重; 当前订单关联行已落库, 按订单ID排除自身)
     *
     * @param start 窗口起点 (含)
     * @param end 窗口终点 (不含)
     * @param orderId 当前订单ID (排除自身)
     * @param spuId 商品 SPU 编号
     * @return 1 = 已出现, 0 = 窗口首单
     */
    int existsSpuInWindow(LocalDateTime start, LocalDateTime end, Long orderId, Long spuId);

    /**
     * 按时间窗口游标分批读营收统计行 (订单ID升序, 仅携商品金额快照非空行, 月度任务个人业绩汇总用)
     *
     * @param start 窗口起点 (含)
     * @param end 窗口终点 (不含)
     * @param lastOrderId 游标 (上一批最后一条的订单ID, 首批传 0)
     * @param limit 批大小
     * @return 营收统计行列表, 无则空列表
     */
    List<CciMonthRevenueRowDTO> listRevenueWindow(LocalDateTime start, LocalDateTime end, Long lastOrderId, int limit);

    /**
     * 月账单订单明细分页 (窗口按关联表 create_time, orderId 倒序)
     *
     * @param query 订单明细查询
     * @param start 窗口起点 (含)
     * @param end 窗口终点 (不含)
     * @return 关联记录分页
     */
    Page<CciActivityOrderRelationDTO> pageOrder(CciBillOrderQuery query, LocalDateTime start, LocalDateTime end);
}
