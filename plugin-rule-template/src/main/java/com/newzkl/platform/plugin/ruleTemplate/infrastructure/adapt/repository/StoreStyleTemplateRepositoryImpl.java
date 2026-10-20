package com.newzkl.platform.plugin.ruleTemplate.infrastructure.adapt.repository;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.utils.generator.IdentityMixGenerator;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleTemplateRepository;
import com.newzkl.platform.plugin.ruleTemplate.infrastructure.dao.StoreStyleTemplateDAO;
import com.newzkl.platform.plugin.ruleTemplate.infrastructure.entity.StoreStyleTemplateDO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleTemplateDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.enums.StoreStyleTemplateEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleTemplateQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;

/**
 * 门店样式模板仓储实现
 */
@Repository
@RequiredArgsConstructor
public class StoreStyleTemplateRepositoryImpl extends RepositorySupport implements StoreStyleTemplateRepository {

    /**
     * 门店样式模板数据访问接口
     */
    private final StoreStyleTemplateDAO styleTemplateDAO;

    /**
     * {@inheritDoc}
     */
    @Override
    public StoreStyleTemplateDTO save(StoreStyleTemplateDTO template) {
        StoreStyleTemplateDO entity = TransferUtils.transfer(template, StoreStyleTemplateDO::new);
        styleTemplateDAO.insertOrUpdate(entity);
        return TransferUtils.transfer(entity, StoreStyleTemplateDTO.class);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void batchSave(List<StoreStyleTemplateDTO> templateList) {
        List<StoreStyleTemplateDO> entityList = TransferUtils.transfers(templateList, StoreStyleTemplateDO::new);
        styleTemplateDAO.insertOrUpdate(entityList);
    }

    /**
     * 构建模板隔离条件
     */
    private StoreStyleTemplateQuery buildTemplateIsolation(StoreStyleTemplateQuery query){
        boolean filter = CommonEnum.YesOrNo.NO != query.getFilter();
        if (!filter){
            return query;
        }
        StoreStyleTemplateQuery newQuery = TransferUtils.transfer(query, StoreStyleTemplateQuery.class);
        AccountEnum.Client client = SecurityUtils.getClient();
        boolean normalAccount = client != AccountEnum.Client.ADMIN && client != AccountEnum.Client.MMT_CHANNEL;
        boolean searchModelShop = CommonEnum.YesOrNo.YES == newQuery.getIsModelShop();

        // 不查样板店，都要创建人数据隔离
        if (!searchModelShop) {
            newQuery.setIsModelShop(CommonEnum.YesOrNo.NO);
            newQuery.setAccountId(SecurityUtils.getAccountId());

            String prefix = BusinessType.STORE_STYLE_TEMPLATE.getPrefix();
            if (StrUtil.isBlank(newQuery.getCode())) {
                newQuery.setCode(prefix + IdentityMixGenerator.mixCode(CollUtil.newArrayList(SecurityUtils.getAccountId(), SecurityUtils.getClient())));
            }
        }else {
            // 非平台
            if (normalAccount) {
                newQuery.setState(StoreStyleTemplateEnum.State.ENABLE);
                newQuery.setAuditState(AuditEnum.State.SUCCESS);
            }
        }

        return newQuery;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Page<StoreStyleTemplateDTO> page(StoreStyleTemplateQuery query) {
        BaseLambdaQueryWrapper<StoreStyleTemplateDO> wrapper = styleTemplateDAO.getLw(buildTemplateIsolation(query));
        Page<StoreStyleTemplateDO> page = styleTemplateDAO.selectPage(RepositorySupport.page(query), wrapper);
        return TransferUtils.transferPage(page, StoreStyleTemplateDTO::new);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public StoreStyleTemplateDTO detail(String code) {
        return TransferUtils.transfer(getOne(styleTemplateDAO, styleTemplateDAO.getCodeLw(code, null)), StoreStyleTemplateDTO.class);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public StoreStyleTemplateDTO detail(StoreStyleTemplateQuery query) {
        return TransferUtils.transfer(getOne(styleTemplateDAO, styleTemplateDAO.getCodeLw(query.getCode(), query)), StoreStyleTemplateDTO.class);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void deleteByCode(String code) {
        styleTemplateDAO.delete(styleTemplateDAO.getCodeLw(code, null));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void incrementNum(Long id, int storeDelta, int useStoreDelta) {
        if (id == null || (storeDelta == 0 && useStoreDelta == 0)) {
            return;
        }

        StoreStyleTemplateQuery query = new StoreStyleTemplateQuery();
        query.setId(id);
        styleTemplateDAO.update(null, styleTemplateDAO.getLw(query).toUpdate()
                .setIncrBy(StoreStyleTemplateDO::getStoreNum, storeDelta)
                .setIncrBy(StoreStyleTemplateDO::getUseStoreNum, useStoreDelta)
        );
    }
}



