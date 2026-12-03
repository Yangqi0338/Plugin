package com.newzkl.platform.plugin.appmarket.model.dto;

import com.newzkl.platform.base.common.ddd.model.enums.market.FissionEnum;
import lombok.Data;

/**
 * 应用类型角色奖项配置项
 *
 * <p>角色编码对齐裂变角色枚举, 显示名由前端读取裂变配置字典获得</p>
 *
 * @author noah
 */
@Data
public class AppMarketRoleAward {

    /**
     * 角色
     */
    private FissionEnum.Role role;

    /**
     * 奖项名称
     * @ext 允许为空, 不做长度校验
     */
    private String awardName;
}
