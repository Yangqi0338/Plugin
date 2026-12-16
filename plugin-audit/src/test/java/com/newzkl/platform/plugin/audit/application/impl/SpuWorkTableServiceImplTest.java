package com.newzkl.platform.plugin.audit.application.impl;

import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SkuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.event.SpuSaleChangedByWorkTable;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuAttributeVO;
import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.plugin.audit.domain.SpuWorkTableDomain;
import com.newzkl.platform.plugin.audit.model.dto.SkuAuditDTO;
import com.newzkl.platform.plugin.audit.model.dto.SpuAuditDTO;
import com.newzkl.platform.plugin.audit.model.dto.SpuWorkTableDTO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 工单通过编排测试
 *
 * <p>锁定铺货快照刷新/下架范围, 以及工单提交的四类 SKU 价格在审批时完整落到 SkuDTO。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SPU 工单通过编排")
class SpuWorkTableServiceImplTest {

    private static final Long WORK_TABLE_ID = 70001L;

    private static final Long SPU_ID = 30001L;

    @Mock
    private SpuWorkTableDomain spuWorkTableDomain;

    @Mock
    private SpuDomain spuDomain;

    @Mock
    private StoreGoodsDomain storeGoodsDomain;

    @Mock
    private ApplicationEventPublisher events;

    private SpuWorkTableServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SpuWorkTableServiceImpl(spuWorkTableDomain, spuDomain, storeGoodsDomain, events);
    }

    @Test
    void failedApprovalDoesNotPublishSaleChange() {
        SpuAuditDTO editInfo = new SpuAuditDTO();
        editInfo.setId(SPU_ID);
        when(spuWorkTableDomain.workTable(WORK_TABLE_ID))
                .thenReturn(workTable(SpuEnum.OperateTarget.SALE_ATTRIBUTE, SpuEnum.OperateType.DELETE, editInfo));
        org.mockito.Mockito.doThrow(IllegalStateException.class).when(spuWorkTableDomain).markPass(WORK_TABLE_ID, Map.of());

        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class, () -> service.pass(WORK_TABLE_ID, Map.of()));
        org.mockito.Mockito.verifyNoInteractions(events);
    }

    @Test
    @DisplayName("SPU_BASE: 只刷新快照, 不改 SPU 与铺货状态")
    void spuBaseShouldRefreshSnapshotOnly() {
        SpuAuditDTO editInfo = new SpuAuditDTO();
        editInfo.setId(SPU_ID);
        when(spuWorkTableDomain.workTable(WORK_TABLE_ID))
                .thenReturn(workTable(SpuEnum.OperateTarget.SPU_BASE, SpuEnum.OperateType.UPDATE, editInfo));

        service.pass(WORK_TABLE_ID, Map.of());

        verify(spuDomain).spuUpdate(any(SpuDTO.class));
        verify(storeGoodsDomain).refreshSnapshot(SPU_ID);
        verify(spuDomain, never()).spuUp(any(), any());
        verify(storeGoodsDomain, never()).upDownEvent(any(), any());
        verify(spuWorkTableDomain).markPass(WORK_TABLE_ID, Map.of());
        org.mockito.Mockito.verifyNoInteractions(events);
    }

    @Test
    @DisplayName("PARAM_ATTRIBUTE: 只改参数属性, 不刷新快照也不下架")
    void paramAttributeShouldNotTouchStoreGoods() {
        SpuAuditDTO editInfo = new SpuAuditDTO();
        editInfo.setId(SPU_ID);
        when(spuWorkTableDomain.workTable(WORK_TABLE_ID))
                .thenReturn(workTable(SpuEnum.OperateTarget.PARAM_ATTRIBUTE, SpuEnum.OperateType.UPDATE, editInfo));

        service.pass(WORK_TABLE_ID, Map.of());

        verify(spuDomain).spuUpdate(any(SpuDTO.class));
        verify(storeGoodsDomain, never()).refreshSnapshot(any());
        org.mockito.Mockito.verifyNoInteractions(events);
        verify(storeGoodsDomain, never()).upDownEvent(any(), any());
    }

    @Test
    @DisplayName("SALE_ATTRIBUTE DELETE: 仅刷快照, 无涨价不下架")
    void saleAttributeDeleteShouldRefreshSnapshotOnly() {
        SpuAuditDTO editInfo = new SpuAuditDTO();
        editInfo.setId(SPU_ID);
        when(spuWorkTableDomain.workTable(WORK_TABLE_ID))
                .thenReturn(workTable(SpuEnum.OperateTarget.SALE_ATTRIBUTE, SpuEnum.OperateType.DELETE, editInfo));

        service.pass(WORK_TABLE_ID, Map.of());
        verify(events).publishEvent(new SpuSaleChangedByWorkTable(SPU_ID));

        verify(spuDomain).spuUpdate(any(SpuDTO.class));
        verify(storeGoodsDomain).refreshSnapshot(SPU_ID);
        verify(spuDomain, never()).spuUp(any(), any());
        verify(storeGoodsDomain, never()).upDownEvent(any(), any());
    }

    @Test
    @DisplayName("SALE_ATTRIBUTE ADD: 补入存量 SKU, 避免误删旧规格")
    void saleAttributeAddShouldKeepExistingSku() {
        SpuAttributeVO attr = new SpuAttributeVO();
        attr.setName("颜色");
        attr.setValue("[\"红\",\"蓝\",\"绿\"]");
        SpuAttributeVO oldAttr = new SpuAttributeVO();
        oldAttr.setName("颜色");
        oldAttr.setValue("[\"红\",\"蓝\"]");

        SkuAuditDTO newSku = new SkuAuditDTO();
        newSku.setName("绿");
        newSku.setMarketPrice(Money.of("20"));
        newSku.setSupplyPrice(Money.of("5"));
        newSku.setUnitPrice(Money.of("30"));
        SpuAuditDTO editInfo = new SpuAuditDTO();
        editInfo.setId(SPU_ID);
        editInfo.setSkuList(List.of(newSku));
        editInfo.setSpuSaleAttributeList(List.of(attr));
        when(spuWorkTableDomain.workTable(WORK_TABLE_ID))
                .thenReturn(workTable(SpuEnum.OperateTarget.SALE_ATTRIBUTE, SpuEnum.OperateType.ADD, editInfo));

        SpuDTO oldSpu = new SpuDTO();
        oldSpu.setId(SPU_ID);
        oldSpu.setState(SpuEnum.State.SALE);
        oldSpu.setSpuSaleAttributeList(List.of(oldAttr));
        when(spuDomain.detail(SPU_ID)).thenReturn(oldSpu);
        SkuVO oldSku = new SkuVO();
        oldSku.setId(11L);
        oldSku.setName("红");
        oldSku.setMarketPrice(Money.of("20"));
        oldSku.setSupplyPrice(Money.of("5"));
        oldSku.setSalePrice(Money.of("8"));
        oldSku.setUnitPrice(Money.of("30"));
        when(spuDomain.skuVOList(any())).thenReturn(List.of(oldSku));

        service.pass(WORK_TABLE_ID, Map.of());

        ArgumentCaptor<SpuDTO> captor = ArgumentCaptor.forClass(SpuDTO.class);
        verify(spuDomain).spuUpdate(captor.capture());
        List<SkuDTO> saved = captor.getValue().getSkuList();
        verify(events).publishEvent(new SpuSaleChangedByWorkTable(SPU_ID));
        assertEquals(2, saved.size());
        assertEquals(11L, saved.get(0).getId());
        verify(storeGoodsDomain).refreshSnapshot(SPU_ID);
        verify(spuDomain, never()).spuUp(any(), any());
        verify(storeGoodsDomain, never()).upDownEvent(any(), any());
    }

    @Test
    @DisplayName("SKU_BASE: 市场价/供货价/建议零售价完整下发, 审核价覆盖销售价")
    void skuBaseShouldCarryAllPricesAndOverrideSalePrice() {
        SkuAuditDTO sku = new SkuAuditDTO();
        sku.setId(11L);
        sku.setTempId("1001");
        sku.setMarketPrice(Money.of("20"));
        sku.setSupplyPrice(Money.of("5"));
        sku.setSalePrice(Money.of("8"));
        sku.setUnitPrice(Money.of("30"));
        SpuAuditDTO editInfo = new SpuAuditDTO();
        editInfo.setId(SPU_ID);
        editInfo.setSkuList(List.of(sku));
        when(spuWorkTableDomain.workTable(WORK_TABLE_ID))
                .thenReturn(workTable(SpuEnum.OperateTarget.SKU_BASE, SpuEnum.OperateType.UPDATE, editInfo));
        when(spuDomain.detail(SPU_ID)).thenReturn(spu(SpuEnum.State.SALE));
        SkuVO oldSku = new SkuVO();
        oldSku.setId(11L);
        oldSku.setSalePrice(Money.of("8"));
        when(spuDomain.skuVOList(any())).thenReturn(List.of(oldSku));

        // 前端审核价 Map 的 key 是 SKU 主键, 不是 tempId
        service.pass(WORK_TABLE_ID, Map.of("11", "9.90"));
        verify(events).publishEvent(new SpuSaleChangedByWorkTable(SPU_ID));

        ArgumentCaptor<SpuDTO> captor = ArgumentCaptor.forClass(SpuDTO.class);
        verify(spuDomain).spuUpdate(captor.capture());
        SkuDTO saved = captor.getValue().getSkuList().get(0);
        assertEquals(Money.of("20"), saved.getMarketPrice());
        assertEquals(Money.of("5"), saved.getSupplyPrice());
        assertEquals(Money.of("9.90"), saved.getSalePrice());
        assertEquals(Money.of("30"), saved.getUnitPrice());
        verify(storeGoodsDomain).refreshSnapshot(SPU_ID);
        verify(spuDomain).spuUp(CommonEnum.YesOrNo.NO, List.of(SPU_ID));
        verify(storeGoodsDomain, never()).upDownEvent(any(), any());
    }

    @Test
    @DisplayName("SKU_BASE: 降价只刷快照, 不下架")
    void skuBasePriceDownShouldNotDown() {
        SkuAuditDTO sku = new SkuAuditDTO();
        sku.setId(11L);
        sku.setMarketPrice(Money.of("20"));
        sku.setSupplyPrice(Money.of("5"));
        sku.setSalePrice(Money.of("8"));
        sku.setUnitPrice(Money.of("30"));
        SpuAuditDTO editInfo = new SpuAuditDTO();
        editInfo.setId(SPU_ID);
        editInfo.setSkuList(List.of(sku));
        when(spuWorkTableDomain.workTable(WORK_TABLE_ID))
                .thenReturn(workTable(SpuEnum.OperateTarget.SKU_BASE, SpuEnum.OperateType.UPDATE, editInfo));
        SkuVO oldSku = new SkuVO();
        oldSku.setId(11L);
        oldSku.setSalePrice(Money.of("10"));
        when(spuDomain.skuVOList(any())).thenReturn(List.of(oldSku));

        service.pass(WORK_TABLE_ID, Map.of("11", "8"));
        verify(events).publishEvent(new SpuSaleChangedByWorkTable(SPU_ID));

        verify(storeGoodsDomain).refreshSnapshot(SPU_ID);
        verify(spuDomain, never()).spuUp(any(), any());
        verify(storeGoodsDomain, never()).upDownEvent(any(), any());
    }

    @Test
    @DisplayName("SKU_BASE: 涨价且商品已下架, 只兜底铺货下架")
    void skuBaseAlreadyDownShouldOnlyDistribute() {
        SkuAuditDTO sku = new SkuAuditDTO();
        sku.setId(11L);
        sku.setMarketPrice(Money.of("20"));
        sku.setSupplyPrice(Money.of("5"));
        sku.setSalePrice(Money.of("9.90"));
        sku.setUnitPrice(Money.of("30"));
        SpuAuditDTO editInfo = new SpuAuditDTO();
        editInfo.setId(SPU_ID);
        editInfo.setSkuList(List.of(sku));
        when(spuWorkTableDomain.workTable(WORK_TABLE_ID))
                .thenReturn(workTable(SpuEnum.OperateTarget.SKU_BASE, SpuEnum.OperateType.UPDATE, editInfo));
        when(spuDomain.detail(SPU_ID)).thenReturn(spu(SpuEnum.State.PLATFORM_DOWN));
        SkuVO oldSku = new SkuVO();
        oldSku.setId(11L);
        oldSku.setSalePrice(Money.of("8"));
        when(spuDomain.skuVOList(any())).thenReturn(List.of(oldSku));

        service.pass(WORK_TABLE_ID, Map.of());

        verify(storeGoodsDomain).refreshSnapshot(SPU_ID);
        verify(storeGoodsDomain).upDownEvent(SpuEnum.State.PLATFORM_DOWN, List.of(SPU_ID));
        verify(spuDomain, never()).spuUp(any(), any());
    }

    private SpuDTO spu(SpuEnum.State state) {
        SpuDTO spu = new SpuDTO();
        spu.setId(SPU_ID);
        spu.setState(state);
        return spu;
    }

    private SpuWorkTableDTO workTable(SpuEnum.OperateTarget target, SpuEnum.OperateType type,
                                      SpuAuditDTO editInfo) {
        SpuWorkTableDTO workTable = new SpuWorkTableDTO();
        workTable.setId(WORK_TABLE_ID);
        workTable.setSpuId(SPU_ID);
        workTable.setAuditState(AuditEnum.State.AUDITING);
        workTable.setOperateTarget(target);
        workTable.setOperateType(type);
        workTable.setSpuEditInfo(editInfo);
        return workTable;
    }
}
