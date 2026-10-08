package com.newzkl.platform.plugin.ruleTemplate.model.req;

import com.newzkl.platform.base.common.core.model.check.UpdateCommand;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import lombok.Data;
import jakarta.validation.constraints.Size;

import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 门店样式新增入参
 */
@Data
public class StoreStyleReq extends BaseReq {

    /**
     * 编码
     */
    @NotNull(groups = {UpdateCommand.class})
    private String styleCode;

    /**
     * 样式名称
     */
    @NotNull
    @Size(max = 20)
    private String styleName;

    /**
     * 样板店ID
     */
    private Long modelShopId;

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
     */
    private List<Long> goodsIdList;

    /**
     * 页面路由id
     */
    private Long pageId;

    /**
     * 关联样式code
     */
    private String relationStyleCode;

    /**
     * 状态
     */
    private StoreStyleEnum.State state;

    /**
     * 是否仅初始化
     */
    private CommonEnum.YesOrNo isInit;

    /**
     * 预览图
     */
    private String previewImage;

}
