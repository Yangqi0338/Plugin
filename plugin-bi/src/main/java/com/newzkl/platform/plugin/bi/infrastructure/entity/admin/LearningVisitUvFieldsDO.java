package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;

/** 学习内容访问 UV 宽表业务字段(每行 = 一个账号对一条内容的一次当日有效访问) */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class LearningVisitUvFieldsDO extends BIBaseDO {

    /** 学习内容主键 */
    protected Long courseId;

    /** 访问人账号ID(生产端只投递登录访问, 不会为空) */
    @ColumnNotNull
    protected Long accountId;

    /** 业务日 yyyy-MM-dd */
    protected String statDate;
}
