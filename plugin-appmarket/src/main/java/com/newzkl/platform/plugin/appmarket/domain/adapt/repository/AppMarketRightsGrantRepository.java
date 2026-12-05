package com.newzkl.platform.plugin.appmarket.domain.adapt.repository;

import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRightsGrantDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 权益发放台账仓储
 *
 * @author noah
 */
public interface AppMarketRightsGrantRepository {

    /**
     * 判断账号是否已持有指定权益
     *
     * @param accountId 账号ID
     * @param rightType 权益类型
     * @return 台账已有记录返回 true
     */
    boolean exists(Long accountId, AppMarketEnum.RightsType rightType);

    /**
     * 新增权益发放记录
     *
     * @param grant 发放台账
     * @return 新记录主键
     */
    Long save(AppMarketRightsGrantDTO grant);

    /**
     * 统计指定权益类型的获权账号数
     *
     * <p>台账按账号 × 权益类型唯一, 行数即去重人数</p>
     *
     * @param rightType 权益类型
     * @return 去重账号数, 无记录返回 0
     */
    long countAccounts(AppMarketEnum.RightsType rightType);

    /**
     * 列出指定权益类型在截止时间前获权的账号
     *
     * @param rightType 权益类型
     * @param cutoff 获权时间截止 (不含)
     * @return 去重账号列表, 无记录返回空列表
     */
    List<Long> listAccountIds(AppMarketEnum.RightsType rightType, LocalDateTime cutoff);
}
