package com.newzkl.platform.plugin.bi.infrastructure.adapt.repository;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.WorkbenchStatConfigRepository;
import com.newzkl.platform.plugin.bi.infrastructure.dao.BiWorkbenchStatConfigDAO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.home.BiWorkbenchStatConfigDO;
import com.newzkl.platform.plugin.bi.model.dto.platform.WorkbenchStatConfigDTO;
import com.newzkl.platform.plugin.bi.model.enums.WorkbenchStatTypeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * AI 工作台统计卡片演示配置仓储实现
 *
 * <p>单行 upsert 采用「先按唯一键查、命中更新否则插入」两段式, 配置表无并发写热点</p>
 */
@Repository
@RequiredArgsConstructor
public class WorkbenchStatConfigRepositoryImpl implements WorkbenchStatConfigRepository {

    private final BiWorkbenchStatConfigDAO statConfigDAO;

    @Override
    public List<WorkbenchStatConfigDTO> listConfigs() {
        List<BiWorkbenchStatConfigDO> list = statConfigDAO.selectList(statConfigDAO.getLw());
        return TransferUtils.transfers(list, this::toDTO);
    }

    @Override
    public void upsertConfig(WorkbenchStatConfigDTO config) {
        BiWorkbenchStatConfigDO existing = statConfigDAO.selectOne(statConfigDAO.getLw()
                .eq(BiWorkbenchStatConfigDO::getTypeCode, config.getTypeCode().name()));
        BiWorkbenchStatConfigDO entity = toDO(config);
        if (existing == null) {
            entity.preInsert();
            statConfigDAO.insert(entity);
            return;
        }
        entity.setId(existing.getId());
        entity.preUpdate();
        statConfigDAO.updateById(entity);
    }

    /**
     * DO 转 DTO (类型码还原枚举, 未知名忽略)
     */
    private WorkbenchStatConfigDTO toDTO(BiWorkbenchStatConfigDO entity) {
        WorkbenchStatConfigDTO dto = new WorkbenchStatConfigDTO();
        dto.setTypeCode(WorkbenchStatTypeEnum.valueOf(entity.getTypeCode()));
        dto.setDemoValue(entity.getDemoValue());
        dto.setSort(entity.getSort());
        return dto;
    }

    /**
     * DTO 转 DO (类型码按枚举名存储)
     */
    private BiWorkbenchStatConfigDO toDO(WorkbenchStatConfigDTO config) {
        BiWorkbenchStatConfigDO entity = new BiWorkbenchStatConfigDO();
        entity.setTypeCode(config.getTypeCode().name());
        entity.setDemoValue(config.getDemoValue());
        entity.setSort(config.getSort() == null ? config.getTypeCode().ordinal() : config.getSort());
        return entity;
    }
}
