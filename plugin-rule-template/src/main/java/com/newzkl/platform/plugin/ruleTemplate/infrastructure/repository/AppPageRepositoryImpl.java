package com.newzkl.platform.plugin.ruleTemplate.infrastructure.repository;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.AppPageRepository;
import com.newzkl.platform.plugin.ruleTemplate.infrastructure.dao.AppPageDAO;
import com.newzkl.platform.plugin.ruleTemplate.infrastructure.entity.AppPageDO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.AppPageDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.AppPageQuery;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 小程序页面路由仓储实现
 *
 * @author KC
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class AppPageRepositoryImpl extends RepositorySupport implements AppPageRepository {

    private final AppPageDAO appPageDAO;

    @Override
    public Page<AppPageDTO> page(AppPageQuery query) {
        LambdaQueryWrapper<AppPageDO> wrapper = new BaseLambdaQueryWrapper<AppPageDO>()
                .notEmptyEq(AppPageDO::getType, query.getType())
                .orderByDesc(AppPageDO::getId);

        // 多字段模糊查询
        if (StrUtil.isNotBlank(query.getSearchContent())) {
            wrapper.and(w -> w
                    .eq(AppPageDO::getName, query.getSearchContent())
                    .or()
                    .like(AppPageDO::getFrontRoute, query.getSearchContent())
                    .or()
                    .like(AppPageDO::getBackRoute, query.getSearchContent())
            );
        }

        Page<AppPageDO> page = appPageDAO.selectPage(RepositorySupport.page(query), wrapper);
        return TransferUtils.transferPage(page, AppPageDTO.class);
    }

    @Override
    public AppPageDTO getById(Long id) {
        return TransferUtils.transfer(appPageDAO.selectById(id), AppPageDTO.class);
    }

    @Override
    public void create(AppPageDTO appPage) {
        AppPageDO appPageDO = TransferUtils.transfer(appPage, AppPageDO::new);
        appPageDAO.insert(appPageDO);
        // 回填主键, 供 linkAppPage 拿新建页面 id 回写关联
        appPage.setId(appPageDO.getId());
    }

    @Override
    public void update(AppPageDTO appPage) {
        appPageDAO.updateById(TransferUtils.transfer(appPage, AppPageDO::new));
    }

    @Override
    public void deleteById(Long id) {
        appPageDAO.deleteById(id);
    }

    @Override
    public List<AppPageDTO> listByIds(List<Long> ids) {
        return TransferUtils.transfers(appPageDAO.selectBatchIds(ids), AppPageDTO.class);
    }
}
