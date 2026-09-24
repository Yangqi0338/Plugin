package com.newzkl.platform.plugin.ruleTemplate.model.res;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.ModelShopDTO;
import lombok.Data;

/**
 * @author niu
 * @description: 样板店VO
 * @date 2024/4/7 14:54
 */
@Data
public class ModelShopRes extends ModelShopDTO {

    /**
     * 关联商品数
     */
    private Integer goodsNum;

    /**
     * 样式
     */
//    @JsonUnwrapped
    private StoreStyleDTO storeStyle;

}
