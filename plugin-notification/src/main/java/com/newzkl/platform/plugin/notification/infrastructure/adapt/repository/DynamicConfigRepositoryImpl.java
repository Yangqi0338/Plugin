package com.newzkl.platform.plugin.notification.infrastructure.adapt.repository;

import com.newzkl.platform.plugin.notification.domain.adapt.repository.DynamicConfigRepository;
import com.newzkl.platform.plugin.notification.infrastructure.dao.DynamicConfigDAO;
import com.newzkl.platform.plugin.notification.infrastructure.entity.DynamicConfigDO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 动态类型开关配置仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class DynamicConfigRepositoryImpl implements DynamicConfigRepository {

    private final DynamicConfigDAO dynamicConfigDAO;

    @Override
    public boolean isEnabled(Integer typeCode) {
        DynamicConfigDO config = dynamicConfigDAO.getByTypeCode(String.valueOf(typeCode));
        return config == null || Boolean.TRUE.equals(config.getEnabled());
    }

    @Override
    public Set<String> listDisabledTypeCodes() {
        return dynamicConfigDAO.selectList(dynamicConfigDAO.getLw(null, Boolean.FALSE)).stream()
                .map(DynamicConfigDO::getTypeCode)
                .collect(Collectors.toSet());
    }

    @Override
    public List<DynamicConfigDO> listAll() {
        return dynamicConfigDAO.selectList(dynamicConfigDAO.getLw(null, null));
    }

    @Override
    public void toggle(String typeCode, boolean enabled) {
        DynamicConfigDO config = dynamicConfigDAO.getByTypeCode(typeCode);
        if (config == null) {
            DynamicConfigDO insert = new DynamicConfigDO();
            insert.setTypeCode(typeCode);
            insert.setEnabled(enabled);
            dynamicConfigDAO.insert(insert);
            return;
        }
        config.setEnabled(enabled);
        dynamicConfigDAO.updateById(config);
    }
}
