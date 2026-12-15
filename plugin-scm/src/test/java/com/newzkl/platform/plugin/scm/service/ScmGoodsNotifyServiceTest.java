package com.newzkl.platform.plugin.scm.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.service.ThirdPartyGoodsDomain;
import com.newzkl.platform.base.biz.goods.domain.spi.ThirdPartyGoodsRecordProcessor;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.base.common.ddd.facade.ThirdPartyGoodsResult;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PalletGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.plugin.openapi.platform.model.SpuPageReq;
import com.newzkl.platform.plugin.scm.gateway.PlatformGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static com.newzkl.platform.base.common.ddd.model.enums.goods.PalletGoodsEnum.OutState.OFF_SHELF;
import static com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum.LE_TAI;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScmGoodsNotifyServiceTest {

    private static final String EDIT = "{\"spuId\":42}";
    private static final String DOWN = "{\"spuIdList\":[42],\"newState\":3}";

    @Mock private SpuRepository repository;
    @Mock private ThirdPartyGoodsRecordProcessor processor;
    @Mock private ThirdPartyGoodsDomain domain;
    @Mock private PlatformGateway gateway;
    @Mock private ThirdPartyGoodsResult result;
    @InjectMocks private ScmGoodsNotifyService service;

    @BeforeEach
    void selected() {
        when(repository.spuId(SpuEnum.ChannelType.OUT, "42", LE_TAI)).thenReturn(123L);
    }

    @Test
    void duplicateOldDownEventsRefreshCurrentSaleableSnapshotWithoutForcingDown() {
        when(processor.sync(LE_TAI, "42", DOWN)).thenReturn(result);
        when(result.getOutSpuId()).thenReturn("42");
        SpuDTO current = new SpuDTO();
        current.setOutState(PalletGoodsEnum.OutState.ON_SHELF);
        when(repository.detail(123L)).thenReturn(current);
        assertTrue(service.handleOne("42", DOWN));
        assertTrue(service.handleOne("42", DOWN));
        verify(processor, times(2)).sync(LE_TAI, "42", DOWN);
        verifyNoInteractions(domain, gateway);
    }

    @Test
    void offShelfSnapshotCascadesDownEvenForEdit() {
        when(processor.sync(LE_TAI, "42", EDIT)).thenReturn(result);
        when(result.getOutSpuId()).thenReturn("42");
        SpuDTO current = new SpuDTO();
        current.setOutState(OFF_SHELF);
        when(repository.detail(123L)).thenReturn(current);
        when(domain.syncSpuOutState("42", OFF_SHELF, LE_TAI)).thenReturn(123L);
        assertTrue(service.handleOne("42", EDIT));
        verify(domain).syncSpuOutState("42", OFF_SHELF, LE_TAI);
    }

    @Test
    void authorizationLossRequiresSuccessfulEmptyPageForTheOriginalIdAndSuccessfulDown() {
        when(processor.sync(LE_TAI, "42", EDIT)).thenThrow(new BusinessException(SpuErrorCode.THIRD_PARTY_DATA_UNAVAILABLE));
        when(gateway.getSupplierSpuPage(any())).thenReturn(new Page<>());
        when(domain.syncSpuOutState("42", OFF_SHELF, LE_TAI)).thenReturn(null, 123L);
        assertFalse(service.handleOne("42", EDIT));
        assertTrue(service.handleOne("42", EDIT));
        ArgumentCaptor<SpuPageReq> request = ArgumentCaptor.forClass(SpuPageReq.class);
        verify(gateway, times(2)).getSupplierSpuPage(request.capture());
        assertEquals(List.of(42L), request.getValue().getSpuIdList());
    }

    @Test
    void timeoutOrIncompleteSnapshotIsRetryableEvenForDownNotification() {
        when(processor.sync(LE_TAI, "42", DOWN)).thenThrow(new BusinessException(SpuErrorCode.THIRD_PARTY_DATA_UNAVAILABLE));
        Page<ApiSpuDetailVO> incomplete = new Page<>(1, 10, 1);
        Page<ApiSpuDetailVO> visible = new Page<>();
        visible.setRecords(List.of(new ApiSpuDetailVO()));
        when(gateway.getSupplierSpuPage(any())).thenReturn(null).thenReturn(incomplete).thenReturn(visible);
        assertFalse(service.handleOne("42", DOWN));
        assertFalse(service.handleOne("42", DOWN));
        assertFalse(service.handleOne("42", DOWN));
        verifyNoInteractions(domain);
    }

    @Test
    void missingStrategyIsNotAnOffShelfSignal() {
        when(processor.sync(LE_TAI, "42", EDIT)).thenThrow(new BusinessException(SpuErrorCode.THIRD_PARTY_REFRESH_UNAVAILABLE));
        assertThrows(BusinessException.class, () -> service.handleOne("42", EDIT));
        verifyNoInteractions(domain, gateway);
    }

    @Test
    void rejectsMissingOrMismatchedSyncResultAndMissingLocalDetail() {
        when(processor.sync(LE_TAI, "42", EDIT)).thenReturn(null, result, result);
        when(result.getOutSpuId()).thenReturn("43", "42");
        assertFalse(service.handleOne("42", EDIT));
        assertFalse(service.handleOne("42", EDIT));
        assertFalse(service.handleOne("42", EDIT));
        verify(repository).detail(123L);
        verifyNoInteractions(domain, gateway);
    }
}
