package com.newzkl.platform.plugin.fission.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.plugin.fission.model.enums.ScfFinanceTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

/**
 * 供应链金融授信额度
 *
 * <p>供应商维度每产品类型一条: 首次查询随机初始化 (30-100 万整数) 落库固化;
 * (账号, 产品类型) 组合唯一索引兜底并发首查只落一条</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class ScfFinanceQuotaDO extends BaseDO {

    /**
     * 供应商账号ID (查询)
     */
    @Index(name = "uk_account_type", type = IndexTypeEnum.UNIQUE)
    private Long accountId;
    /**
     * 金融产品类型 (查询)
     */
    @Index(name = "uk_account_type", type = IndexTypeEnum.UNIQUE)
    private ScfFinanceTypeEnum financeType;
    /**
     * 授信额度 (万元, 整数)
     */
    private Integer quotaAmount;
}
