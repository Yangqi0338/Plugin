package com.newzkl.platform.plugin.ruleTemplate.infrastructure.repository;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleDTO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.properties.SysProperties;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.infrastructure.dao.StoreStyleDAO;
import com.newzkl.platform.plugin.ruleTemplate.infrastructure.entity.StoreStyleDO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 门店样式仓储实现
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class StoreStyleRepositoryImpl extends RepositorySupport implements StoreStyleRepository {

    private final StoreStyleDAO storeStyleDAO;

    @Override
    public Page<StoreStyleDTO> storeStylePage(StoreStyleQuery req) {
        LambdaQueryWrapper<StoreStyleDO> wrapper = new BaseLambdaQueryWrapper<StoreStyleDO>()
                .notEmptyEq(StoreStyleDO::getState, req.getState())
                .notEmptyEq(StoreStyleDO::getCreatorId, req.getCreatorId())
                .notEmptyEq(StoreStyleDO::getClient, req.getClient())
                .notEmptyEq(StoreStyleDO::getModelShopId, req.getModelShopId())
                .isNull(req.getIsModelShop() == CommonEnum.YesOrNo.NO, StoreStyleDO::getModelShopId)
                .orderByDesc(StoreStyleDO::getId);

        // 多字段模糊查询
        if (StrUtil.isNotBlank(req.getSearchContent())) {
            wrapper.and(w -> w
                    .eq(StoreStyleDO::getStyleCode, req.getSearchContent())
                    .or()
                    .like(StoreStyleDO::getStyleName, req.getSearchContent())
            );
        }

        // 执行分页查询
        Page<StoreStyleDO> page = storeStyleDAO.selectPage(RepositorySupport.page(req), wrapper);
        return TransferUtils.transferPage(page, StoreStyleDTO.class);
    }

    @Override
    public void create(StoreStyleDTO storeStyle) {
        storeStyleDAO.insert(TransferUtils.transfer(storeStyle, StoreStyleDO::new));
    }

    @Override
    public void update(StoreStyleDTO storeStyle) {
        storeStyleDAO.update(TransferUtils.transfer(storeStyle, StoreStyleDO::new), new BaseLambdaQueryWrapper<StoreStyleDO>()
                .notEmptyEq(StoreStyleDO::getStyleCode, storeStyle.getStyleCode())
                .notEmptyEq(StoreStyleDO::getId, storeStyle.getId())
        );
    }
    @Override
    public StoreStyleDTO getByStyleCode(String styleCode) {
        return TransferUtils.transfer(storeStyleDAO.selectOne(new BaseLambdaQueryWrapper<StoreStyleDO>().eq(StoreStyleDO::getStyleCode, styleCode)), StoreStyleDTO::new);
    }

    @Override
    public StoreStyleDTO getOneselfStyle(String storeStyle) {
        return TransferUtils.transfer(storeStyleDAO.selectOne(new BaseLambdaQueryWrapper<StoreStyleDO>().notNullEq(StoreStyleDO::getStyleCode, storeStyle).eq(StoreStyleDO::getCreatorId, SecurityUtils.getAccountId())), StoreStyleDTO::new);
    }

    @Override
    public void deleteCopyStyle(String styleCode) {
        storeStyleDAO.delete(new BaseLambdaQueryWrapper<StoreStyleDO>().eq(StoreStyleDO::getStyleCode, styleCode).eq(StoreStyleDO::getCreatorId, SecurityUtils.getAccountId()));
    }

    @Override
    public List<StoreStyleDTO> getByStoreStyleList(List<String> storeStyleList) {
        return TransferUtils.transfers(storeStyleDAO.selectList(new BaseLambdaQueryWrapper<StoreStyleDO>().in(StoreStyleDO::getStyleCode, storeStyleList)), StoreStyleDTO::new);
    }
}