package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketRewardRuleTemplateRepository;
import com.newzkl.platform.plugin.appmarket.infrastructure.dao.AppMarketRewardRuleTemplateDAO;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketRewardRuleTemplateDO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleTemplateDTO;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketRewardRuleTemplateQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 奖励发放规则模板仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class AppMarketRewardRuleTemplateRepositoryImpl extends RepositorySupport
        implements AppMarketRewardRuleTemplateRepository {

    private final AppMarketRewardRuleTemplateDAO appMarketRewardRuleTemplateDAO;

    @Override
    public AppMarketRewardRuleTemplateDTO get(Long id) {
        return TransferUtils.transfer(appMarketRewardRuleTemplateDAO.selectById(id),
                AppMarketRewardRuleTemplateDTO.class);
    }

    @Override
    public AppMarketRewardRuleTemplateDTO getByName(String name) {
        return TransferUtils.transfer(appMarketRewardRuleTemplateDAO.selectByName(name),
                AppMarketRewardRuleTemplateDTO.class);
    }

    @Override
    public Long save(AppMarketRewardRuleTemplateDTO template) {
        AppMarketRewardRuleTemplateDO templateDO = TransferUtils.transfer(template, AppMarketRewardRuleTemplateDO.class);
        appMarketRewardRuleTemplateDAO.insert(templateDO);
        return templateDO.getId();
    }

    @Override
    public int update(AppMarketRewardRuleTemplateDTO template) {
        AppMarketRewardRuleTemplateDO templateDO =
                TransferUtils.transfer(template, AppMarketRewardRuleTemplateDO.class);
        templateDO.preUpdate();
        return appMarketRewardRuleTemplateDAO.updateById(templateDO);
    }

    @Override
    public int delete(Long id) {
        return appMarketRewardRuleTemplateDAO.deleteById(id);
    }

    @Override
    public Page<AppMarketRewardRuleTemplateDTO> page(AppMarketRewardRuleTemplateQuery query) {
        Page<AppMarketRewardRuleTemplateDO> page = appMarketRewardRuleTemplateDAO.selectPage(
                RepositorySupport.page(query), appMarketRewardRuleTemplateDAO.getLw(query));
        return TransferUtils.transferPage(page, AppMarketRewardRuleTemplateDTO.class);
    }
}
