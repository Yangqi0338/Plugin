package com.newzkl.platform.plugin.ruleTemplate.model.req;

import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import lombok.Data;

import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 门店样式修改入参
 */
@Data
public class StoreStyleUpdateReq extends BaseReq {
    private static final long serialVersionUID = 1L;

    /** 风格编码 */
    @NotNull(message = "样式Id不能为空")
    private String styleCode;

    /**
     * 样式名称
     */
    private String styleName;

    /**
     * 主色
     */
    private String essentialColour;

    /**
     * 辅色
     */
    private String auxiliaryColor;

    /**
     * 描述
     */
    private String packageDescribe;

    /**
     * 样式内容
     */
    private String styleContent;

    /**
     * 商品id集合
     * @ext 逗号隔开存储
     */
    private List<Long> goodsIdList;

    /**
     * 页面路由id(app_page.id)
     *
     * @ext 空则新建页面路由并回写 styleCode, 非空则更新该页 styleCode
     */
    private Long pageId;

    /**
     * 关联样式code
     *
     * @ext 非空时把解析后的页面路由 id 与本样式 code 附到该样式的 pageRouteIdList/pageStyleCodeList
     */
    private String relationStyleCode;

    /**
     * 状态
     * @ext 取值范围: default=默认, disable=禁用, enable=启用, active=激活
     */
    private StoreStyleEnum.State state;

    /**
     * 预览图
     */
    private String previewImage;

}
