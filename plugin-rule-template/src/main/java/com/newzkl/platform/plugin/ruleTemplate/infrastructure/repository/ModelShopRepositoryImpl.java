package com.newzkl.platform.plugin.ruleTemplate.infrastructure.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaUpdateWrapper;
import com.newzkl.platform.plugin.ruleTemplate.infrastructure.dao.ModelShopDAO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.ModelShopDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.req.AuditModelShopReq;
import com.newzkl.platform.plugin.ruleTemplate.model.query.ModelShopQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.res.ModelShopRes;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.ModelShopRepository;

import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.ruleTemplate.infrastructure.entity.ModelShopDO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * @author niu
 * @description:
 * @date 2024/4/7 16:19
 */
@Slf4j
@Repository
public class ModelShopRepositoryImpl extends RepositorySupport implements ModelShopRepository {

    @Autowired
    private ModelShopDAO modelShopDAO;


    @Override
    public void create(ModelShopDTO modelShop) {
        modelShopDAO.insert(TransferUtils.transfer(modelShop, ModelShopDO::new));
    }

    @Override
    public void update(ModelShopDTO modelShop) {
        ModelShopQuery query = new ModelShopQuery();
        query.setId(modelShop.getId());
        query.setStyleCode(modelShop.getStyleCode());
        modelShopDAO.update(TransferUtils.transfer(modelShop, ModelShopDO::new), modelShopDAO.getLw(query));
    }

    @Override
    public Page<ModelShopRes> queryModelShopPage(ModelShopQuery query) {
        BaseLambdaQueryWrapper<ModelShopDO> wrapper = modelShopDAO.getLw(query);

        return TransferUtils.transferPage(modelShopDAO.selectPage(com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport.page(query), wrapper), ModelShopRes::new);
    }

    @Override
    public ModelShopDTO queryByModelShop(ModelShopQuery query) {
        return TransferUtils.transfer(modelShopDAO.selectOne(modelShopDAO.getLw(query)), ModelShopDTO.class);
    }

    @Override
    public List<ModelShopDTO> queryByModelShopList(ModelShopQuery query) {
        return TransferUtils.transfers(modelShopDAO.selectList(modelShopDAO.getLw(query)), ModelShopDTO::new);
    }

    @Override
    public void deleteModelShop(Long id) {
        modelShopDAO.deleteById(id);
    }

    @Override
    public void incrementNum(Long id, int storeDelta, int useStoreDelta) {
        if (id == null || (storeDelta == 0 && useStoreDelta == 0)) {
            return;
        }
        modelShopDAO.update(null, new BaseLambdaQueryWrapper<ModelShopDO>()
                .notEmptyEq(ModelShopDO::getId, id)
                .toUpdate()
                .setIncrBy(ModelShopDO::getStoreNum, storeDelta)
                .setIncrBy(ModelShopDO::getUseStoreNum, useStoreDelta)
        );
    }
}
