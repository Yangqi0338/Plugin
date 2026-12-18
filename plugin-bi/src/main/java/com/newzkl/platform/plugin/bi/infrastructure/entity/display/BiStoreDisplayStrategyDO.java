package com.newzkl.platform.plugin.bi.infrastructure.entity.display;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

/**
 * 门店展示配置指标策略 DO
 *
 * <p>一行 = 一个数据指标的演示累加策略; demoValue 为运行态累计值, 由累加任务持续累加,
 * 配置为全局一套, 对所有选中门店生效</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("bi_store_display_strategy")
public class BiStoreDisplayStrategyDO extends BaseDO {

    /**
     * 数据指标编码
     *
     * @ext 全表唯一
     */
    @Index(type = IndexTypeEnum.UNIQUE)
    private String typeCode;

    /**
     * 数据指标名称
     */
    private String typeName;

    /**
     * 启用状态
     *
     * @ext true 参与随机累加, false 仅展示不累加
     */
    private Boolean enabled;

    /**
     * 当前累计演示值
     */
    private Long demoValue;

    /**
     * 单次累加值
     */
    private Integer growthValue;

    /**
     * 排序号
     */
    private Integer sort;
}
