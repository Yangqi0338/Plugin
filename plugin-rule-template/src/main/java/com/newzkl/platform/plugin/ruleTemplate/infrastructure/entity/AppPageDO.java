package com.newzkl.platform.plugin.ruleTemplate.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.enums.AppPageEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.OldColumnName;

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
    @OldColumnName("pageType")
    private StoreStyleEnum.PageType type;

    /**
     * 展示类型
     */
    private AppPageEnum.ShowType showType;

    /**
     * 展示地址(图片/视频链接, TEXT 时为空)
     */
    private String showUrl;

    /**
     * 关联门店样式code
     */
    @Index
    private String styleCode;
}
