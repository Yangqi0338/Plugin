package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketStoreApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketRightsGrantRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketIdentityDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRightsGrantDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 统一身份领域服务实现
 *
 * @author noah
 */
@Service
@RequiredArgsConstructor
public class AppMarketIdentityDomainImpl implements AppMarketIdentityDomain {

    private final AppMarketRightsGrantRepository appMarketRightsGrantRepository;
    private final AppMarketStoreApi appMarketStoreApi;

    /**
     * 判断账号是否持有指定权益
     *
     * <p>数字门店权限走门店域判定, 不镜像门店状态</p>
     *
     * @param accountId 账号ID
     * @param rightType 权益类型
     * @return 持有返回 true
     */
    @Override
    public boolean has(Long accountId, AppMarketEnum.RightsType rightType) {
        if (rightType == AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION) {
            return appMarketStoreApi.storeExists(accountId);
        }
        return appMarketRightsGrantRepository.exists(accountId, rightType);
    }

    /**
     * 统计指定权益类型的获权账号数
     *
     * <p>分红历史合伙人数量取本口径 (台账去重账号数, 全局不按应用拆分)</p>
     *
     * @param rightType 权益类型
     * @return 去重账号数, 无记录返回 0
     */
    @Override
    public long holderCount(AppMarketEnum.RightsType rightType) {
        return appMarketRightsGrantRepository.countAccounts(rightType);
    }

    /**
     * 列出指定权益类型在截止时间前获权的账号
     *
     * @param rightType 权益类型
     * @param cutoff 获权时间截止 (不含)
     * @return 获权账号列表, 无记录返回空列表
     */
    @Override
    public List<Long> holderAccounts(AppMarketEnum.RightsType rightType, LocalDateTime cutoff) {
        if (rightType == AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION) {
            return List.of();
        }
        return appMarketRightsGrantRepository.listAccountIds(rightType, cutoff);
    }

    /**
     * 写入权益发放台账
     *
     * <p>台账已有记录时不重复写入</p>
     *
     * @param grant 发放台账 (来源与获得时间由调用方给出)
     * @return 本次写入返回 true, 已存在跳过返回 false
     */
    @Override
    public boolean grant(AppMarketRightsGrantDTO grant) {
        if (appMarketRightsGrantRepository.exists(grant.getAccountId(), grant.getRightType())) {
            return false;
        }
        grant.setGrantTime(LocalDateTime.now());
        appMarketRightsGrantRepository.save(grant);
        return true;
    }
}
