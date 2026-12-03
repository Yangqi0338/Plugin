package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketRewardRuleTemplateRepository;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketRewardRuleTemplateDomain;
import com.newzkl.platform.plugin.appmarket.domain.service.support.AppMarketRatioValidator;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleTemplateConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleTemplateDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.CciRewardInstallment;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketRewardRuleTemplateQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 奖励发放规则模板领域服务实现
 *
 * @author noah
 */
@Service
@RequiredArgsConstructor
public class AppMarketRewardRuleTemplateDomainImpl implements AppMarketRewardRuleTemplateDomain {

    private static final BigDecimal FULL_PERCENT = new BigDecimal("100");

    private final AppMarketRewardRuleTemplateRepository appMarketRewardRuleTemplateRepository;

    @Override
    public Long create(String name, AppMarketRewardRuleTemplateConfig config) {
        String normalizedName = validateName(name);
        validateAndNormalizeConfig(config);
        ThrowsException.isTrue(appMarketRewardRuleTemplateRepository.getByName(normalizedName) != null,
                BaseErrorCode.PARAM, "模板名称已存在:" + normalizedName);
        AppMarketRewardRuleTemplateDTO template = new AppMarketRewardRuleTemplateDTO();
        template.setName(normalizedName);
        template.setConfig(config);
        return appMarketRewardRuleTemplateRepository.save(template);
    }

    @Override
    public void update(Long id, String name, AppMarketRewardRuleTemplateConfig config) {
        AppMarketRewardRuleTemplateDTO existing = appMarketRewardRuleTemplateRepository.get(id);
        ThrowsException.isNull(existing, BaseErrorCode.NODATA, "奖励发放规则模板");
        String normalizedName = validateName(name);
        validateAndNormalizeConfig(config);
        AppMarketRewardRuleTemplateDTO sameName = appMarketRewardRuleTemplateRepository.getByName(normalizedName);
        ThrowsException.isTrue(sameName != null && !sameName.getId().equals(id),
                BaseErrorCode.PARAM, "模板名称已存在:" + normalizedName);
        existing.setName(normalizedName);
        existing.setConfig(config);
        appMarketRewardRuleTemplateRepository.update(existing);
    }

    @Override
    public void delete(Long id) {
        AppMarketRewardRuleTemplateDTO existing = appMarketRewardRuleTemplateRepository.get(id);
        ThrowsException.isNull(existing, BaseErrorCode.NODATA, "奖励发放规则模板");
        appMarketRewardRuleTemplateRepository.delete(id);
    }

    @Override
    public Page<AppMarketRewardRuleTemplateDTO> page(AppMarketRewardRuleTemplateQuery query) {
        return appMarketRewardRuleTemplateRepository.page(query);
    }

    @Override
    public AppMarketRewardRuleTemplateDTO detail(Long id) {
        AppMarketRewardRuleTemplateDTO template = appMarketRewardRuleTemplateRepository.get(id);
        ThrowsException.isNull(template, BaseErrorCode.NODATA, "奖励发放规则模板");
        return template;
    }

    /**
     * 校验并归一化模板名称
     *
     * <p>仅校验非空, 长度物理上限由数据库列约束</p>
     *
     * @param name 模板名称
     * @return 去除首尾空白后的名称
     */
    private String validateName(String name) {
        ThrowsException.isTrue(StrUtil.isBlank(name), BaseErrorCode.PARAM, "模板名称不能为空");
        return name.trim();
    }

    /**
     * 校验并归一化规则配置
     *
     * <p>笔次归一为按 seq 升序, 第 1 笔延迟固定为 0</p>
     *
     * @param config 规则配置
     */
    private void validateAndNormalizeConfig(AppMarketRewardRuleTemplateConfig config) {
        ThrowsException.isNull(config, BaseErrorCode.PARAM, "规则配置不能为空");
        ThrowsException.isTrue(CollUtil.isNotEmpty(config.getUnknownFields()), BaseErrorCode.PARAM,
                "未知配置字段:" + config.getUnknownFields().keySet());
        List<CciRewardInstallment> installments = config.getCciRules();
        ThrowsException.isTrue(CollUtil.isEmpty(installments), BaseErrorCode.PARAM, "CCI 分笔规则不能为空");
        for (CciRewardInstallment item : installments) {
            ThrowsException.isNull(item, BaseErrorCode.PARAM, "CCI 分笔规则不能为空");
            ThrowsException.isNull(item.getSeq(), BaseErrorCode.PARAM, "笔次不能为空");
            ThrowsException.isTrue(CollUtil.isNotEmpty(item.getUnknownFields()), BaseErrorCode.PARAM,
                    "未知分笔字段:" + item.getUnknownFields().keySet());
        }
        List<CciRewardInstallment> sorted = new ArrayList<>(installments);
        sorted.sort(Comparator.comparing(CciRewardInstallment::getSeq));
        BigDecimal ratioSum = BigDecimal.ZERO;
        for (int index = 0; index < sorted.size(); index++) {
            CciRewardInstallment item = sorted.get(index);
            ThrowsException.isTrue(item.getSeq() != index + 1, BaseErrorCode.PARAM, "笔次需从 1 开始连续");
            ThrowsException.isNull(item.getDelayDays(), BaseErrorCode.PARAM, "延迟天数不能为空");
            ThrowsException.isTrue(item.getDelayDays() < 0, BaseErrorCode.PARAM, "延迟天数不能小于 0");
            if (index == 0) {
                item.setDelayDays(0);
            }
            validateRatio(item.getRatio());
            ratioSum = ratioSum.add(item.getRatio());
        }
        ThrowsException.isTrue(ratioSum.compareTo(FULL_PERCENT) != 0, BaseErrorCode.PARAM,
                "CCI 分笔比例之和必须等于 100");
        config.setJindouRatio(FULL_PERCENT);
        config.setCciRules(sorted);
    }

    /**
     * 校验单笔发放比例
     *
     * @param ratio 比例
     */
    private void validateRatio(BigDecimal ratio) {
        ThrowsException.isNull(ratio, BaseErrorCode.PARAM, "分笔比例不能为空");
        ThrowsException.isTrue(ratio.compareTo(BigDecimal.ZERO) <= 0, BaseErrorCode.PARAM,
                "分笔比例需大于 0");
        AppMarketRatioValidator.validatePercent(ratio, "分笔比例");
        ThrowsException.isTrue(ratio.stripTrailingZeros().scale() > 2, BaseErrorCode.PARAM,
                "分笔比例最多两位小数");
    }
}
