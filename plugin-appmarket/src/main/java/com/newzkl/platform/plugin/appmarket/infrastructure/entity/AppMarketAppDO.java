package com.newzkl.platform.plugin.appmarket.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDetailConfig;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.time.LocalDateTime;

/**
 * 应用市场应用
 *
 * <p>三类应用统一存此表, appType 区分; 同一 appType 允许多行,
 * 店铺分佣模板单实例由领域服务约束</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(value = "appmarket_app", autoResultMap = true)
public class AppMarketAppDO extends BaseDO {

    /**
     * 应用类型
     */
    @Index
    @ColumnNotNull
    private AppMarketEnum.AppType appType;

    /**
     * 应用名称
     */
    @ColumnNotNull
    @ColumnType(length = 64)
    private String name;

    /**
     * 应用说明
     * @ext 可空, 不限长度
     */
    @ColumnType(value = MysqlTypeConstant.TEXT)
    private String description;

    /**
     * 状态
     */
    @Index
    @ColumnNotNull
    private CommonEnum.YesOrNo status;

    /**
     * 生效时间
     */
    @ColumnNotNull
    private LocalDateTime effectiveTime;

    /**
     * 应用详细配置
     * @ext JSON 列, 商品集合在商品关系表
     */
    @JsonSerializable
    private AppMarketAppDetailConfig detailConfig;
}
