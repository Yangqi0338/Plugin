package com.newzkl.platform.plugin.ruleTemplate.domain.repository;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StyleQuery;

/**
 * 样式持久化端口，负责查询、新增、更新及删除样式
 */
public interface StyleRepository {

    /**
     * 按条件分页查询样式
     *
     * <p>主数据为样式；归属条件由调用方传入</p>
     *
     * @param query 样式筛选与分页条件
     * @return 样式分页
     */
    Page<StyleDTO> page(StyleQuery query);

    /**
     * 新增样式并生成样式编码
     *
     * @param storeStyle 待持久化的样式
     * @return 包含主键及样式编码的样式
     */
    StyleDTO create(StyleDTO storeStyle);

    /**
     * 按主键或样式编码更新样式
     *
     * @param storeStyle 包含主键或样式编码及待更新字段的样式，两者均提供时共同限定更新范围
     */
    void update(StyleDTO storeStyle);

    /**
     * 按筛选条件读取单个样式
     *
     * <p>主数据为样式；不额外装配模板信息</p>
     *
     * @param query 样式筛选条件
     * @return 匹配的样式，不存在时为 null
     */
    StyleDTO detail(StyleQuery query);

    /**
     * 按样式编码读取单个样式
     *
     * <p>主数据为样式；此方法不校验账号归属</p>
     *
     * @param styleCode 样式编码；为空时直接返回 null
     * @return 匹配的样式，不存在时为 null
     */
    default StyleDTO detail(String styleCode) {
        if (StrUtil.isBlank(styleCode)) {
            return null;
        }

        StyleQuery query = new StyleQuery();
        query.setStyleCode(styleCode);
        return detail(query);
    }

    /**
     * 删除符合条件的样式
     *
     * @param query 样式删除条件，调用方须限定归属及范围
     * @return 实际删除的记录数
     */
    int delete(StyleQuery query);
}
