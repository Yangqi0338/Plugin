package com.newzkl.platform.plugin.ruleTemplate.infrastructure.adapt.repository;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.infrastructure.dao.StyleDAO;
import com.newzkl.platform.plugin.ruleTemplate.infrastructure.entity.StyleDO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StyleQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 样式仓储实现
 */
@Repository
@RequiredArgsConstructor
public class StyleRepositoryImpl extends RepositorySupport implements StyleRepository {

    /**
     * 样式数据访问接口
     */
    private final StyleDAO storeStyleDAO;

    /**
     * {@inheritDoc}
     */
    @Override
    public Page<StyleDTO> page(StyleQuery query) {
        Page<StyleDO> page = storeStyleDAO.selectPage(RepositorySupport.page(query), storeStyleDAO.getLw(query));
        return TransferUtils.transferPage(page, StyleDTO.class);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public StyleDTO create(StyleDTO storeStyle) {
        StyleDO entity = TransferUtils.transfer(storeStyle, StyleDO::new);
        storeStyleDAO.insert(entity);
        return TransferUtils.transfer(entity, StyleDTO.class);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void update(StyleDTO storeStyle) {
        if (storeStyle == null
                || (storeStyle.getId() == null && StrUtil.isBlank(storeStyle.getCode()))) {
            throw new IllegalArgumentException("更新样式须指定ID或样式编码");
        }

        StyleQuery query = new StyleQuery();
        query.setId(storeStyle.getId());
        query.setCode(storeStyle.getCode());
        storeStyleDAO.update(TransferUtils.transfer(storeStyle, StyleDO::new),
                storeStyleDAO.getLw(query));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public StyleDTO detail(StyleQuery query) {
        return TransferUtils.transfer(getOne(storeStyleDAO, storeStyleDAO.getLw(query)), StyleDTO.class);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int delete(StyleQuery query) {
        return storeStyleDAO.delete(storeStyleDAO.getLw(query));
    }
}

