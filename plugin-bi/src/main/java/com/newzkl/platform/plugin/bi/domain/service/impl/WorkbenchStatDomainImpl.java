package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.WorkbenchStatConfigRepository;
import com.newzkl.platform.plugin.bi.domain.service.WorkbenchStatDomain;
import com.newzkl.platform.plugin.bi.model.dto.platform.WorkbenchStatConfigDTO;
import com.newzkl.platform.plugin.bi.model.enums.WorkbenchStatTypeEnum;
import com.newzkl.platform.plugin.bi.model.res.platform.AiWorkbenchLandingRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * AI 工作台统计卡片演示配置领域实现
 *
 * <p>读侧以枚举为权威补默认行(未配置演示值为 0), 写侧逐项 upsert;
 * 叠加在拷贝上进行, 不得改写缓存/入参对象</p>
 */
@Service
@RequiredArgsConstructor
public class WorkbenchStatDomainImpl implements WorkbenchStatDomain {

    private final WorkbenchStatConfigRepository statConfigRepository;

    @Override
    public List<WorkbenchStatConfigDTO> listWithDefault() {
        Map<String, WorkbenchStatConfigDTO> existing = statConfigRepository.listConfigs().stream()
                .filter(item -> item.getTypeCode() != null)
                .collect(Collectors.toMap(item -> item.getTypeCode().name(), Function.identity()));
        List<WorkbenchStatConfigDTO> result = new ArrayList<>(WorkbenchStatTypeEnum.values().length);
        for (WorkbenchStatTypeEnum type : WorkbenchStatTypeEnum.values()) {
            WorkbenchStatConfigDTO row = existing.get(type.name());
            if (row == null) {
                row = new WorkbenchStatConfigDTO();
                row.setTypeCode(type);
                row.setDemoValue(0L);
                row.setSort(type.ordinal());
            }
            result.add(row);
        }
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void saveConfigs(List<WorkbenchStatConfigDTO> configs) {
        if (CollUtil.isEmpty(configs)) {
            return;
        }
        for (WorkbenchStatConfigDTO config : configs) {
            statConfigRepository.upsertConfig(config);
        }
    }

    @Override
    public AiWorkbenchLandingRes overlay(AiWorkbenchLandingRes real) {
        if (real == null) {
            return null;
        }
        AiWorkbenchLandingRes res = TransferUtils.transfer(real, AiWorkbenchLandingRes::new);
        for (WorkbenchStatConfigDTO config : listWithDefault()) {
            Long realValue = config.getTypeCode().getReader().apply(res);
            long demoValue = config.getDemoValue() == null ? 0L : config.getDemoValue();
            config.getTypeCode().getWriter().accept(res, (realValue == null ? 0L : realValue) + demoValue);
        }
        return res;
    }
}
