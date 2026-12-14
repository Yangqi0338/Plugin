package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.goods.application.goods.service.goods.GoodsQueryService;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * {@code GoodsSpuAuditNodeHandler} 行为测试
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("商品审核节点: 事件固定 + 按 spuId 查商品单据组装")
class GoodsSpuAuditNodeHandlerTest {

    @Mock
    private GoodsQueryService goodsQueryService;

    @InjectMocks
    private SpuAuditNodeHandler handler;

    @Test
    @DisplayName("存证业务类型声明为 GOODS_AUDIT")
    void bizType_isGoodsAudit() {
        assertEquals(BizType.GOODS_AUDIT, handler.bizType());
    }

    @Test
    @DisplayName("组装: bizType=GOODS_AUDIT, bizNo=spuId, 归属=供应商, summary 含商品信息")
    void build_queriesSpuAndAssembles() {
        SpuVO spu = new SpuVO();
        spu.setName("测试商品");
        spu.setCode("SP001");
        spu.setAccountId(66L);
        when(goodsQueryService.spuVO(9527L)).thenReturn(spu);
        String message = "{\"spuId\":9527,\"auditState\":2}";

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj(message));

        assertEquals(1, records.size());
        BlockEvidenceDTO record = records.get(0);
        assertEquals(BizType.GOODS_AUDIT, record.getBizType());
        assertEquals("9527", record.getBizNo());
        assertEquals(PurseEnum.User.SUPPLIER.getCode(), record.getAccountType());
        assertEquals(66L, record.getAccountId());
        assertEquals("商品「测试商品」(编码 SP001) 审核通过", record.getSummary());
    }

    @Test
    @DisplayName("商品单据查询为空: 不产生存证记录")
    void build_spuNotFound_returnsEmpty() {
        when(goodsQueryService.spuVO(9527L)).thenReturn(null);

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"spuId\":9527}"));

        assertTrue(records.isEmpty());
    }

    @Test
    @DisplayName("负载缺 spuId: 不命中不产生脏记录")
    void build_missingBizNo_returnsEmpty() {
        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"auditState\":2}"));

        assertTrue(records.isEmpty());
    }

    @Test
    @DisplayName("主体快照: JSON 含 name/spuId/img/title/code/tags, 同角色记录复用同一快照")
    void build_subjectSnapshot_fullFields() {
        SpuVO spu = new SpuVO();
        spu.setId(9527L);
        spu.setName("测试商品");
        spu.setTitle("测试商品长标题 2斤装");
        spu.setCode("SP001");
        spu.setImg("https://cdn.example.com/sp001.jpg");
        spu.setTags(List.of(new DisplayTagVO("NEW", null), new DisplayTagVO("DELIVER_48H", 1), new DisplayTagVO("", null)));
        spu.setAccountId(66L);
        when(goodsQueryService.spuVO(9527L)).thenReturn(spu);

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"spuId\":9527}"));

        assertEquals(1, records.size());
        JSONObject subject = JSONUtil.parseObj(records.get(0).getSubject());
        assertEquals("测试商品", subject.getStr("name"));
        assertEquals(9527L, subject.getLong("spuId"));
        assertEquals("https://cdn.example.com/sp001.jpg", subject.getStr("img"));
        assertEquals("测试商品长标题 2斤装", subject.getStr("title"));
        assertEquals("SP001", subject.getStr("code"));
        assertEquals(List.of("NEW", "DELIVER_48H"), subject.getBeanList("tags", String.class));
    }

    @Test
    @DisplayName("主体快照: 空字段不落键, 标签全空时无 tags 键")
    void build_subjectSnapshot_skipEmptyFields() {
        SpuVO spu = new SpuVO();
        spu.setId(9527L);
        spu.setName("测试商品");
        spu.setCode("SP001");
        spu.setAccountId(66L);
        when(goodsQueryService.spuVO(9527L)).thenReturn(spu);

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"spuId\":9527}"));

        JSONObject subject = JSONUtil.parseObj(records.get(0).getSubject());
        assertEquals("测试商品", subject.getStr("name"));
        assertTrue(!subject.containsKey("img"));
        assertTrue(!subject.containsKey("title"));
        assertTrue(!subject.containsKey("tags"));
    }

    @Test
    @DisplayName("主体快照: 商品名缺失落 null, 老读取侧按名称缺失降级")
    void build_subjectSnapshot_blankName_null() {
        SpuVO spu = new SpuVO();
        spu.setId(9527L);
        spu.setCode("SP001");
        spu.setAccountId(66L);
        when(goodsQueryService.spuVO(9527L)).thenReturn(spu);

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"spuId\":9527}"));

        assertNull(records.get(0).getSubject());
    }
}
