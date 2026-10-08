package com.newzkl.platform.plugin.ruleTemplate.model.entity;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 门店样式领域对象
 *
 * <p>由 plugin {@code StoreStyleDTO} 归并而来(D5): 以本类为正名, 并入 client/modelShopId/modelShopName 等字段,
 * goodsIdList 统一为 {@code List<Long>}(R44, 落库由 NumberCommaListTypeHandler 编解码)</p>
 */
@Data
public class StoreStyleDTO extends BaseDTO {
    /**
     * 样式code
     */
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
     * 是否为样板店样式
     */
    private CommonEnum.YesOrNo isModelShop;

    /**
     * 状态
     */
    private StoreStyleEnum.State state;

    /**
     * 数据端
     */
    private AccountEnum.Client client;

    /**
     * 样板店ID
     */
    private Long modelShopId;

    /**
     * 样板店名称
     */
    private String modelShopName;

    /**
     * 页面类型：HOME_PAGE首页
     */
    @NotNull
    private StoreStyleEnum.PageType pageType;

    /**
     * 样式内容
     */
    private String styleContent;

    /**
     * 商品id集合
     */
    private List<Long> goodsIdList;

    /**
     * 页面路由id集合(app_page.id)
     */
    private List<Long> pageRouteIdList;

    /**
     * 页面样式code集合
     */
    private List<String> pageStyleCodeList;

    /**
     * 预览图
     */
    private String previewImage;

}
