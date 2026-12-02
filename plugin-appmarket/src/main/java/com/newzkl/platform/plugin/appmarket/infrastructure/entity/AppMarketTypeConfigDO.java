package com.newzkl.platform.plugin.appmarket.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketBaseConfig;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

/**
 * 应用类型基础配置
 *
 * <p>一行一类型, 该类型下全部活动共享</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "uk_app_type", type = IndexTypeEnum.UNIQUE, fields = {"appType", "delFlag"})
})
public class AppMarketTypeConfigDO extends BaseDO {

    /**
     * 应用类型
     */
    @ColumnNotNull
    private AppMarketEnum.AppType appType;

    /**
     * 基础配置
     * @ext JSON 列
     */
    @JsonSerializable
    private AppMarketBaseConfig baseConfig;
}
