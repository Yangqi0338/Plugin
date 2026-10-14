package com.newzkl.platform.plugin.ruleTemplate.model.res;

import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleTemplateDTO;
import lombok.Data;
import java.util.ArrayList;
import java.util.List;

/**
 * 门店样式模板出参
 */
@Data
public class StoreStyleTemplateRes extends StoreStyleTemplateDTO {
    /**
     * 模板内各样式商品 ID 去重后的总数
     */
    private Integer goodsNum;
    /**
     * 模板内样式简要列表，空模板返回空列表
     */
    private List<StyleInfo> styleList = new ArrayList<>();
    /**
     * 模板首页样式预览图
     */
    private String previewImage;
}

