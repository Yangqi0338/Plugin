package com.newzkl.platform.plugin.hdh;

import com.newzkl.platform.base.biz.goods.domain.spi.ThirdPartyGoodsRecordProcessor;
import com.newzkl.platform.plugin.hdh.model.HdhCallbackResponse;
import com.newzkl.platform.plugin.hdh.model.Item;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

/**
 * 会订货商品回调控制器测试
 *
 * @author KC
 */
@DisplayName("会订货商品回调控制器")
class HdhGoodsNotifyControllerTest {

    private final HdhGoodsNotifyController controller = new HdhGoodsNotifyController();

    @Test
    @DisplayName("处理成功返回 success=1")
    void returnsSuccessOne() {
        ThirdPartyGoodsRecordProcessor processor = Mockito.mock(ThirdPartyGoodsRecordProcessor.class);
        try (MockedStatic<ThirdPartyGoodsRecordProcessor> mocked = Mockito.mockStatic(ThirdPartyGoodsRecordProcessor.class)) {
            mocked.when(ThirdPartyGoodsRecordProcessor::find).thenReturn(processor);
            HdhCallbackResponse response = controller.hdhGoodsEvent(item());
            assertEquals(1, response.getSuccess());
        }
    }

    @Test
    @DisplayName("处理异常返回 success=0")
    void returnsSuccessZeroOnException() {
        ThirdPartyGoodsRecordProcessor processor = Mockito.mock(ThirdPartyGoodsRecordProcessor.class);
        try (MockedStatic<ThirdPartyGoodsRecordProcessor> mocked = Mockito.mockStatic(ThirdPartyGoodsRecordProcessor.class)) {
            mocked.when(ThirdPartyGoodsRecordProcessor::find).thenReturn(processor);
            doThrow(new RuntimeException("fail")).when(processor).sync(any(), any(), any());
            HdhCallbackResponse response = controller.hdhGoodsEvent(item());
            assertEquals(0, response.getSuccess());
        }
    }

    private Item item() {
        Item item = new Item();
        item.setId("hdh-1");
        item.setShelfStatus(1);
        return item;
    }
}
