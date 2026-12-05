package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketRightsGrantRepository;
import com.newzkl.platform.plugin.appmarket.infrastructure.dao.AppMarketRightsGrantDAO;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketRightsGrantDO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRightsGrantDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 权益发放台账仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class AppMarketRightsGrantRepositoryImpl extends RepositorySupport implements AppMarketRightsGrantRepository {

    private final AppMarketRightsGrantDAO appMarketRightsGrantDAO;

    /**
     * 判断账号是否已持有指定权益
     *
     * @param accountId 账号ID
     * @param rightType 权益类型
     * @return 台账已有记录返回 true
     */
    @Override
    public boolean exists(Long accountId, AppMarketEnum.RightsType rightType) {
        Long count = appMarketRightsGrantDAO.selectCount(new LambdaQueryWrapper<AppMarketRightsGrantDO>()
                .eq(AppMarketRightsGrantDO::getAccountId, accountId)
                .eq(AppMarketRightsGrantDO::getRightType, rightType));
        return count != null && count > 0;
    }

    /**
     * 新增权益发放记录
     *
     * @param grant 发放台账
     * @return 新记录主键
     */
    @Override
    public Long save(AppMarketRightsGrantDTO grant) {
        AppMarketRightsGrantDO grantDO = TransferUtils.transfer(grant, AppMarketRightsGrantDO.class);
        appMarketRightsGrantDAO.insert(grantDO);
        return grantDO.getId();
    }

    /**
     * 统计指定权益类型的获权账号数
     *
     * <p>台账按账号 × 权益类型唯一, 行数即去重人数</p>
     *
     * @param rightType 权益类型
     * @return 去重账号数, 无记录返回 0
     */
    @Override
    public long countAccounts(AppMarketEnum.RightsType rightType) {
        Long count = appMarketRightsGrantDAO.selectCount(new LambdaQueryWrapper<AppMarketRightsGrantDO>()
                .eq(AppMarketRightsGrantDO::getRightType, rightType));
        return count == null ? 0L : count;
    }

    /**
     * 列出指定权益类型在截止时间前获权的账号
     *
     * @param rightType 权益类型
     * @param cutoff 获权时间截止 (不含)
     * @return 去重账号列表, 无记录返回空列表
     */
    @Override
    public List<Long> listAccountIds(AppMarketEnum.RightsType rightType, LocalDateTime cutoff) {
        List<AppMarketRightsGrantDO> rows = appMarketRightsGrantDAO.selectList(
                new LambdaQueryWrapper<AppMarketRightsGrantDO>()
                        .select(AppMarketRightsGrantDO::getAccountId)
                        .eq(AppMarketRightsGrantDO::getRightType, rightType)
                        .lt(AppMarketRightsGrantDO::getGrantTime, cutoff));
        return rows.stream().map(AppMarketRightsGrantDO::getAccountId).toList();
    }
}
