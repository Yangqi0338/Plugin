package com.newzkl.platform.plugin.audit.action.cmd;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import jakarta.validation.constraints.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * SPU 工单审批执行命令
 *
 * @param workTableId 工单主键
 * @param skuSalePrice 审核录入的 SKU 销售价, 结构 {skuId/tempId/name: salePrice}, 可空
 * @param editCommand 审核页提交的业务命令 JSON 串, 当前承载 SKU 审核价 Map
 * @author KC
 */
public record SpuWorkTableExecuteCommand(
        @NotNull Long workTableId,
        Map<String, String> skuSalePrice,
        String editCommand
) {

    /**
     * 解析审核价 Map
     *
     * <p>兼容两条入口: 老客户端直接传 `skuSalePrice`, 审核页传 `editCommand` JSON 串。
     * 两者都为空时返回空 Map, 由后续审核流程按无改价处理。</p>
     *
     * @return SKU 审核价 Map, 恒非 null
     */
    public Map<String, String> resolveSkuSalePrice() {
        if (skuSalePrice != null && !skuSalePrice.isEmpty()) {
            return skuSalePrice;
        }
        if (StrUtil.isBlank(editCommand)) {
            return Map.of();
        }
        JSONObject object = JSON.parseObject(editCommand);
        Map<String, String> result = new LinkedHashMap<>();
        if (object != null) {
            object.forEach((key, value) -> {
                if (value != null) {
                    result.put(key, String.valueOf(value));
                }
            });
        }
        return result;
    }
}
