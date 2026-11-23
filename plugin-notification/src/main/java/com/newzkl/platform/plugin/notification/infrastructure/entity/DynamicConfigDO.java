package com.newzkl.platform.plugin.notification.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;

/**
 * 动态类型开关配置
 *
 * <p>每动态类型一行, 缺行默认启用, 供写入侧与查询侧同源判断</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class DynamicConfigDO extends BaseDO {

    /**
     * 类型编码
     *
     * @ext DynamicEnum.Type 编码字符串, 唯一
     */
    @ColumnNotNull(true)
    @ColumnType(length = 32)
    private String typeCode;

    /**
     * 是否启用
     *
     * @ext 缺行默认启用, 行内值以写入为准
     */
    @ColumnNotNull(true)
    private Boolean enabled;

    /**
     * 备注
     */
    private String remark;
}
