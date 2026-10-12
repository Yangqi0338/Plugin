package com.newzkl.platform.plugin.ruleTemplate.infrastructure.repository;

import com.newzkl.platform.plugin.ruleTemplate.model.enums.StoreStyleTemplateEnum;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleTemplateRepository;
import com.newzkl.platform.plugin.ruleTemplate.infrastructure.dao.StoreStyleTemplateDAO;
import com.newzkl.platform.plugin.ruleTemplate.infrastructure.entity.StoreStyleTemplateDO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleTemplateDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleTemplateQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleTemplateRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 门店样式模板仓储实现
 */
@Repository
@RequiredArgsConstructor
public class StoreStyleTemplateRepositoryImpl extends RepositorySupport implements StoreStyleTemplateRepository {

    /**
     * 门店样式模板数据访问接口
     */
    private final StoreStyleTemplateDAO modelShopDAO;

    /**
     * {@inheritDoc}
     */
    @Override
    public StoreStyleTemplateDTO save(StoreStyleTemplateDTO template) {
        StoreStyleTemplateDO entity = TransferUtils.transfer(template, StoreStyleTemplateDO::new);
        modelShopDAO.insertOrUpdate(entity);
        return TransferUtils.transfer(entity, StoreStyleTemplateDTO.class);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void batchSave(List<StoreStyleTemplateDTO> templateList) {
        List<StoreStyleTemplateDO> entityList = TransferUtils.transfers(templateList, StoreStyleTemplateDO::new);
        modelShopDAO.insertOrUpdate(entityList);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Page<StoreStyleTemplateRes> page(StoreStyleTemplateQuery query) {
        BaseLambdaQueryWrapper<StoreStyleTemplateDO> wrapper = modelShopDAO.getLw(query);
        Page<StoreStyleTemplateDO> page = modelShopDAO.selectPage(RepositorySupport.page(query), wrapper);
        return TransferUtils.transferPage(page, StoreStyleTemplateRes::new);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public StoreStyleTemplateDTO detail(StoreStyleTemplateQuery query) {
        return TransferUtils.transfer(getOne(modelShopDAO, modelShopDAO.getLw(query)), StoreStyleTemplateDTO.class);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public StoreStyleTemplateDTO detail(Long id) {
        StoreStyleTemplateDO entity = modelShopDAO.selectById(id);
        if (entity == null) {
            return null;
        }
        AccountEnum.Client client = SecurityUtils.getClient();
        boolean privileged = client == AccountEnum.Client.ADMIN || client == AccountEnum.Client.MMT_CHANNEL;
        if (!privileged && entity.getType() != StoreStyleTemplateEnum.Type.MODEL_SHOP
                && !java.util.Objects.equals(entity.getCreatorId(), SecurityUtils.getAccountId())) {
            return null;
        }
        return TransferUtils.transfer(entity, StoreStyleTemplateDTO.class);
    }
    /**
     * {@inheritDoc}
     */
    @Override
    public void delete(Long id) {
        modelShopDAO.deleteById(id);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void incrementNum(Long id, int storeDelta, int useStoreDelta) {
        if (id == null || (storeDelta == 0 && useStoreDelta == 0)) {
            return;
        }

        modelShopDAO.update(null, new BaseLambdaQueryWrapper<StoreStyleTemplateDO>()
                .notEmptyEq(StoreStyleTemplateDO::getId, id)
                .toUpdate()
                .setIncrBy(StoreStyleTemplateDO::getStoreNum, storeDelta)
                .setIncrBy(StoreStyleTemplateDO::getUseStoreNum, useStoreDelta)
        );
    }
}


