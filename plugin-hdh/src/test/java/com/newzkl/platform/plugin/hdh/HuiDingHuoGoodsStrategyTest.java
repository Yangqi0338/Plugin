package com.newzkl.platform.plugin.hdh;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.goods.domain.service.ThirdPartyGoodsDomain;
import com.newzkl.platform.base.common.ddd.facade.ThirdPartyGoodsResult;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum;
import com.newzkl.platform.plugin.hdh.model.Item;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 会订货商品同步策略单元测试 (domain 端口 mock, 不连库)
 *
 * <p>锁定状态映射 (shelfStatus 0下架→outState 1; 1上架→outState 0, 对齐 new-scm
 * {@code SpuFacadeImpl.hdhEvent} :341-348)、查无 SPU 分支 (synced=false + 失败原因, 不抛栈)、
 * 回写调用参数 (outSpuId 透传 item.id) 与非法报文分支</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("会订货商品同步策略")
class HuiDingHuoGoodsStrategyTest {

    @Mock
    private ThirdPartyGoodsDomain thirdPartyGoodsDomain;

    @InjectMocks
    private HuiDingHuoGoodsStrategy strategy;

    /**
     * shelfStatus=0 (下架): 映射 outState=1 (已下架), 回写成功 synced=true
     */
    @Test
    @DisplayName("shelfStatus=0 下架 → outState=1 回写成功")
    void shelfOffMapsToOutStateDown() {
        Item item = item("hdh-100", 0);
        when(thirdPartyGoodsDomain.syncSpuOutState("hdh-100", 1)).thenReturn(88L);

        ThirdPartyGoodsResult result = sync(item);

        verify(thirdPartyGoodsDomain).syncSpuOutState("hdh-100", 1);
        assertEquals("hdh-100", result.getOutSpuId());
        assertTrue(JSONUtil.parseObj(result.getGoodsRes()).getBool("synced"));
        assertEquals(88L, JSONUtil.parseObj(result.getGoodsRes()).getLong("spuId"));
        assertEquals(1, JSONUtil.parseObj(result.getGoodsRes()).getInt("outState"));
    }

    /**
     * shelfStatus=1 (上架): 映射 outState=0 (已上架), 回写成功
     */
    @Test
    @DisplayName("shelfStatus=1 上架 → outState=0 回写成功")
    void shelfOnMapsToOutStateUp() {
        Item item = item("hdh-101", 1);
        when(thirdPartyGoodsDomain.syncSpuOutState("hdh-101", 0)).thenReturn(89L);

        ThirdPartyGoodsResult result = sync(item);

        verify(thirdPartyGoodsDomain).syncSpuOutState("hdh-101", 0);
        assertTrue(JSONUtil.parseObj(result.getGoodsRes()).getBool("synced"));
        assertEquals(0, JSONUtil.parseObj(result.getGoodsRes()).getInt("outState"));
    }

    /**
     * 查无 SPU (domain 返回 null): synced=false + 失败原因, 不抛异常栈
     */
    @Test
    @DisplayName("查无 SPU → synced=false 含失败原因")
    void spuMissingReturnsFailedReason() {
        Item item = item("hdh-404", 0);
        when(thirdPartyGoodsDomain.syncSpuOutState("hdh-404", 1)).thenReturn(null);

        ThirdPartyGoodsResult result = sync(item);

        assertFalse(JSONUtil.parseObj(result.getGoodsRes()).getBool("synced"));
        assertEquals("spu not found by outSpuId", JSONUtil.parseObj(result.getGoodsRes()).getStr("reason"));
    }

    /**
     * 非法报文 (id 缺失): 不触回写, synced=false
     */
    @Test
    @DisplayName("非法报文不回写")
    void invalidPayloadSkipsWriteback() {
        ThirdPartyGoodsResult result = strategy.sync(
                ThirdPartyOrderEnum.PlatformTypeEnum.HUI_DING_HUO, null, JSONUtil.toJsonStr(new Item()));

        verify(thirdPartyGoodsDomain, never()).syncSpuOutState(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any());
        assertFalse(JSONUtil.parseObj(result.getGoodsRes()).getBool("synced"));
    }

    /**
     * 幂等: 同 item 重复推送走同一覆盖写路径, 入参一致
     */
    @Test
    @DisplayName("重复推送同一覆盖写入参")
    void repeatedPushIsOverwrite() {
        Item item = item("hdh-100", 1);
        when(thirdPartyGoodsDomain.syncSpuOutState("hdh-100", 0)).thenReturn(88L);

        sync(item);
        sync(item);

        verify(thirdPartyGoodsDomain, org.mockito.Mockito.times(2)).syncSpuOutState(eq("hdh-100"), eq(0));
    }

    private ThirdPartyGoodsResult sync(Item item) {
        return strategy.sync(ThirdPartyOrderEnum.PlatformTypeEnum.HUI_DING_HUO, item.getId(), JSONUtil.toJsonStr(item));
    }

    private Item item(String id, Integer shelfStatus) {
        Item item = new Item();
        item.setId(id);
        item.setName("测试商品");
        item.setShelfStatus(shelfStatus);
        return item;
    }
}
