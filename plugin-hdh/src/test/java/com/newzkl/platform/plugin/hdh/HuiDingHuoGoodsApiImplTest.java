package com.newzkl.platform.plugin.hdh;

import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartyGoodsSnapshotDTO;
import com.newzkl.platform.plugin.hdh.model.res.HuiDingHuoProductDetailRes;
import com.newzkl.platform.plugin.hdh.spi.HuiDingHuoGoodsApiImpl;
import com.newzkl.platform.plugin.hdh.utils.HuiDingHuoGoodsUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 会订货货盘商品查询实现测试
 *
 * @author KC
 */
@DisplayName("会订货货盘商品查询")
class HuiDingHuoGoodsApiImplTest {

    private final HuiDingHuoGoodsApiImpl goodsApi = new HuiDingHuoGoodsApiImpl();

    @Test
    @DisplayName("有数据时映射为同步快照")
    void mapsResponseToSnapshot() {
        HuiDingHuoProductDetailRes response = new HuiDingHuoProductDetailRes();
        HuiDingHuoProductDetailRes.Item item = new HuiDingHuoProductDetailRes.Item();
        item.setId("hdh-1");
        item.setName("商品");
        item.setShelfStatus(1);
        response.setData(List.of(item));
        try (MockedStatic<HuiDingHuoGoodsUtils> mocked = Mockito.mockStatic(HuiDingHuoGoodsUtils.class)) {
            mocked.when(() -> HuiDingHuoGoodsUtils.getProductById(Mockito.any())).thenReturn(response);
            ThirdPartyGoodsSnapshotDTO snapshot = goodsApi.getProductById("hdh-1");
            assertEquals("hdh-1", snapshot.getOutSpuId());
            assertEquals(0, snapshot.getOutState());
        }
    }

    @Test
    @DisplayName("无数据返回空")
    void returnsNullWhenNoData() {
        try (MockedStatic<HuiDingHuoGoodsUtils> mocked = Mockito.mockStatic(HuiDingHuoGoodsUtils.class)) {
            mocked.when(() -> HuiDingHuoGoodsUtils.getProductById(Mockito.any())).thenReturn(null);
            assertNull(goodsApi.getProductById("hdh-1"));
        }
    }

    @Test
    @DisplayName("外部异常返回空")
    void returnsNullWhenException() {
        try (MockedStatic<HuiDingHuoGoodsUtils> mocked = Mockito.mockStatic(HuiDingHuoGoodsUtils.class)) {
            mocked.when(() -> HuiDingHuoGoodsUtils.getProductById(Mockito.any()))
                    .thenThrow(new RuntimeException("fail"));
            assertNull(goodsApi.getProductById("hdh-1"));
        }
    }
}
