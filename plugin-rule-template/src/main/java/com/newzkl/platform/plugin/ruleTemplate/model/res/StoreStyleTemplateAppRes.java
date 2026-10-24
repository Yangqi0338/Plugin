package com.newzkl.platform.plugin.ruleTemplate.model.res;

import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import java.util.List;

/**
 * 门店样式模板 APP 展示响应
 */
@Data
public class StoreStyleTemplateAppRes extends BaseRes {
    /**
     * 编码
     */
    private String code;
    /**
     * 模板名称
     */
    private String name;
    /**
     * 模板绑定的首页编码
     */
    private String styleCode;
    /**
     * 首页样式内容，保持 JSON 字符串
     */
    private String styleContent;
    /**
     * 首页商品 ID 集合
     */
    private List<Long> goodsIdList;
    /**
     * 模板首页是否正在使用
     */
    private boolean inUse;
    /**
     * 首页预览图
     */
    private String previewImage;
}

