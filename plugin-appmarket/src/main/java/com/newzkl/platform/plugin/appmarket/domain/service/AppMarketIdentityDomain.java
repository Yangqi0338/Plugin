package com.newzkl.platform.plugin.appmarket.domain.service;

import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRightsGrantDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;

/**
 * 统一身份领域服务
 *
 * <p>权益发放与分红资格共用的身份查询口径: 合伙人身份以台账为准, 数字门店权限以门店域为准;
 * 台账只记首次获得来源, 重复发放幂等</p>
 *
 * @author noah
 */
public interface AppMarketIdentityDomain {

    /**
     * 判断账号是否持有指定权益
     *
     * <p>数字门店权限走门店域判定, 不镜像门店状态</p>
     *
     * @param accountId 账号ID
     * @param rightType 权益类型
     * @return 持有返回 true
     */
    boolean has(Long accountId, AppMarketEnum.RightsType rightType);

    /**
     * 统计指定权益类型的获权账号数
     *
     * <p>分红历史合伙人数量取本口径 (台账去重账号数, 全局不按应用拆分)</p>
     *
     * @param rightType 权益类型
     * @return 去重账号数, 无记录返回 0
     */
    long holderCount(AppMarketEnum.RightsType rightType);

    /**
     * 写入权益发放台账
     *
     * <p>台账已有记录时不重复写入</p>
     *
     * @param grant 发放台账 (来源与获得时间由调用方给出)
     * @return 本次写入返回 true, 已存在跳过返回 false
     */
    boolean grant(AppMarketRightsGrantDTO grant);
}
