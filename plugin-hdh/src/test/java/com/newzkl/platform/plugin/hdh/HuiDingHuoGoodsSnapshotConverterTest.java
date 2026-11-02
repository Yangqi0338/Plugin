package com.newzkl.platform.plugin.hdh;

import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartyGoodsSnapshotDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartySkuChannelSnapshotDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartySkuSnapshotDTO;
import com.newzkl.platform.plugin.hdh.model.Item;
import com.newzkl.platform.plugin.hdh.utils.HuiDingHuoGoodsSnapshotConverter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 会订货商品快照转换测试
 *
 * @author KC
 */
@DisplayName("会订货商品快照转换")
class HuiDingHuoGoodsSnapshotConverterTest {

    @Test
    @DisplayName("转换商品与 SKU 渠道价格")
    void convertsGoodsAndSkuChannelPrice() {
        Item item = new Item();
        item.setId("4613460216097033971");
        item.setShelfStatus(1);
        item.setName("PRL 男士小马标纯色外套");
        item.setImageList(List.of("https://img.example.com/1.jpg"));
        item.setSellingPoints(List.of("全网主推"));
        Item.Sku sku = new Item.Sku();
        sku.setSkuId("1079240112199003433");
        sku.setUnit("件");
        sku.setUnitQuantity(1);
        Item.SkuDetailValue value = new Item.SkuDetailValue();
        value.setSkuName("颜色");
        value.setSkuValue("白");
        sku.setSkuValues(List.of(value));
        Item.SkuChannel channel = new Item.SkuChannel();
        channel.setChannelType("1101");
        channel.setPrice(new BigDecimal("33"));
        channel.setOriginalPrice(new BigDecimal("1099"));
        channel.setSalesStatus(1);
        channel.setItemCode("5STR16YEW034F");
        channel.setMinBuyNum(2);
        sku.setSkuChannels(List.of(channel));
        item.setSkuList(List.of(sku));

        ThirdPartyGoodsSnapshotDTO snapshot = HuiDingHuoGoodsSnapshotConverter.toSnapshot(item);

        assertNotNull(snapshot);
        assertEquals("4613460216097033971", snapshot.getOutSpuId());
        assertEquals(1, snapshot.getSellingPoints().size());
        assertEquals(1, snapshot.getSkuList().size());
        ThirdPartySkuSnapshotDTO skuSnapshot = snapshot.getSkuList().get(0);
        assertEquals("1079240112199003433", skuSnapshot.getOutSkuId());
        assertEquals("1件", skuSnapshot.getUnit());
        assertEquals(2, skuSnapshot.getSaleAttributes().size());
        ThirdPartySkuChannelSnapshotDTO channelSnapshot = skuSnapshot.getChannels().get(0);
        assertEquals(3300, channelSnapshot.getSupplyPrice().getCent());
        assertEquals(109900, channelSnapshot.getMarketPrice().getCent());
        assertEquals("5STR16YEW034F", channelSnapshot.getItemCode());
        assertEquals(2, channelSnapshot.getMinBuyNum());
    }
}
