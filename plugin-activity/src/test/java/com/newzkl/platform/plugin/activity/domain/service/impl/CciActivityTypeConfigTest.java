package com.newzkl.platform.plugin.activity.domain.service.impl;

import com.newzkl.platform.base.biz.market.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciActivityGoodsRepository;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciActivityRepository;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciDividendAlgorithmDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciGenerationRateDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciOnlineStoreActivityConfigDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciPartnerActivityConfigDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciRefundFlags;
import com.newzkl.platform.plugin.activity.model.req.CciActivitySaveReq;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CCI 活动类型配置保存与编辑约束
 *
 * @author noah
 */
@DisplayName("CCI 活动类型配置")
@ExtendWith(MockitoExtension.class)
class CciActivityTypeConfigTest {

    @Mock
    private CciActivityRepository cciActivityRepository;

    @Mock
    private CciActivityGoodsRepository cciActivityGoodsRepository;

    @Mock
    private GoodsApi goodsApi;

    @Mock
    private DictApi dictApi;

    @InjectMocks
    private CciActivityDomainImpl domain;

    @Test
    @DisplayName("合伙人活动保存成功并回显配置")
    void create_partner_success() {
        when(cciActivityRepository.create(any(CciActivityDTO.class))).thenReturn(11L);

        Long id = domain.create(partnerReq());

        assertEquals(11L, id);
        CciActivityDTO saved = captureCreated();
        assertEquals(CciActivityEnum.Type.PARTNER, saved.getType());
        assertEquals(2000000L, saved.getPartnerConfig().getThresholdAmount().getCent());
        assertEquals(2, saved.getPartnerConfig().getCciRates().size());
        assertEquals(1, saved.getPartnerConfig().getCommissionRates().size());
        assertNotNull(saved.getPartnerConfig().getDividendAlgorithm());
        assertNull(saved.getOnlineStoreConfig());
        assertNull(saved.getAwards());
    }

    @Test
    @DisplayName("合伙人配置缺失拒绝")
    void create_partner_missingConfig_throws() {
        CciActivitySaveReq req = baseReq(CciActivityEnum.Type.PARTNER);
        assertThrows(BusinessException.class, () -> domain.create(req));
    }

    @Test
    @DisplayName("合伙人 CCI 代际重复或越界拒绝")
    void create_partner_cciGenerationInvalid_throws() {
        CciActivitySaveReq req = partnerReq();
        req.getPartnerConfig().setCciRates(List.of(rate(0, "20"), rate(0, "5")));
        assertThrows(BusinessException.class, () -> domain.create(req));

        req.getPartnerConfig().setCciRates(List.of(rate(5, "20")));
        assertThrows(BusinessException.class, () -> domain.create(req));
    }

    @Test
    @DisplayName("合伙人分佣代际必须为 1-4")
    void create_partner_commissionGenerationInvalid_throws() {
        CciActivitySaveReq req = partnerReq();
        req.getPartnerConfig().setCommissionRates(List.of(rate(0, "10")));
        assertThrows(BusinessException.class, () -> domain.create(req));
    }

    @Test
    @DisplayName("合伙人比例越界拒绝")
    void create_partner_rateOutOfRange_throws() {
        CciActivitySaveReq req = partnerReq();
        req.getPartnerConfig().getCciRates().get(0).setRate(new BigDecimal("101"));
        assertThrows(BusinessException.class, () -> domain.create(req));

        CciActivitySaveReq dividendInvalid = partnerReq();
        dividendInvalid.getPartnerConfig().setDividendRate(new BigDecimal("-1"));
        assertThrows(BusinessException.class, () -> domain.create(dividendInvalid));
    }

    @Test
    @DisplayName("合伙人活动携带线上门店配置拒绝")
    void create_partner_withStoreConfig_throws() {
        CciActivitySaveReq req = partnerReq();
        req.setOnlineStoreConfig(storeConfig());
        assertThrows(BusinessException.class, () -> domain.create(req));
    }

    @Test
    @DisplayName("门槛金额必须大于 0")
    void create_partner_thresholdNotPositive_throws() {
        CciActivitySaveReq req = partnerReq();
        req.getPartnerConfig().setThresholdAmount(Money.of("0"));
        assertThrows(BusinessException.class, () -> domain.create(req));
    }

    @Test
    @DisplayName("线上门店活动保存成功并回显配置")
    void create_onlineStore_success() {
        when(cciActivityRepository.create(any(CciActivityDTO.class))).thenReturn(21L);

        Long id = domain.create(storeReq());

        assertEquals(21L, id);
        CciActivityDTO saved = captureCreated();
        assertEquals(CciActivityEnum.Type.ONLINE_STORE, saved.getType());
        assertEquals(2, saved.getOnlineStoreConfig().getCciRates().size());
        assertEquals(1, saved.getOnlineStoreConfig().getCommissionRates().size());
        assertNull(saved.getPartnerConfig());
        assertNull(saved.getAwards());
    }

    @Test
    @DisplayName("线上门店配置缺失拒绝")
    void create_onlineStore_missingConfig_throws() {
        CciActivitySaveReq req = baseReq(CciActivityEnum.Type.ONLINE_STORE);
        assertThrows(BusinessException.class, () -> domain.create(req));
    }

    @Test
    @DisplayName("线上门店 CCI 代际冲突拒绝")
    void create_onlineStore_cciGenerationInvalid_throws() {
        CciActivitySaveReq req = storeReq();
        req.getOnlineStoreConfig().setCciRates(List.of(rate(1, "20"), rate(1, "5")));
        assertThrows(BusinessException.class, () -> domain.create(req));
    }

    @Test
    @DisplayName("线上门店携带合伙人配置拒绝")
    void create_onlineStore_withPartnerConfig_throws() {
        CciActivitySaveReq req = storeReq();
        req.setPartnerConfig(partnerConfig());
        assertThrows(BusinessException.class, () -> domain.create(req));
    }

    @Test
    @DisplayName("分销活动仍要求 5 行奖励且不接受新类型配置")
    void create_distribution_awardRulesUnchanged() {
        CciActivitySaveReq req = distributionReq();
        req.setPartnerConfig(partnerConfig());
        assertThrows(BusinessException.class, () -> domain.create(req));

        CciActivitySaveReq missingAwards = distributionReq();
        missingAwards.setAwards(null);
        assertThrows(BusinessException.class, () -> domain.create(missingAwards));

        CciActivitySaveReq onlyFour = distributionReq();
        onlyFour.setAwards(List.of(award(0), award(1), award(2), award(3)));
        assertThrows(BusinessException.class, () -> domain.create(onlyFour));
    }

    @Test
    @DisplayName("分销活动 5 行奖励保存成功且组装奖励")
    void create_distribution_success() {
        when(cciActivityRepository.create(any(CciActivityDTO.class))).thenReturn(31L);

        domain.create(distributionReq());

        CciActivityDTO saved = captureCreated();
        assertEquals(CciActivityEnum.Type.DISTRIBUTION, saved.getType());
        assertEquals(5, saved.getAwards().size());
        assertNull(saved.getPartnerConfig());
        assertNull(saved.getOnlineStoreConfig());
    }

    @Test
    @DisplayName("编辑活动类型不可修改")
    void update_changeType_rejected() {
        CciActivityDTO exist = new CciActivityDTO();
        exist.setId(1L);
        exist.setType(CciActivityEnum.Type.PARTNER);
        exist.setState(CciActivityEnum.State.NOT_START);
        when(cciActivityRepository.detail(1L)).thenReturn(exist);
        CciActivitySaveReq req = storeReq();
        req.setId(1L);

        assertThrows(BusinessException.class, () -> domain.update(req));
        verify(cciActivityRepository, never()).update(any());
    }

    @Test
    @DisplayName("历史活动类型为空按分销活动处理")
    void update_legacyNullType_treatedAsDistribution() {
        CciActivityDTO exist = new CciActivityDTO();
        exist.setId(1L);
        exist.setState(CciActivityEnum.State.NOT_START);
        when(cciActivityRepository.detail(1L)).thenReturn(exist);
        CciActivitySaveReq req = distributionReq();
        req.setId(1L);

        domain.update(req);

        ArgumentCaptor<CciActivityDTO> captor = ArgumentCaptor.forClass(CciActivityDTO.class);
        verify(cciActivityRepository).update(captor.capture());
        assertEquals(CciActivityEnum.Type.DISTRIBUTION, captor.getValue().getType());
    }

    private CciActivityDTO captureCreated() {
        ArgumentCaptor<CciActivityDTO> captor = ArgumentCaptor.forClass(CciActivityDTO.class);
        verify(cciActivityRepository).create(captor.capture());
        return captor.getValue();
    }

    private CciActivitySaveReq baseReq(CciActivityEnum.Type type) {
        CciActivitySaveReq req = new CciActivitySaveReq();
        req.setType(type);
        req.setName("测试活动");
        req.setStartTime(LocalDateTime.of(2026, 12, 1, 0, 0));
        req.setEndTime(LocalDateTime.of(2026, 12, 31, 23, 59));
        req.setSettleNode(CciActivityEnum.SettleNode.PAY_FINISH);
        req.setRefundFlags(new CciRefundFlags());
        return req;
    }

    private CciActivitySaveReq partnerReq() {
        CciActivitySaveReq req = baseReq(CciActivityEnum.Type.PARTNER);
        req.setPartnerConfig(partnerConfig());
        return req;
    }

    private CciPartnerActivityConfigDTO partnerConfig() {
        CciPartnerActivityConfigDTO config = new CciPartnerActivityConfigDTO();
        config.setThresholdAmount(Money.of("20000"));
        config.setCciRates(List.of(rate(0, "20"), rate(1, "5")));
        config.setCommissionRates(List.of(rate(1, "10")));
        config.setDividendRate(new BigDecimal("5"));
        config.setDividendAlgorithm(new CciDividendAlgorithmDTO());
        return config;
    }

    private CciActivitySaveReq storeReq() {
        CciActivitySaveReq req = baseReq(CciActivityEnum.Type.ONLINE_STORE);
        req.setOnlineStoreConfig(storeConfig());
        return req;
    }

    private CciOnlineStoreActivityConfigDTO storeConfig() {
        CciOnlineStoreActivityConfigDTO config = new CciOnlineStoreActivityConfigDTO();
        config.setThresholdAmount(Money.of("20000"));
        config.setCciRates(List.of(rate(0, "20"), rate(1, "5")));
        config.setCommissionRates(List.of(rate(1, "10")));
        config.setDividendRate(new BigDecimal("5"));
        return config;
    }

    private CciActivitySaveReq distributionReq() {
        CciActivitySaveReq req = baseReq(CciActivityEnum.Type.DISTRIBUTION);
        req.setAwards(List.of(award(0), award(1), award(2), award(3), award(4)));
        return req;
    }

    private CciActivitySaveReq.AwardItem award(int generation) {
        CciActivitySaveReq.AwardItem item = new CciActivitySaveReq.AwardItem();
        item.setGeneration(generation);
        item.setCommissionRate(BigDecimal.TEN);
        return item;
    }

    private CciGenerationRateDTO rate(int generation, String value) {
        CciGenerationRateDTO rate = new CciGenerationRateDTO();
        rate.setGeneration(generation);
        rate.setRate(new BigDecimal(value));
        return rate;
    }
}
