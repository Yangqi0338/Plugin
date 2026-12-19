package com.newzkl.platform.plugin.bi.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * BI 演示数据增长配置场景枚举
 *
 * <p>知链首页与门店展示两套演示数据增长配置统一落 bi_growth_strategy_config /
 * bi_growth_pace_config, scene 列区分场景, 各场景指标编码与范围编码独立取值</p>
 *
 * @author noah
 */
@Getter
@AllArgsConstructor
public enum GrowthSceneEnum {
    /** 门店展示(指标编码取 StoreDisplayTypeEnum name, 范围固定 GLOBAL 单行) */
    STORE_DISPLAY("STORE_DISPLAY", "门店展示"),
    /** 知链首页(指标编码取 HomePageTypeEnum name, 范围取 Block code 三块各一行) */
    BLOCKCHAIN_HOME("BLOCKCHAIN_HOME", "知链首页"),
    ;
    /** 场景存储码 */
    @JsonValue
    @EnumValue
    private final String code;
    /** 场景展示名 */
    private final String value;
}
