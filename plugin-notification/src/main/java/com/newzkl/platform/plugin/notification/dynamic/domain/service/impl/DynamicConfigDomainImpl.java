package com.newzkl.platform.plugin.notification.dynamic.domain.service.impl;

import com.newzkl.platform.plugin.notification.dynamic.domain.adapt.repository.DynamicConfigRepository;
import com.newzkl.platform.plugin.notification.dynamic.domain.service.DynamicConfigDomain;
import com.newzkl.platform.plugin.notification.dynamic.infrastructure.entity.DynamicConfigDO;
import com.newzkl.platform.plugin.notification.dynamic.model.enums.DynamicEnum;
import com.newzkl.platform.plugin.notification.dynamic.model.res.DynamicConfigRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 动态类型开关配置域实现
 *
 * @author noah
 */
@Service
@RequiredArgsConstructor
public class DynamicConfigDomainImpl implements DynamicConfigDomain {

    private final DynamicConfigRepository dynamicConfigRepository;

    @Override
    public List<DynamicConfigRes> list() {
        Map<String, DynamicConfigDO> configMap = dynamicConfigRepository.listAll().stream()
                .collect(Collectors.toMap(DynamicConfigDO::getTypeCode, Function.identity(), (a, b) -> a));
        List<DynamicConfigRes> result = new ArrayList<>();
        for (DynamicEnum.Type type : DynamicEnum.Type.values()) {
            DynamicConfigRes res = new DynamicConfigRes();
            res.setTypeCode(type.getCode());
            res.setTypeName(type.getValue());
            DynamicConfigDO config = configMap.get(String.valueOf(type.getCode()));
            res.setEnabled(config == null || Boolean.TRUE.equals(config.getEnabled()));
            result.add(res);
        }
        return result;
    }

    @Override
    public void toggle(Integer typeCode, boolean enabled) {
        dynamicConfigRepository.toggle(String.valueOf(typeCode), enabled);
    }
}
