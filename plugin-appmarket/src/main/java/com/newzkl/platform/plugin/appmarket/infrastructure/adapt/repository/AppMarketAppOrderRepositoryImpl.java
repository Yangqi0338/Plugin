package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.repository;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppOrderRepository;
import com.newzkl.platform.plugin.appmarket.infrastructure.dao.AppMarketAppOrderDAO;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketAppOrderDO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * 应用订单仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class AppMarketAppOrderRepositoryImpl extends RepositorySupport implements AppMarketAppOrderRepository {

    private final AppMarketAppOrderDAO appMarketAppOrderDAO;

    /**
     * 判断订单 × 应用是否已有应用订单
     *
     * @param orderId 订单主键
     * @param appId 应用ID
     * @return 已存在返回 true
     */
    @Override
    public boolean exists(Long orderId, Long appId) {
        Long count = appMarketAppOrderDAO.selectCount(new LambdaQueryWrapper<AppMarketAppOrderDO>()
                .eq(AppMarketAppOrderDO::getOrderId, orderId)
                .eq(AppMarketAppOrderDO::getAppId, appId));
        return count != null && count > 0;
    }

    /**
     * 新增应用订单
     *
     * @param appOrder 应用订单
     * @return 新记录主键
     */
    @Override
    public Long save(AppMarketAppOrderDTO appOrder) {
        AppMarketAppOrderDO orderDO = TransferUtils.transfer(appOrder, AppMarketAppOrderDO.class);
        appMarketAppOrderDAO.insert(orderDO);
        return orderDO.getId();
    }

    /**
     * 查询订单下待结算的应用订单
     *
     * @param orderId 订单主键
     * @return 待结算应用订单列表, 无则空列表
     */
    @Override
    public List<AppMarketAppOrderDTO> listPendingByOrderId(Long orderId) {
        List<AppMarketAppOrderDO> rows = appMarketAppOrderDAO.selectList(new LambdaQueryWrapper<AppMarketAppOrderDO>()
                .eq(AppMarketAppOrderDO::getOrderId, orderId)
                .eq(AppMarketAppOrderDO::getStatus, AppMarketEnum.AppOrderStatus.PENDING_SETTLE));
        return TransferUtils.transfers(rows, AppMarketAppOrderDTO.class);
    }

    /**
     * 按订单查询应用订单事实
     *
     * <p>不按结算状态过滤, 售后限制判定需覆盖结算后发生的退货退款</p>
     *
     * @param orderId 订单主键
     * @return 应用订单列表, 无则空列表
     */
    @Override
    public List<AppMarketAppOrderDTO> listByOrderId(Long orderId) {
        List<AppMarketAppOrderDO> rows = appMarketAppOrderDAO.selectList(new LambdaQueryWrapper<AppMarketAppOrderDO>()
                .eq(AppMarketAppOrderDO::getOrderId, orderId));
        return TransferUtils.transfers(rows, AppMarketAppOrderDTO.class);
    }

    /**
     * 判断订单是否已有应用订单
     *
     * @param orderId 订单主键
     * @return 已存在返回 true
     */
    @Override
    public boolean existsByOrderId(Long orderId) {
        Long count = appMarketAppOrderDAO.selectCount(new LambdaQueryWrapper<AppMarketAppOrderDO>()
                .eq(AppMarketAppOrderDO::getOrderId, orderId));
        return count != null && count > 0;
    }

    /**
     * 条件推进应用订单为已结算
     *
     * @param id 应用订单主键
     * @return 本次推进成功返回 true, 已结算返回 false
     */
    @Override
    public boolean markSettled(Long id) {
        int updated = appMarketAppOrderDAO.update(null, new LambdaUpdateWrapper<AppMarketAppOrderDO>()
                .eq(AppMarketAppOrderDO::getId, id)
                .eq(AppMarketAppOrderDO::getStatus, AppMarketEnum.AppOrderStatus.PENDING_SETTLE)
                .set(AppMarketAppOrderDO::getStatus, AppMarketEnum.AppOrderStatus.SETTLED));
        return updated > 0;
    }

    /**
     * 汇总应用类型在支付时间窗口内的货款金额
     *
     * @param appType 应用类型
     * @param start 窗口起点 (含)
     * @param end 窗口终点 (不含)
     * @return 货款金额合计, 无数据返回 0
     */
    @Override
    public Money sumGoodsAmount(AppMarketEnum.AppType appType, LocalDateTime start, LocalDateTime end) {
        QueryWrapper<AppMarketAppOrderDO> wrapper = new QueryWrapper<>();
        wrapper.select("COALESCE(SUM(goods_amount), 0)")
                .eq("app_type", appType.getCode())
                .ge("pay_time", start)
                .lt("pay_time", end);
        List<Object> values = appMarketAppOrderDAO.selectObjs(wrapper);
        Object value = values.isEmpty() ? null : values.get(0);
        return Money.of(value == null ? 0L : new BigDecimal(value.toString()).longValue());
    }

    /**
     * 统计应用类型在支付时间窗口内的去重订单数
     *
     * @param appType 应用类型
     * @param start 窗口起点 (含)
     * @param end 窗口终点 (不含)
     * @return 去重订单数, 无数据返回 0
     */
    @Override
    public int countOrders(AppMarketEnum.AppType appType, LocalDateTime start, LocalDateTime end) {
        QueryWrapper<AppMarketAppOrderDO> wrapper = new QueryWrapper<>();
        wrapper.select("COUNT(DISTINCT order_id)")
                .eq("app_type", appType.getCode())
                .ge("pay_time", start)
                .lt("pay_time", end);
        List<Object> values = appMarketAppOrderDAO.selectObjs(wrapper);
        Object value = values.isEmpty() ? null : values.get(0);
        return value == null ? 0 : new BigDecimal(value.toString()).intValue();
    }

    /**
     * 列应用类型在支付时间窗口内的商品 SPU 去重集合
     *
     * @param appType 应用类型
     * @param start 窗口起点 (含)
     * @param end 窗口终点 (不含)
     * @return SPU 主键集合, 无数据返回空列表
     */
    @Override
    public List<Long> listSpuIds(AppMarketEnum.AppType appType, LocalDateTime start, LocalDateTime end) {
        List<AppMarketAppOrderDO> rows = appMarketAppOrderDAO.selectList(
                new LambdaQueryWrapper<AppMarketAppOrderDO>()
                        .select(AppMarketAppOrderDO::getId, AppMarketAppOrderDO::getSpuIds)
                        .eq(AppMarketAppOrderDO::getAppType, appType)
                        .ge(AppMarketAppOrderDO::getPayTime, start)
                        .lt(AppMarketAppOrderDO::getPayTime, end));
        return rows.stream()
                .flatMap(row -> CollUtil.emptyIfNull(row.getSpuIds()).stream())
                .distinct()
                .toList();
    }

    /**
     * 按会员与指定应用批量查询应用订单
     *
     * @param accountId 会员账号ID
     * @param appIds 应用ID集
     * @return 应用订单列表, 无则空列表
     */
    @Override
    public List<AppMarketAppOrderDTO> listByAccountIdAndAppIds(Long accountId, List<Long> appIds) {
        if (accountId == null || CollUtil.isEmpty(appIds)) {
            return Collections.emptyList();
        }
        List<AppMarketAppOrderDO> rows = appMarketAppOrderDAO.selectList(
                new LambdaQueryWrapper<AppMarketAppOrderDO>()
                        .eq(AppMarketAppOrderDO::getAccountId, accountId)
                        .in(AppMarketAppOrderDO::getAppId, appIds));
        return TransferUtils.transfers(rows, AppMarketAppOrderDTO.class);
    }
}
