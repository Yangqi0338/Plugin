package com.newzkl.platform.plugin.ruleTemplate.model.req;

import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import lombok.Data;
import jakarta.validation.constraints.Size;

import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 门店样式领域对象
 */
@Data
public class StoreStyleCreateReq implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 样式名称
     */
    @NotNull(message = "样式名称不能为空")
    @Size(max = 20, message = "样式名称长度不能超过20")
    private String styleName;

    /**
     * 样板店ID（可选，传入则基于样板店样式生成）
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
     * @ext 逗号隔开存储
     */
    private List<Long> goodsIdList;

    /**
     * 预览图
     */
    private String previewImage;

}