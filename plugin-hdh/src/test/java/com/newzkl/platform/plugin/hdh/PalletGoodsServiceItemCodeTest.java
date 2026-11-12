package com.newzkl.platform.plugin.hdh;

import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuVO;
import com.newzkl.platform.plugin.hdh.model.res.HuiDingHuoProductBatchRes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 会订货商品编码转换测试
 */
@DisplayName("会订货商品编码转换")
class PalletGoodsServiceItemCodeTest {

    @Test
    @DisplayName("渠道编码写入 SKU 顶层 itemCode")
    void buildSkuList_shouldSetTopLevelItemCode() throws ReflectiveOperationException {
        HuiDingHuoProductBatchRes.SkuChannel channel = new HuiDingHuoProductBatchRes.SkuChannel();
        channel.setChannelType("2");
        channel.setPrice(new BigDecimal("10"));
        channel.setOriginalPrice(new BigDecimal("20"));
        channel.setItemCode("HDH-001");
        HuiDingHuoProductBatchRes.Sku sku = new HuiDingHuoProductBatchRes.Sku();
        sku.setSkuId("sku-1");
        sku.setUnit("件");
        sku.setUnitQuantity(1);
        sku.setSkuValues(List.of());
        sku.setSkuChannels(List.of(channel));
        Method method = PalletGoodsService.class.getDeclaredMethod("buildSkuList", List.class, List.class);
        method.setAccessible(true);

        Object result = method.invoke(new PalletGoodsService(), List.of(sku), List.of(2));

        SkuVO converted = ((List<SkuVO>) result).get(0);
        assertEquals("HDH-001", converted.getItemCode());
    }
}
