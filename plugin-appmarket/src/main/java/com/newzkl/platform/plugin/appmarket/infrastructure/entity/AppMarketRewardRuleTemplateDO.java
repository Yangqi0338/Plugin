package com.newzkl.platform.plugin.appmarket.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleTemplateConfig;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

/**
 * 奖励发放规则模板
 *
 * <p>平台级全局共享, 不按应用类型隔离</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "uk_name", type = IndexTypeEnum.UNIQUE, fields = {"name", "delFlag"})
})
public class AppMarketRewardRuleTemplateDO extends BaseDO {

    /**
     * 模板名称
     */
    @ColumnNotNull
    @ColumnType(length = 64)
    private String name;

    /**
     * 奖励发放规则配置
     * @ext JSON 列
     */
    @JsonSerializable
    private AppMarketRewardRuleTemplateConfig config;
}
