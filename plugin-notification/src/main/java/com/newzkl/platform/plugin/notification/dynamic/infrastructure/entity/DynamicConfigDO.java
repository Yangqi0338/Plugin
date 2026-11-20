package com.newzkl.platform.plugin.notification.dynamic.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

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
    private String typeCode;

    /**
     * 是否启用
     */
    private Boolean enabled;

    /**
     * 备注
     */
    private String remark;
}
