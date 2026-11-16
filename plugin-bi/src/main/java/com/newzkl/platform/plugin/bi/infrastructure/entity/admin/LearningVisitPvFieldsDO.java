package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 学习内容访问 PV 宽表业务字段(每行 = 一次登录用户详情访问) */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class LearningVisitPvFieldsDO extends BIBaseDO {

    /** 学习内容主键 */
    protected Long courseId;

    /** 访问次数增量(每行固定 1) */
    protected Long pvCount;
}
