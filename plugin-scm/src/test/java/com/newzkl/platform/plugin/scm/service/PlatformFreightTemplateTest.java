package com.newzkl.platform.plugin.scm.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.biz.goods.infrastructure.adapt.repository.SpuRepositoryImpl;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.SkuDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.SpuDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SpuDO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuExpandVO;
import com.newzkl.platform.base.biz.order.infrastructure.adapt.repository.freight.FreightTemplateRepositoryImpl;
import com.newzkl.platform.base.biz.order.infrastructure.dao.FreightTemplateDAO;
import com.newzkl.platform.base.biz.order.infrastructure.entity.FreightTemplateDO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.action.config.json.JacksonConfig;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.base.common.ddd.model.enums.order.ExpressEnum;
import com.newzkl.platform.base.common.ddd.model.vo.FreePostConditionVO;
import com.newzkl.platform.base.common.ddd.model.vo.FreightTemplateInfo;
import com.newzkl.platform.base.common.ddd.model.vo.RegionVO;
import com.newzkl.platform.plugin.scm.gateway.PlatformGateway;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

import java.math.BigDecimal;
import java.util.List;

import static com.newzkl.platform.base.common.core.model.enums.CommonEnum.YesOrNo.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PlatformFreightTemplateTest {
    private final FreightTemplateDAO dao = mock(FreightTemplateDAO.class);
    private final SpuDAO spus = mock(SpuDAO.class);
    private final PlatformGateway gateway = mock(PlatformGateway.class);
    private final PlatformFreightTemplateService service = new PlatformFreightTemplateService(
            new FreightTemplateRepositoryImpl(dao), new SpuRepositoryImpl(spus, mock(SkuDAO.class)), gateway);

    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration config = new MybatisConfiguration();
        config.getTypeHandlerRegistry().register(ExecutorDTO.class, JacksonTypeHandler.class);
        config.getTypeHandlerRegistry().register(FreePostConditionVO.class, JacksonTypeHandler.class);
        config.getTypeHandlerRegistry().register(List.class, JacksonTypeHandler.class);
        config.getTypeHandlerRegistry().register(Money.class, MoneyTypeHandler.class);
        config.getTypeHandlerRegistry().register(SpuExpandVO.class, JacksonTypeHandler.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(config, ""), FreightTemplateDO.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(config, ""), SpuDO.class);
    }

    @Test
    void copiesCompleteSnapshotAfterWireRoundTripAndReusesLocalId() throws Exception {
        JacksonConfig jackson = new JacksonConfig();
        ObjectMapper mapper = new ObjectMapper().registerModule(jackson.moneyJacksonModule())
                .registerModule(jackson.enumDeserializeModule()).registerModule(jackson.jsonTimeModule());
        ApiSpuVO source = mapper.readValue(mapper.writeValueAsBytes(source()), ApiSpuVO.class);
        when(dao.insert(any(FreightTemplateDO.class))).thenAnswer(invocation -> {
            FreightTemplateDO row = invocation.getArgument(0);
            assertNull(row.getId());
            assertEquals(999L, row.getPlatformTemplateId());
            assertEquals("华东", row.getName());
            assertEquals(NO, row.getFreePost());
            assertEquals(YES, row.getIsGroupCalculate());
            assertEquals(YES, row.getIsDefault());
            assertEquals(ExpressEnum.PriceType.WEIGHT, row.getPricingManner());
            assertEquals(YES, row.getIsFreePostCondition());
            assertEquals(ExpressEnum.FreePostType.NUMBER, row.getFreePostCondition().getType());
            assertEquals(5, row.getFreePostCondition().getValue());
            RegionVO rule = row.getRegionSpec().getFirst();
            assertEquals(List.of(310000), rule.getProvince());
            assertEquals(ExpressEnum.RegionType.ONLY, rule.getType());
            assertEquals(BigDecimal.ONE, rule.getFirstPiece());
            assertEquals(800L, rule.getFirstAmount().getCent());
            assertEquals(BigDecimal.TWO, rule.getSecondPiece());
            assertEquals(300L, rule.getSecondAmount().getCent());
            row.setId(81L);
            return 1;
        });
        when(dao.findPlatformTemplate(999L, false)).thenReturn(null, existing());
        when(dao.update(any(FreightTemplateDO.class), any())).thenReturn(1);
        assertEquals(81L, service.localId(source));
        assertEquals(81L, service.localId(source));
        verify(dao).insert(any(FreightTemplateDO.class));
    }

    @Test
    void concurrentInsertReadsCommittedWinner() {
        when(dao.insert(any(FreightTemplateDO.class))).thenThrow(new DuplicateKeyException("race"));
        when(dao.findPlatformTemplate(999L, true)).thenReturn(existing());
        when(dao.update(any(FreightTemplateDO.class), any())).thenReturn(1);
        assertEquals(81L, service.localId(source()));
    }

    @Test
    void unchangedRulesDoNotWriteAgain() {
        ApiSpuVO spu = source();
        FreightTemplateDO copy = TransferUtils.transfer(spu.getFreightTemplate(), FreightTemplateDO.class);
        copy.setId(81L);
        copy.setPlatformTemplateId(999L);
        when(dao.findPlatformTemplate(999L, false)).thenReturn(copy);
        assertEquals(81L, service.localId(spu));
        verify(dao, never()).update(any(FreightTemplateDO.class), any());
    }

    @Test
    void noImportedTemplateDoesNotRequestProducts() {
        when(dao.selectList(any())).thenReturn(List.of());
        service.reconcile();
        verifyNoInteractions(spus, gateway);
    }

    @Test
    void unconfiguredStaysUnboundAndDanglingRemoteIdFailsClosed() {
        ApiSpuVO spu = new ApiSpuVO();
        assertNull(service.localId(spu));
        verifyNoInteractions(dao);
        spu.setFreightTemplateId(999L);
        assertThrows(BusinessException.class, () -> service.localId(spu));
        verify(dao, never()).insert(any(FreightTemplateDO.class));
    }

    @Test
    void repeatImportClearsRemovedRulesAndKeepsLocalIdentity() {
        when(dao.findPlatformTemplate(999L, false)).thenReturn(existing());
        ApiSpuVO spu = source();
        FreightTemplateInfo free = new FreightTemplateInfo();
        free.setName("全国包邮");
        free.setFreePost(YES);
        spu.setFreightTemplate(free);
        when(dao.update(any(FreightTemplateDO.class), any())).thenAnswer(call -> {
            FreightTemplateDO patch = call.getArgument(0);
            assertEquals("全国包邮", patch.getName());
            assertEquals(YES, patch.getFreePost());
            LambdaUpdateWrapper<FreightTemplateDO> wrapper = call.getArgument(1);
            assertTrue(wrapper.getSqlSet().contains("free_post_condition="));
            assertTrue(wrapper.getSqlSet().contains("region_spec="));
            assertTrue(wrapper.getSqlSet().contains("pricing_manner="));
            wrapper.getSqlSegment();
            assertTrue(wrapper.getParamNameValuePairs().containsValue(81L));
            assertTrue(wrapper.getParamNameValuePairs().containsValue(999L));
            return 1;
        });
        assertEquals(81L, service.localId(spu));
        verify(dao).update(any(FreightTemplateDO.class), any());
        verify(dao, never()).insert(any(FreightTemplateDO.class));
    }

    @Test
    void incompleteRepeatImportPreservesPreviousRules() {
        when(dao.findPlatformTemplate(999L, false)).thenReturn(existing());
        ApiSpuVO spu = source();
        spu.getFreightTemplate().setRegionSpec(null);
        assertThrows(BusinessException.class, () -> service.localId(spu));
        verify(dao, never()).update(any(FreightTemplateDO.class), any());
    }

    @Test
    void reconcileUsesAnotherRelatedProductAndUpdatesSharedTemplateOnce() {
        when(dao.selectList(any())).thenReturn(List.of(existing()));
        when(spus.selectList(any())).thenReturn(List.of(product("11"), product("12"), product("13"),
                product("14"), product("15")));
        when(gateway.getSpuDetail(11L)).thenThrow(new IllegalStateException("timeout"));
        when(gateway.getSpuDetail(12L)).thenReturn(detail(12L, false, 999L));
        when(gateway.getSpuDetail(13L)).thenReturn(detail(13L, true, 1000L));
        when(gateway.getSpuDetail(14L)).thenReturn(detail(14L, true, 999L));
        when(dao.update(any(FreightTemplateDO.class), any())).thenReturn(1);
        service.reconcile();
        verify(gateway).getSpuDetail(14L);
        verify(gateway, never()).getSpuDetail(15L);
        verify(dao).update(argThat(row -> row.getRegionSpec().getFirst().getFirstAmount().getCent() == 800L), any());
        verify(dao, never()).insert(any(FreightTemplateDO.class));
    }

    @Test
    void reconcileSkipsUnavailableUnrelatedAndReboundProducts() {
        when(dao.selectList(any())).thenReturn(List.of(existing()));
        when(spus.selectList(any())).thenReturn(List.of(product("11"), product("12"), product("13"), product("14")));
        when(gateway.getSpuDetail(12L)).thenReturn(detail(12L, false, 999L));
        when(gateway.getSpuDetail(13L)).thenReturn(detail(13L, true, 1000L));
        when(gateway.getSpuDetail(14L)).thenReturn(detail(15L, true, 999L));
        service.reconcile();
        verify(dao, never()).update(any(FreightTemplateDO.class), any());
        verify(dao, never()).insert(any(FreightTemplateDO.class));
    }

    private SpuDO product(String outId) {
        SpuDO row = new SpuDO();
        row.setFreightTemplateId(81L);
        row.setOutSpuId(outId);
        return row;
    }

    private ApiSpuDetailVO detail(Long id, boolean chosen, Long sourceId) {
        ApiSpuDetailVO detail = new ApiSpuDetailVO();
        detail.setChoose(chosen);
        ApiSpuVO spu = source();
        spu.setId(id);
        spu.setFreightTemplateId(sourceId);
        detail.setSpu(spu);
        return detail;
    }

    private FreightTemplateDO existing() {
        FreightTemplateDO row = new FreightTemplateDO();
        row.setPlatformTemplateId(999L);
        row.setId(81L);
        return row;
    }

    private ApiSpuVO source() {
        ApiSpuVO spu = new ApiSpuVO();
        spu.setFreightTemplateId(999L);
        FreightTemplateInfo info = new FreightTemplateInfo();
        info.setName("华东");
        info.setFreePost(NO);
        info.setIsGroupCalculate(YES);
        info.setIsDefault(YES);
        info.setPricingManner(ExpressEnum.PriceType.WEIGHT);
        info.setIsFreePostCondition(YES);
        FreePostConditionVO condition = new FreePostConditionVO();
        condition.setType(ExpressEnum.FreePostType.NUMBER);
        condition.setValue(5);
        info.setFreePostCondition(condition);
        RegionVO rule = new RegionVO();
        rule.setProvince(List.of(310000));
        rule.setType(ExpressEnum.RegionType.ONLY);
        rule.setFirstPiece(BigDecimal.ONE);
        rule.setFirstAmount(Money.of(800L));
        rule.setSecondPiece(BigDecimal.TWO);
        rule.setSecondAmount(Money.of(300L));
        info.setRegionSpec(List.of(rule));
        spu.setFreightTemplate(info);
        return spu;
    }
}
