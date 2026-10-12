package com.newzkl.platform.plugin.ruleTemplate.model.res;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import lombok.Data;
import java.util.List;

/**
 * 小程序历史门店样式响应；兼容字段仅在此边界保留
 */
@Data
public class StoreStyleAppDetailRes extends BaseDTO {
    /**
     * 样式编码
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
     * 历史描述
     */
    private String packageDescribe;
    /**
     * 页面类型
     */
    private StoreStyleEnum.PageType pageType;
    /**
     * 样式内容，保持JSON字符串
     */
    private String styleContent;
    /**
     * 商品ID集合
     */
    private List<Long> goodsIdList;
    /**
     * 历史页面路由集合，已取消页面业务
     */
    private List<Long> pageRouteIdList = List.of();
    /**
     * 历史关联样式集合，取模板其它样式编码
     */
    private List<String> pageStyleCodeList = List.of();
    /**
     * 预览图
     */
    private String previewImage;
}
