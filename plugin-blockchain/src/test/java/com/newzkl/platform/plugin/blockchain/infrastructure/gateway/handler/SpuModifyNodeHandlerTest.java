package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONUtil;
import cn.hutool.json.JSONObject;
import com.newzkl.platform.base.biz.goods.application.goods.service.goods.GoodsQueryService;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.State;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code SpuModifyNodeHandler} 行为测试
 *
 * <p>纯 JUnit 5 + Mockito, mock 商品查询服务, 不连数据库</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("商品信息修改节点: 事件固定 + bizNo=工单id, subject=商品主数据快照, 归属供应商")
class SpuModifyNodeHandlerTest {

    @Mock
    private GoodsQueryService goodsQueryService;

    @InjectMocks
    private SpuModifyNodeHandler handler;

    /**
     * 构造商品主数据
     */
    private SpuVO spuOf() {
        SpuVO spu = new SpuVO();
        spu.setId(501L);
        spu.name = "未来科技耳机";
        spu.setCode("SPU-501");
        spu.setAccountId(88L);
        spu.setAuditPassTime(LocalDateTime.of(2026, 11, 1, 9, 0));
        return spu;
    }

    @Test
    @DisplayName("存证业务类型声明为 GOODS_MODIFY")
    void bizType_isGoodsModify() {
        assertEquals(BizType.GOODS_MODIFY, handler.bizType());
    }

    @Test
    @DisplayName("命中: 一条供应商存证, bizNo=workTableId, bizGroupNo=spuId, bizTime=负载 occurredAt 优先")
    void build_assemblesSupplierRecord() {
        when(goodsQueryService.spuVO(501L)).thenReturn(spuOf());

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj(
                "{\"workTableId\":3001,\"spuId\":501,\"occurredAt\":\"2026-12-15 14:00:00\"}"));

        assertEquals(1, records.size());
        BlockEvidenceDTO record = records.get(0);
        assertEquals(BizType.GOODS_MODIFY, record.getBizType());
        assertEquals("3001", record.getBizNo());
        assertEquals(State.WAIT, record.getEvidenceState());
        assertEquals(PurseEnum.User.SUPPLIER.getCode(), record.getAccountType());
        assertEquals(88L, record.getAccountId());
        assertEquals("501", record.getBizGroupNo());
        assertEquals("商品「未来科技耳机」(编码 SPU-501) 信息修改审核通过", record.getSummary());
        assertEquals("2026-12-15 14:00:00", cn.hutool.core.date.DateUtil.format(record.getBizTime(), "yyyy-MM-dd HH:mm:ss"));

        JSONObject subject = JSONUtil.parseObj(record.getSubject());
        assertEquals("未来科技耳机", subject.getStr("name"));
        assertEquals(501L, subject.getLong("spuId"));
        assertEquals("SPU-501", subject.getStr("code"));
    }

    @Test
    @DisplayName("负载缺 spuId: 不产生存证记录且不查商品")
    void build_noSpuId_returnsEmpty() {
        assertTrue(handler.build(JSONUtil.parseObj("{\"workTableId\":3002}")).isEmpty());
        verifyNoInteractions(goodsQueryService);
    }

    @Test
    @DisplayName("负载缺业务编号字段: 不产生存证记录")
    void build_noBizNoField_returnsEmpty() {
        assertTrue(handler.build(JSONUtil.parseObj("{\"spuId\":501}")).isEmpty());
        verifyNoInteractions(goodsQueryService);
    }

    @Test
    @DisplayName("商品主数据缺失: 不产生存证记录")
    void build_spuMissing_returnsEmpty() {
        when(goodsQueryService.spuVO(502L)).thenReturn(null);

        assertTrue(handler.build(JSONUtil.parseObj("{\"workTableId\":3003,\"spuId\":502}")).isEmpty());
    }

    @Test
    @DisplayName("负载无 occurredAt: bizTime 回查商品审核通过时间")
    void build_fallbackBizTime_auditPassTime() {
        when(goodsQueryService.spuVO(501L)).thenReturn(spuOf());

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"workTableId\":3004,\"spuId\":501}"));

        assertEquals(1, records.size());
        assertEquals("2026-11-01 09:00:00", cn.hutool.core.date.DateUtil.format(records.get(0).getBizTime(), "yyyy-MM-dd HH:mm:ss"));
    }
}
