package com.newzkl.platform.plugin.appmarket.model.dto;

import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 应用类型基础配置
 *
 * <p>按应用类型唯一, 该类型下全部活动共享; 三个应用类型共用同一结构</p>
 *
 * @author noah
 */
@Data
public class AppMarketBaseConfig {

    /**
     * 角色奖项名称
     * @ext 恰好 7 项, 角色对齐 FissionEnum.Role, 保存时按角色编码升序归一; 奖项名称可空, 不做长度校验
     */
    private List<AppMarketRoleAward> roleAwards;

    /**
     * 月度分红比例
     * @ext 0-100 百分数, 5% 存 5; 0 或缺失均表示无月度分红, 缺失保存时归一为 0
     */
    private BigDecimal monthlyDividendRatio;

    /**
     * 月度分红奖励名称
     * @ext 比例大于 0 时必填, 等于 0 时可空; 不做长度校验
     */
    private String dividendAwardName;

    /**
     * 分红条件
     * @ext 比例大于 0 时必填, 等于 0 时可空; 不做应用类型差异化校验
     */
    private AppMarketEnum.DividendCondition dividendCondition;
}
