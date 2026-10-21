package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** AI 智能中心概览宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class AiOverviewFieldsDO extends BIBaseDO {
    /** 调用次数 */
    protected Integer callCount;
    /** 生成内容数量 */
    protected Integer contentCount;
}
