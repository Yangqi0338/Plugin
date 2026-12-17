package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONUtil;
import cn.hutool.json.JSONObject;
import com.newzkl.platform.base.biz.goods.application.goods.service.goods.GoodsQueryService;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.biz.store.application.service.StoreGoodsService;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.State;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code GoodsDistributionNodeHandler} 行为测试
 *
 * <p>纯 JUnit 5 + Mockito, mock 铺货/商品查询服务, 不连数据库</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("渠道商选品节点: 事件固定 + 仅商品级行产生存证, subject=商品主数据快照, 归属渠道商")
class GoodsDistributionNodeHandlerTest {

    @Mock
    private StoreGoodsService storeGoodsService;

    @Mock
    private GoodsQueryService goodsQueryService;

    @InjectMocks
    private GoodsDistributionNodeHandler handler;

    /**
     * 构造一条商品级铺货行
     */
    private StoreGoodsDTO storeGoodsOf() {
        StoreGoodsDTO dto = new StoreGoodsDTO();
        dto.setId(8001L);
        dto.setDataType(StoreGoodsEnum.Type.SPU);
        dto.setSpuId(501L);
        dto.setChannelId(66L);
        dto.setCreateTime(LocalDateTime.of(2026, 12, 15, 11, 0));
        return dto;
    }

    /**
     * 构造商品主数据
     */
    private SpuVO spuOf() {
        SpuVO spu = new SpuVO();
        spu.setId(501L);
        spu.name = "未来科技耳机";
        spu.setCode("SPU-501");
        spu.setImg("https://img.example.com/501.png");
        spu.setTitle("旗舰降噪耳机");
        DisplayTagVO tag = new DisplayTagVO("new", 3);
        spu.setTags(List.of(tag));
        return spu;
    }

    @Test
    @DisplayName("存证业务类型声明为 GOODS_DISTRIBUTION")
    void bizType_isGoodsDistribution() {
        assertEquals(BizType.GOODS_DISTRIBUTION, handler.bizType());
    }

    @Test
    @DisplayName("商品级铺货行: 一条渠道商存证, bizNo=distributionId, bizTime=负载 occurredAt 优先")
    void build_assemblesChannelRecord() {
        when(storeGoodsService.storeGoodsById(8001L)).thenReturn(storeGoodsOf());
        when(goodsQueryService.spuVO(501L)).thenReturn(spuOf());

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj(
                "{\"distributionId\":8001,\"channelId\":66,\"occurredAt\":\"2026-12-15 11:30:00\"}"));

        assertEquals(1, records.size());
        BlockEvidenceDTO record = records.get(0);
        assertEquals(BizType.GOODS_DISTRIBUTION, record.getBizType());
        assertEquals("8001", record.getBizNo());
        assertEquals(State.WAIT, record.getEvidenceState());
        assertEquals(PurseEnum.User.CHANNEL.getCode(), record.getAccountType());
        assertEquals(66L, record.getAccountId());
        assertEquals("8001", record.getBizGroupNo());
        assertEquals("渠道商选品商品「未来科技耳机」(编码 SPU-501)", record.getSummary());
        assertEquals("2026-12-15 11:30:00", cn.hutool.core.date.DateUtil.format(record.getBizTime(), "yyyy-MM-dd HH:mm:ss"));

        JSONObject subject = JSONUtil.parseObj(record.getSubject());
        assertEquals("未来科技耳机", subject.getStr("name"));
        assertEquals(501L, subject.getLong("spuId"));
        assertEquals("https://img.example.com/501.png", subject.getStr("img"));
        assertEquals("旗舰降噪耳机", subject.getStr("title"));
        assertEquals("SPU-501", subject.getStr("code"));
        assertEquals(List.of("new"), subject.getJSONArray("tags").toList(String.class));
    }

    @Test
    @DisplayName("SKU 行: 不产生存证记录且不查商品主数据 (一铺货只出一条商品级存证)")
    void build_skuRow_returnsEmpty() {
        StoreGoodsDTO skuRow = storeGoodsOf();
        skuRow.setDataType(StoreGoodsEnum.Type.SKU);
        when(storeGoodsService.storeGoodsById(8002L)).thenReturn(skuRow);

        assertTrue(handler.build(JSONUtil.parseObj("{\"distributionId\":8002}")).isEmpty());
        verifyNoInteractions(goodsQueryService);
    }

    @Test
    @DisplayName("铺货行缺失: 不产生存证记录")
    void build_rowMissing_returnsEmpty() {
        when(storeGoodsService.storeGoodsById(8003L)).thenReturn(null);

        assertTrue(handler.build(JSONUtil.parseObj("{\"distributionId\":8003}")).isEmpty());
    }

    @Test
    @DisplayName("商品主数据缺失: 不产生存证记录")
    void build_spuMissing_returnsEmpty() {
        when(storeGoodsService.storeGoodsById(8004L)).thenReturn(storeGoodsOf());
        when(goodsQueryService.spuVO(501L)).thenReturn(null);

        assertTrue(handler.build(JSONUtil.parseObj("{\"distributionId\":8004}")).isEmpty());
    }

    @Test
    @DisplayName("负载缺业务编号字段: 不产生存证记录且不查铺货行")
    void build_noBizNoField_returnsEmpty() {
        assertTrue(handler.build(JSONUtil.parseObj("{}")).isEmpty());
        verifyNoInteractions(storeGoodsService);
    }

    @Test
    @DisplayName("负载无 occurredAt: bizTime 回查铺货行创建时间; 商品名缺失 subject 不落快照")
    void build_fallbackBizTime_andBlankNameSubjectNull() {
        StoreGoodsDTO storeGoods = storeGoodsOf();
        when(storeGoodsService.storeGoodsById(8005L)).thenReturn(storeGoods);
        SpuVO spu = spuOf();
        spu.name = " ";
        when(goodsQueryService.spuVO(501L)).thenReturn(spu);

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"distributionId\":8005}"));

        assertEquals(1, records.size());
        assertEquals("2026-12-15 11:00:00", cn.hutool.core.date.DateUtil.format(records.get(0).getBizTime(), "yyyy-MM-dd HH:mm:ss"));
        assertNull(records.get(0).getSubject());
    }
}
