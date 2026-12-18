package com.newzkl.platform.plugin.bi.infrastructure.entity.home;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

/**
 * AI 工作台统计卡片演示配置 DO
 *
 * <p>一行 = 一个统计卡片的演示值配置; demoValue 叠加在真实值上展示, 后台保存以提交值覆盖</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("bi_workbench_stat_config")
public class BiWorkbenchStatConfigDO extends BaseDO {

    /**
     * 数据类型
     *
     * @ext WorkbenchStatTypeEnum name 存储, 全表唯一
     */
    @Index(type = IndexTypeEnum.UNIQUE)
    private String typeCode;

    /**
     * 演示值 (叠加在真实值之上展示)
     */
    private Long demoValue;

    /**
     * 排序号
     */
    private Integer sort;
}
