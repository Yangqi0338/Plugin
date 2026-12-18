package com.newzkl.platform.plugin.bi.domain.adapt.repository;

import com.newzkl.platform.plugin.bi.model.dto.platform.WorkbenchStatConfigDTO;

import java.util.List;

/**
 * AI 工作台统计卡片演示配置仓储
 *
 * <p>一行 = 一个统计卡片的演示值配置, 按类型码 upsert</p>
 */
public interface WorkbenchStatConfigRepository {

    /**
     * 查全部演示配置
     *
     * @return 配置列表(按排序号升序), 无数据返回空列表
     */
    List<WorkbenchStatConfigDTO> listConfigs();

    /**
     * 插入或更新单个配置项
     *
     * @param config 配置项(含类型码), 存在则按类型码覆盖更新, 不存在则插入
     */
    void upsertConfig(WorkbenchStatConfigDTO config);
}
