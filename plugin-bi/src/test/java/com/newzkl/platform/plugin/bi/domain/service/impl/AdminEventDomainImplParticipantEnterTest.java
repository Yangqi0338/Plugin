package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.ParticipantTypeDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.enums.BiParticipantType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("数字底座主体接入事件写入")
class AdminEventDomainImplParticipantEnterTest {

    private static final Long PARTICIPANT_ID = 456L;
    private static final LocalDateTime OCCURRED_AT = LocalDateTime.of(2026, 12, 10, 9, 0);

    @Mock
    private BiEventWriteDomain eventWriteDomain;

    private AdminEventDomainImpl domain;

    @BeforeEach
    void setUp() {
        domain = new AdminEventDomainImpl(eventWriteDomain);
    }

    @Test
    @DisplayName("供应商主体写 SUPPLIER_ENTER, participantType 落宽表维度列")
    void onParticipantEnterMapsSupplier() {
        when(eventWriteDomain.write(any(), any(), any(), any(), any(), any(), any())).thenReturn(true);

        domain.onParticipantEnter(BiParticipantType.SUPPLIER, PARTICIPANT_ID, OCCURRED_AT, "evt-1");

        ParticipantTypeDO row = captureRow();
        assertEquals(BiParticipantType.SUPPLIER.getCode(), row.getParticipantType());
        assertEquals(1, row.getParticipantCount());
        assertEquals("evt-1", captureEventId());
        assertEquals(BiEventType.SUPPLIER_ENTER, captureType());
    }

    @Test
    @DisplayName("门店主体写 STORE_ENTER, 中台与 MMT 账号写 PARTICIPANT_ENTER")
    void onParticipantEnterMapsStoreAndAccount() {
        when(eventWriteDomain.write(any(), any(), any(), any(), any(), any(), any())).thenReturn(true);

        domain.onParticipantEnter(BiParticipantType.STORE, PARTICIPANT_ID, OCCURRED_AT, "evt-2");
        domain.onParticipantEnter(BiParticipantType.ADMIN_ACCOUNT, PARTICIPANT_ID, OCCURRED_AT, "evt-3");
        domain.onParticipantEnter(BiParticipantType.MMT_ACCOUNT, PARTICIPANT_ID, OCCURRED_AT, "evt-4");

        ArgumentCaptor<BiEventType> typeCaptor = ArgumentCaptor.forClass(BiEventType.class);
        verify(eventWriteDomain, times(3)).write(any(), any(), any(), any(), typeCaptor.capture(), any(), any());
        assertEquals(List.of(BiEventType.STORE_ENTER, BiEventType.PARTICIPANT_ENTER,
                BiEventType.PARTICIPANT_ENTER), typeCaptor.getAllValues());
    }

    @Test
    @DisplayName("缺主体类型或主体主键跳过写宽表")
    void onParticipantEnterSkipsInvalidInput() {
        domain.onParticipantEnter(null, PARTICIPANT_ID, OCCURRED_AT, "evt-5");
        domain.onParticipantEnter(BiParticipantType.SUPPLIER, null, OCCURRED_AT, "evt-6");

        verify(eventWriteDomain, never()).write(any(), any(), any(), any(), any(), any(), any());
    }

    private BIBaseDO writeRow() {
        ArgumentCaptor<BIBaseDO> rowCaptor = ArgumentCaptor.forClass(BIBaseDO.class);
        verify(eventWriteDomain).write(rowCaptor.capture(), eq(AccountEnum.Client.ADMIN), eq(PARTICIPANT_ID),
                eq(PARTICIPANT_ID), any(), eq(OCCURRED_AT), any());
        return rowCaptor.getValue();
    }

    private ParticipantTypeDO captureRow() {
        return (ParticipantTypeDO) writeRow();
    }

    private BiEventType captureType() {
        ArgumentCaptor<BiEventType> typeCaptor = ArgumentCaptor.forClass(BiEventType.class);
        verify(eventWriteDomain).write(any(), any(), any(), any(), typeCaptor.capture(), any(), any());
        return typeCaptor.getValue();
    }

    private String captureEventId() {
        ArgumentCaptor<String> eventIdCaptor = ArgumentCaptor.forClass(String.class);
        verify(eventWriteDomain).write(any(), any(), any(), any(), any(), any(), eventIdCaptor.capture());
        return eventIdCaptor.getValue();
    }
}
