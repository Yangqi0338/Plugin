package com.newzkl.platform.plugin.ruleTemplate.infrastructure.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleQuery;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.infrastructure.dao.StoreStyleDAO;
import com.newzkl.platform.plugin.ruleTemplate.infrastructure.entity.StoreStyleDO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * 门店样式仓储实现
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class StoreStyleRepositoryImpl extends RepositorySupport implements StoreStyleRepository {

    private final StoreStyleDAO storeStyleDAO;

    @Override
    public Page<StoreStyleDTO> storeStylePage(StoreStyleQuery query) {
        Page<StoreStyleDO> page = storeStyleDAO.selectPage(RepositorySupport.page(query), storeStyleDAO.getLw(query));
        return TransferUtils.transferPage(page, StoreStyleDTO.class);
    }

    @Override
    public StoreStyleDTO create(StoreStyleDTO storeStyle) {
        StoreStyleDO entity = TransferUtils.transfer(storeStyle, StoreStyleDO::new);
        if (entity.getIsModelShop() == null) {
            entity.setIsModelShop(CommonEnum.YesOrNo.NO);
        }
        storeStyleDAO.insert(entity);
        return TransferUtils.transfer(entity, StoreStyleDTO.class);
    }

    @Override
    public void update(StoreStyleDTO storeStyle) {
        storeStyleDAO.update(TransferUtils.transfer(storeStyle, StoreStyleDO::new), new BaseLambdaQueryWrapper<StoreStyleDO>()
                .notEmptyEq(StoreStyleDO::getStyleCode, storeStyle.getStyleCode())
                .notEmptyEq(StoreStyleDO::getId, storeStyle.getId())
        );
    }

    @Override
    public StoreStyleDTO detail(StoreStyleQuery query) {
        return TransferUtils.transfer(getOne(storeStyleDAO, storeStyleDAO.getLw(query)), StoreStyleDTO.class);
    }

    @Override
    public int delete(StoreStyleQuery query) {
        return storeStyleDAO.delete(storeStyleDAO.getLw(query));
    }
}
