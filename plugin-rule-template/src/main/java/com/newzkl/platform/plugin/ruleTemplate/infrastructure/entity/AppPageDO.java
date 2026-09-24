package com.newzkl.platform.plugin.ruleTemplate.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;

/**
 * 小程序页面路由持久化对象
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName
public class AppPageDO extends BaseDO {

    /**
     * 页面名称
     */
    @Index
    private String name;

    /**
     * 前端路由
     */
    private String frontRoute;

    /**
     * 后端路由
     */
    private String backRoute;

    /**
     * 页面类型
     */
    @Index
    private StoreStyleEnum.PageType pageType;
}
