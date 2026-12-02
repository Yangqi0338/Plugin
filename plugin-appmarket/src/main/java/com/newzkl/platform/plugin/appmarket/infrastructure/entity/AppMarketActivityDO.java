package com.newzkl.platform.plugin.appmarket.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketActivityConfig;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.Index;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

/**
 * 应用活动
 *
 * <p>活动直接归属应用类型, 详细配置全类型通用并以 JSON 列存储</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class AppMarketActivityDO extends BaseDO {

    /**
     * 应用类型
     */
    @Index
    @ColumnNotNull
    private AppMarketEnum.AppType appType;

    /**
     * 活动名称
     */
    @ColumnNotNull
    @ColumnType(length = 64)
    private String name;

    /**
     * 状态
     */
    @Index
    @ColumnNotNull
    private AppMarketEnum.Status status;

    /**
     * 通用详细配置
     * @ext JSON 列, 不含活动商品集合 (独立关系表)
     */
    @JsonSerializable
    private AppMarketActivityConfig detailConfig;
}
