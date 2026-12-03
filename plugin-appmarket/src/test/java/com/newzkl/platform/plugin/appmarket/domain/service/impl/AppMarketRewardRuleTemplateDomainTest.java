package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketRewardRuleTemplateRepository;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleTemplateConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleTemplateDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.CciRewardInstallment;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketRewardRuleTemplateQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 奖励发放规则模板领域服务测试
 *
 * @author noah
 */
@DisplayName("奖励发放规则模板")
@ExtendWith(MockitoExtension.class)
class AppMarketRewardRuleTemplateDomainTest {

    @Mock
    private AppMarketRewardRuleTemplateRepository appMarketRewardRuleTemplateRepository;

    @InjectMocks
    private AppMarketRewardRuleTemplateDomainImpl appMarketRewardRuleTemplateDomain;

    private CciRewardInstallment installment(Integer seq, Integer delayDays, String ratio) {
        CciRewardInstallment item = new CciRewardInstallment();
        item.setSeq(seq);
        item.setDelayDays(delayDays);
        item.setRatio(ratio == null ? null : new BigDecimal(ratio));
        return item;
    }

    private AppMarketRewardRuleTemplateConfig config(List<CciRewardInstallment> installments) {
        AppMarketRewardRuleTemplateConfig config = new AppMarketRewardRuleTemplateConfig();
        config.setCciRules(installments);
        return config;
    }

    private AppMarketRewardRuleTemplateConfig validConfig() {
        List<CciRewardInstallment> installments = new ArrayList<>();
        installments.add(installment(1, 0, "20"));
        installments.add(installment(2, 30, "20"));
        installments.add(installment(3, 30, "20"));
        installments.add(installment(4, 30, "20"));
        installments.add(installment(5, 30, "20"));
        return config(installments);
    }

    private AppMarketRewardRuleTemplateDTO savedTemplate() {
        ArgumentCaptor<AppMarketRewardRuleTemplateDTO> captor =
                ArgumentCaptor.forClass(AppMarketRewardRuleTemplateDTO.class);
        verify(appMarketRewardRuleTemplateRepository).save(captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("创建多个模板")
    void create_multipleTemplates_saves() {
        when(appMarketRewardRuleTemplateRepository.save(any())).thenReturn(1L, 2L);

        appMarketRewardRuleTemplateDomain.create("模板A", validConfig());
        appMarketRewardRuleTemplateDomain.create("模板B", validConfig());

        verify(appMarketRewardRuleTemplateRepository, times(2)).save(any());
    }

    @Test
    @DisplayName("创建模板: 名称去首尾空白")
    void create_trimsName() {
        when(appMarketRewardRuleTemplateRepository.save(any())).thenReturn(1L);

        appMarketRewardRuleTemplateDomain.create("  模板A  ", validConfig());

        assertEquals("模板A", savedTemplate().getName());
    }

    @Test
    @DisplayName("创建模板: 重名拒绝")
    void create_duplicateName_rejected() {
        AppMarketRewardRuleTemplateDTO existing = new AppMarketRewardRuleTemplateDTO();
        existing.setId(9L);
        existing.setName("模板A");
        when(appMarketRewardRuleTemplateRepository.getByName("模板A")).thenReturn(existing);

        assertThrows(BusinessException.class,
                () -> appMarketRewardRuleTemplateDomain.create("模板A", validConfig()));
        verify(appMarketRewardRuleTemplateRepository, never()).save(any());
    }

    @Test
    @DisplayName("创建模板: 名称为空拒绝")
    void create_blankName_rejected() {
        assertThrows(BusinessException.class,
                () -> appMarketRewardRuleTemplateDomain.create("   ", validConfig()));
        verifyNoInteractions(appMarketRewardRuleTemplateRepository);
    }

    @Test
    @DisplayName("创建模板: 超长名称不做长度校验")
    void create_longName_saves() {
        when(appMarketRewardRuleTemplateRepository.save(any())).thenReturn(1L);
        String name = "模".repeat(100);

        appMarketRewardRuleTemplateDomain.create(name, validConfig());

        assertEquals(name, savedTemplate().getName());
    }

    @Test
    @DisplayName("创建模板: 配置为空拒绝")
    void create_nullConfig_rejected() {
        assertThrows(BusinessException.class, () -> appMarketRewardRuleTemplateDomain.create("模板A", null));
        verifyNoInteractions(appMarketRewardRuleTemplateRepository);
    }

    @Test
    @DisplayName("创建模板: 规则为空拒绝")
    void create_emptyRules_rejected() {
        assertThrows(BusinessException.class,
                () -> appMarketRewardRuleTemplateDomain.create("模板A", config(null)));
        assertThrows(BusinessException.class,
                () -> appMarketRewardRuleTemplateDomain.create("模板A", config(new ArrayList<>())));
        verifyNoInteractions(appMarketRewardRuleTemplateRepository);
    }

    @Test
    @DisplayName("创建模板: 未知字段拒绝")
    void create_unknownField_rejected() {
        AppMarketRewardRuleTemplateConfig config = validConfig();
        config.putUnknownField("commissionRatio", 50);

        assertThrows(BusinessException.class,
                () -> appMarketRewardRuleTemplateDomain.create("模板A", config));
        verifyNoInteractions(appMarketRewardRuleTemplateRepository);
    }

    @Test
    @DisplayName("创建模板: 金豆比例未传时服务端默认写入 100")
    void create_jindouRatioDefaulted() {
        when(appMarketRewardRuleTemplateRepository.save(any())).thenReturn(1L);

        appMarketRewardRuleTemplateDomain.create("模板A", validConfig());

        BigDecimal jindouRatio = savedTemplate().getConfig().getJindouRatio();
        assertNotNull(jindouRatio);
        assertEquals(0, jindouRatio.compareTo(new BigDecimal("100")));
    }

    @Test
    @DisplayName("创建模板: 客户端金豆比例被服务端覆盖为 100")
    void create_jindouRatioOverridden() {
        when(appMarketRewardRuleTemplateRepository.save(any())).thenReturn(1L);
        AppMarketRewardRuleTemplateConfig config = validConfig();
        config.setJindouRatio(new BigDecimal("50"));

        appMarketRewardRuleTemplateDomain.create("模板A", config);

        BigDecimal jindouRatio = savedTemplate().getConfig().getJindouRatio();
        assertNotNull(jindouRatio);
        assertEquals(0, jindouRatio.compareTo(new BigDecimal("100")));
    }

    @Test
    @DisplayName("创建模板: 分笔项未知字段拒绝")
    void create_installmentUnknownField_rejected() {
        CciRewardInstallment item = installment(1, 0, "100");
        item.putUnknownField("awardName", "自返奖励");

        assertThrows(BusinessException.class,
                () -> appMarketRewardRuleTemplateDomain.create("模板A", config(List.of(item))));
        verifyNoInteractions(appMarketRewardRuleTemplateRepository);
    }

    @Test
    @DisplayName("创建模板: 五笔规则按 seq 升序保存且和值为 100")
    void create_fiveInstallments_sortedAndSaved() {
        when(appMarketRewardRuleTemplateRepository.save(any())).thenReturn(1L);
        List<CciRewardInstallment> shuffled = List.of(
                installment(3, 30, "20"),
                installment(1, 10, "20"),
                installment(5, 30, "20"),
                installment(2, 30, "20"),
                installment(4, 30, "20"));

        appMarketRewardRuleTemplateDomain.create("模板A", config(new ArrayList<>(shuffled)));

        List<CciRewardInstallment> saved = savedTemplate().getConfig().getCciRules();
        assertEquals(5, saved.size());
        for (int index = 0; index < saved.size(); index++) {
            assertEquals(index + 1, saved.get(index).getSeq());
        }
        assertEquals(0, saved.get(0).getDelayDays());
        BigDecimal sum = saved.stream()
                .map(CciRewardInstallment::getRatio)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertTrue(sum.compareTo(new BigDecimal("100")) == 0);
    }

    @Test
    @DisplayName("创建模板: 第一笔延迟归一为 0")
    void create_firstDelay_normalized() {
        when(appMarketRewardRuleTemplateRepository.save(any())).thenReturn(1L);
        AppMarketRewardRuleTemplateConfig config = config(List.of(
                installment(1, 10, "50"),
                installment(2, 30, "50")));

        appMarketRewardRuleTemplateDomain.create("模板A", config);

        List<CciRewardInstallment> saved = savedTemplate().getConfig().getCciRules();
        assertEquals(0, saved.get(0).getDelayDays());
        assertEquals(30, saved.get(1).getDelayDays());
    }

    @Test
    @DisplayName("创建模板: seq 缺失拒绝")
    void create_nullSeq_rejected() {
        AppMarketRewardRuleTemplateConfig config = config(List.of(
                installment(null, 0, "100")));

        assertThrows(BusinessException.class,
                () -> appMarketRewardRuleTemplateDomain.create("模板A", config));
        verifyNoInteractions(appMarketRewardRuleTemplateRepository);
    }

    @Test
    @DisplayName("创建模板: seq 重复拒绝")
    void create_duplicateSeq_rejected() {
        AppMarketRewardRuleTemplateConfig config = config(List.of(
                installment(1, 0, "50"),
                installment(1, 30, "50")));

        assertThrows(BusinessException.class,
                () -> appMarketRewardRuleTemplateDomain.create("模板A", config));
        verifyNoInteractions(appMarketRewardRuleTemplateRepository);
    }

    @Test
    @DisplayName("创建模板: seq 不从 1 连续拒绝")
    void create_seqNotContinuous_rejected() {
        AppMarketRewardRuleTemplateConfig config = config(List.of(
                installment(1, 0, "50"),
                installment(3, 30, "50")));

        assertThrows(BusinessException.class,
                () -> appMarketRewardRuleTemplateDomain.create("模板A", config));
        verifyNoInteractions(appMarketRewardRuleTemplateRepository);
    }

    @Test
    @DisplayName("创建模板: 比例之和不为 100 拒绝")
    void create_sumNotHundred_rejected() {
        AppMarketRewardRuleTemplateConfig below = config(List.of(
                installment(1, 0, "49.99"),
                installment(2, 30, "50")));
        AppMarketRewardRuleTemplateConfig above = config(List.of(
                installment(1, 0, "50.01"),
                installment(2, 30, "50")));

        assertThrows(BusinessException.class,
                () -> appMarketRewardRuleTemplateDomain.create("模板A", below));
        assertThrows(BusinessException.class,
                () -> appMarketRewardRuleTemplateDomain.create("模板A", above));
        verifyNoInteractions(appMarketRewardRuleTemplateRepository);
    }

    @Test
    @DisplayName("创建模板: 单笔比例越界拒绝")
    void create_ratioOutOfRange_rejected() {
        AppMarketRewardRuleTemplateConfig zero = config(List.of(
                installment(1, 0, "0"),
                installment(2, 30, "100")));
        AppMarketRewardRuleTemplateConfig negative = config(List.of(
                installment(1, 0, "-10"),
                installment(2, 30, "110")));
        AppMarketRewardRuleTemplateConfig above = config(List.of(
                installment(1, 0, "100.5"),
                installment(2, 30, "-0.5")));

        assertThrows(BusinessException.class,
                () -> appMarketRewardRuleTemplateDomain.create("模板A", zero));
        assertThrows(BusinessException.class,
                () -> appMarketRewardRuleTemplateDomain.create("模板A", negative));
        assertThrows(BusinessException.class,
                () -> appMarketRewardRuleTemplateDomain.create("模板A", above));
        verifyNoInteractions(appMarketRewardRuleTemplateRepository);
    }

    @Test
    @DisplayName("创建模板: 比例小数位超过两位拒绝")
    void create_ratioScaleExceeded_rejected() {
        AppMarketRewardRuleTemplateConfig config = config(List.of(
                installment(1, 0, "33.333"),
                installment(2, 30, "33.333"),
                installment(3, 30, "33.334")));

        assertThrows(BusinessException.class,
                () -> appMarketRewardRuleTemplateDomain.create("模板A", config));
        verifyNoInteractions(appMarketRewardRuleTemplateRepository);
    }

    @Test
    @DisplayName("创建模板: 50 笔规则可保存")
    void create_manyInstallments_saves() {
        when(appMarketRewardRuleTemplateRepository.save(any())).thenReturn(1L);
        List<CciRewardInstallment> installments = new ArrayList<>();
        for (int seq = 1; seq <= 50; seq++) {
            installments.add(installment(seq, seq == 1 ? 0 : 30, "2"));
        }

        appMarketRewardRuleTemplateDomain.create("模板A", config(installments));

        assertEquals(50, savedTemplate().getConfig().getCciRules().size());
    }

    @Test
    @DisplayName("创建模板: 校验失败不写入仓储")
    void create_invalid_notPersisted() {
        assertThrows(BusinessException.class,
                () -> appMarketRewardRuleTemplateDomain.create("模板A", config(List.of(
                        installment(1, 0, "99")))));
        verify(appMarketRewardRuleTemplateRepository, never()).save(any());
    }

    @Test
    @DisplayName("更新模板: 整体替换名称与规则")
    void update_replacesWholeConfig() {
        AppMarketRewardRuleTemplateDTO existing = new AppMarketRewardRuleTemplateDTO();
        existing.setId(5L);
        existing.setName("旧模板");
        existing.setConfig(validConfig());
        when(appMarketRewardRuleTemplateRepository.get(5L)).thenReturn(existing);

        AppMarketRewardRuleTemplateConfig replacement = config(List.of(
                installment(1, 0, "100")));
        appMarketRewardRuleTemplateDomain.update(5L, "新模板", replacement);

        ArgumentCaptor<AppMarketRewardRuleTemplateDTO> captor =
                ArgumentCaptor.forClass(AppMarketRewardRuleTemplateDTO.class);
        verify(appMarketRewardRuleTemplateRepository).update(captor.capture());
        assertEquals("新模板", captor.getValue().getName());
        assertEquals(1, captor.getValue().getConfig().getCciRules().size());
        assertEquals(1, captor.getValue().getConfig().getCciRules().get(0).getSeq());
    }

    @Test
    @DisplayName("更新模板: 模板不存在拒绝")
    void update_notFound_rejected() {
        when(appMarketRewardRuleTemplateRepository.get(5L)).thenReturn(null);

        assertThrows(BusinessException.class,
                () -> appMarketRewardRuleTemplateDomain.update(5L, "模板A", validConfig()));
        verify(appMarketRewardRuleTemplateRepository, never()).update(any());
    }

    @Test
    @DisplayName("更新模板: 与其他模板重名拒绝")
    void update_duplicateName_rejected() {
        AppMarketRewardRuleTemplateDTO existing = new AppMarketRewardRuleTemplateDTO();
        existing.setId(5L);
        existing.setName("模板A");
        when(appMarketRewardRuleTemplateRepository.get(5L)).thenReturn(existing);
        AppMarketRewardRuleTemplateDTO other = new AppMarketRewardRuleTemplateDTO();
        other.setId(6L);
        other.setName("模板B");
        when(appMarketRewardRuleTemplateRepository.getByName("模板B")).thenReturn(other);

        assertThrows(BusinessException.class,
                () -> appMarketRewardRuleTemplateDomain.update(5L, "模板B", validConfig()));
        verify(appMarketRewardRuleTemplateRepository, never()).update(any());
    }

    @Test
    @DisplayName("更新模板: 沿用自身名称允许")
    void update_sameName_allowed() {
        AppMarketRewardRuleTemplateDTO existing = new AppMarketRewardRuleTemplateDTO();
        existing.setId(5L);
        existing.setName("模板A");
        when(appMarketRewardRuleTemplateRepository.get(5L)).thenReturn(existing);
        when(appMarketRewardRuleTemplateRepository.getByName("模板A")).thenReturn(existing);

        appMarketRewardRuleTemplateDomain.update(5L, "模板A", validConfig());

        verify(appMarketRewardRuleTemplateRepository).update(any());
    }

    @Test
    @DisplayName("删除模板: 模板不存在拒绝")
    void delete_notFound_rejected() {
        when(appMarketRewardRuleTemplateRepository.get(5L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> appMarketRewardRuleTemplateDomain.delete(5L));
        verify(appMarketRewardRuleTemplateRepository, never()).delete(5L);
    }

    @Test
    @DisplayName("删除模板: 逻辑删除")
    void delete_logically() {
        AppMarketRewardRuleTemplateDTO existing = new AppMarketRewardRuleTemplateDTO();
        existing.setId(5L);
        when(appMarketRewardRuleTemplateRepository.get(5L)).thenReturn(existing);

        appMarketRewardRuleTemplateDomain.delete(5L);

        verify(appMarketRewardRuleTemplateRepository).delete(5L);
    }

    @Test
    @DisplayName("删除后可同名重建")
    void delete_thenRecreateWithSameName() {
        AppMarketRewardRuleTemplateDTO existing = new AppMarketRewardRuleTemplateDTO();
        existing.setId(5L);
        existing.setName("模板A");
        when(appMarketRewardRuleTemplateRepository.get(5L)).thenReturn(existing);
        when(appMarketRewardRuleTemplateRepository.save(any())).thenReturn(6L);

        appMarketRewardRuleTemplateDomain.delete(5L);
        appMarketRewardRuleTemplateDomain.create("模板A", validConfig());

        verify(appMarketRewardRuleTemplateRepository).save(any());
    }

    @Test
    @DisplayName("分页查询委托仓储")
    void page_delegatesToRepository() {
        AppMarketRewardRuleTemplateQuery query = new AppMarketRewardRuleTemplateQuery();
        Page<AppMarketRewardRuleTemplateDTO> page = new Page<>();
        when(appMarketRewardRuleTemplateRepository.page(query)).thenReturn(page);

        assertSame(page, appMarketRewardRuleTemplateDomain.page(query));
    }

    @Test
    @DisplayName("详情: 模板不存在拒绝")
    void detail_notFound_rejected() {
        when(appMarketRewardRuleTemplateRepository.get(5L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> appMarketRewardRuleTemplateDomain.detail(5L));
    }

    @Test
    @DisplayName("详情: 返回模板配置")
    void detail_returnsTemplate() {
        AppMarketRewardRuleTemplateDTO existing = new AppMarketRewardRuleTemplateDTO();
        existing.setId(5L);
        existing.setName("模板A");
        existing.setConfig(validConfig());
        when(appMarketRewardRuleTemplateRepository.get(5L)).thenReturn(existing);

        AppMarketRewardRuleTemplateDTO result = appMarketRewardRuleTemplateDomain.detail(5L);

        assertSame(existing, result);
        assertEquals("模板A", result.getName());
        assertEquals(5, result.getConfig().getCciRules().size());
    }
}
