package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketStoreApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketRightsGrantRepository;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRightsGrantDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 统一身份端测试
 *
 * <p>合伙人身份以台账为准, 数字门店权限以门店域为准; 台账按账号×权益类型唯一, 行数即去重人数</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("统一身份端")
class AppMarketIdentityDomainTest {

    /** 账号ID */
    private static final Long ACCOUNT_ID = 1001L;
    /** 来源应用ID */
    private static final Long APP_ID = 88L;
    /** 订单ID */
    private static final Long ORDER_ID = 7001L;
    /** 获权截止时间 */
    private static final LocalDateTime CUTOFF = LocalDateTime.of(2026, 12, 1, 0, 0);

    @Mock
    private AppMarketRightsGrantRepository appMarketRightsGrantRepository;
    @Mock
    private AppMarketStoreApi appMarketStoreApi;

    @InjectMocks
    private AppMarketIdentityDomainImpl appMarketIdentityDomain;

    @Test
    @DisplayName("合伙人身份按台账判定")
    void has_partnerByLedger() {
        when(appMarketRightsGrantRepository.exists(ACCOUNT_ID, AppMarketEnum.RightsType.PARTNER_IDENTITY))
                .thenReturn(true);

        assertTrue(appMarketIdentityDomain.has(ACCOUNT_ID, AppMarketEnum.RightsType.PARTNER_IDENTITY));

        when(appMarketRightsGrantRepository.exists(ACCOUNT_ID, AppMarketEnum.RightsType.PARTNER_IDENTITY))
                .thenReturn(false);
        assertFalse(appMarketIdentityDomain.has(ACCOUNT_ID, AppMarketEnum.RightsType.PARTNER_IDENTITY));
    }

    @Test
    @DisplayName("合伙人名单按台账截止时间列出")
    void holderAccounts_partnerByLedgerBeforeCutoff() {
        when(appMarketRightsGrantRepository.listAccountIds(AppMarketEnum.RightsType.PARTNER_IDENTITY, CUTOFF))
                .thenReturn(List.of(ACCOUNT_ID));

        assertEquals(List.of(ACCOUNT_ID),
                appMarketIdentityDomain.holderAccounts(AppMarketEnum.RightsType.PARTNER_IDENTITY, CUTOFF));
        verify(appMarketRightsGrantRepository)
                .listAccountIds(AppMarketEnum.RightsType.PARTNER_IDENTITY, CUTOFF);
    }

    @Test
    @DisplayName("数字门店权限不可枚举: 返回空列表")
    void holderAccounts_digitalStoreEmpty() {
        assertTrue(appMarketIdentityDomain.holderAccounts(
                AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION, CUTOFF).isEmpty());
        verify(appMarketRightsGrantRepository, never())
                .listAccountIds(AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION, CUTOFF);
    }

    @Test
    @DisplayName("店主身份按门店判定, 不读取台账")
    void has_digitalStoreByStoreDomain() {
        when(appMarketStoreApi.storeExists(ACCOUNT_ID)).thenReturn(true);

        assertTrue(appMarketIdentityDomain.has(ACCOUNT_ID, AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION));

        when(appMarketStoreApi.storeExists(ACCOUNT_ID)).thenReturn(false);
        assertFalse(appMarketIdentityDomain.has(ACCOUNT_ID, AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION));
    }

    @Test
    @DisplayName("历史人数按台账去重统计")
    void holderCount_byLedger() {
        when(appMarketRightsGrantRepository.countAccounts(AppMarketEnum.RightsType.PARTNER_IDENTITY)).thenReturn(5L);

        assertEquals(5L, appMarketIdentityDomain.holderCount(AppMarketEnum.RightsType.PARTNER_IDENTITY));
    }

    @Test
    @DisplayName("首次授予写台账并记录来源")
    void grant_firstTime() {
        when(appMarketRightsGrantRepository.exists(ACCOUNT_ID, AppMarketEnum.RightsType.PARTNER_IDENTITY))
                .thenReturn(false);

        boolean granted = appMarketIdentityDomain.grant(grant());

        assertTrue(granted);
        ArgumentCaptor<AppMarketRightsGrantDTO> captor = ArgumentCaptor.forClass(AppMarketRightsGrantDTO.class);
        verify(appMarketRightsGrantRepository).save(captor.capture());
        AppMarketRightsGrantDTO saved = captor.getValue();
        assertEquals(ACCOUNT_ID, saved.getAccountId());
        assertEquals(AppMarketEnum.RightsType.PARTNER_IDENTITY, saved.getRightType());
        assertEquals(AppMarketEnum.AppType.PARTNER_ORDER, saved.getSourceAppType());
        assertEquals(APP_ID, saved.getSourceAppId());
        assertEquals(ORDER_ID, saved.getOrderId());
        assertEquals(AppMarketEnum.GrantSource.APP_RIGHTS, saved.getSource());
        assertNotNull(saved.getGrantTime());
    }

    @Test
    @DisplayName("台账已有不重复记录")
    void grant_exists_skips() {
        when(appMarketRightsGrantRepository.exists(ACCOUNT_ID, AppMarketEnum.RightsType.PARTNER_IDENTITY))
                .thenReturn(true);

        boolean granted = appMarketIdentityDomain.grant(grant());

        assertFalse(granted);
        verify(appMarketRightsGrantRepository, never()).save(any());
    }

    @Test
    @DisplayName("多身份并存: 不同权益类型各记一行")
    void grant_multipleRightTypes_coexist() {
        when(appMarketRightsGrantRepository.exists(any(), any())).thenReturn(false);
        AppMarketRightsGrantDTO partner = grant();
        AppMarketRightsGrantDTO store = grant();
        store.setRightType(AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION);

        assertTrue(appMarketIdentityDomain.grant(partner));
        assertTrue(appMarketIdentityDomain.grant(store));

        verify(appMarketRightsGrantRepository, times(2)).save(any());
    }

    @Test
    @DisplayName("分红条件映射权益类型")
    void dividendCondition_mapsRightsType() {
        assertEquals(AppMarketEnum.RightsType.PARTNER_IDENTITY,
                AppMarketEnum.DividendCondition.PARTNER.toRightsType());
        assertEquals(AppMarketEnum.RightsType.DIGITAL_STORE_PERMISSION,
                AppMarketEnum.DividendCondition.STORE_OWNER.toRightsType());
    }

    private AppMarketRightsGrantDTO grant() {
        AppMarketRightsGrantDTO grant = new AppMarketRightsGrantDTO();
        grant.setAccountId(ACCOUNT_ID);
        grant.setRightType(AppMarketEnum.RightsType.PARTNER_IDENTITY);
        grant.setSourceAppType(AppMarketEnum.AppType.PARTNER_ORDER);
        grant.setSourceAppId(APP_ID);
        grant.setOrderId(ORDER_ID);
        grant.setSource(AppMarketEnum.GrantSource.APP_RIGHTS);
        return grant;
    }
}
