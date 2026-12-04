package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketAppOrderRepository;
import com.newzkl.platform.plugin.appmarket.infrastructure.dao.AppMarketAppOrderDAO;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketAppOrderDO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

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
}
