package com.newzkl.platform.plugin.appmarket.domain.adapt.repository;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 应用订单仓储
 *
 * @author noah
 */
public interface AppMarketAppOrderRepository {

    /**
     * 判断订单 × 应用是否已有应用订单
     *
     * @param orderId 订单主键
     * @param appId 应用ID
     * @return 已存在返回 true
     */
    boolean exists(Long orderId, Long appId);

    /**
     * 新增应用订单
     *
     * @param appOrder 应用订单
     * @return 新记录主键
     */
    Long save(AppMarketAppOrderDTO appOrder);

    /**
     * 查询订单下待结算的应用订单
     *
     * @param orderId 订单主键
     * @return 待结算应用订单列表, 无则空列表
     */
    List<AppMarketAppOrderDTO> listPendingByOrderId(Long orderId);

    /**
     * 按订单查询应用订单事实
     *
     * <p>不按结算状态过滤, 售后限制判定需覆盖结算后发生的退货退款</p>
     *
     * @param orderId 订单主键
     * @return 应用订单列表, 无则空列表
     */
    List<AppMarketAppOrderDTO> listByOrderId(Long orderId);

    /**
     * 判断订单是否已有应用订单
     *
     * @param orderId 订单主键
     * @return 已存在返回 true
     */
    boolean existsByOrderId(Long orderId);

    /**
     * 条件推进应用订单为已结算
     *
     * @param id 应用订单主键
     * @return 本次推进成功返回 true, 已结算返回 false
     */
    boolean markSettled(Long id);

    /**
     * 汇总应用类型在支付时间窗口内的货款金额
     *
     * @param appType 应用类型
     * @param start 窗口起点 (含)
     * @param end 窗口终点 (不含)
     * @return 货款金额合计, 无数据返回 0
     */
    Money sumGoodsAmount(AppMarketEnum.AppType appType, LocalDateTime start, LocalDateTime end);

    /**
     * 统计应用类型在支付时间窗口内的去重订单数
     *
     * @param appType 应用类型
     * @param start 窗口起点 (含)
     * @param end 窗口终点 (不含)
     * @return 去重订单数, 无数据返回 0
     */
    int countOrders(AppMarketEnum.AppType appType, LocalDateTime start, LocalDateTime end);

    /**
     * 列应用类型在支付时间窗口内的商品 SPU 去重集合
     *
     * @param appType 应用类型
     * @param start 窗口起点 (含)
     * @param end 窗口终点 (不含)
     * @return SPU 主键集合, 无数据返回空列表
     */
    List<Long> listSpuIds(AppMarketEnum.AppType appType, LocalDateTime start, LocalDateTime end);

    /**
     * 按会员与指定应用批量查询应用订单
     *
     * <p>应用订单行存在即已支付, 供商品卡已购状态判定</p>
     *
     * @param accountId 会员账号ID
     * @param appIds 应用ID集
     * @return 应用订单列表, 无则空列表
     */
    List<AppMarketAppOrderDTO> listByAccountIdAndAppIds(Long accountId, List<Long> appIds);
}
