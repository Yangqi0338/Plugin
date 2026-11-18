package com.newzkl.platform.plugin.fission.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.fission.domain.adapt.repository.BrandCoopApplyRepository;
import com.newzkl.platform.plugin.fission.infrastructure.dao.BrandCoopApplyDAO;
import com.newzkl.platform.plugin.fission.infrastructure.dao.BrandCoopApplyProductDAO;
import com.newzkl.platform.plugin.fission.infrastructure.entity.BrandCoopApplyDO;
import com.newzkl.platform.plugin.fission.infrastructure.entity.BrandCoopApplyProductDO;
import com.newzkl.platform.plugin.fission.model.dto.BrandCoopApply;
import com.newzkl.platform.plugin.fission.model.dto.BrandCoopApplyProduct;
import com.newzkl.platform.plugin.fission.model.query.BrandCoopApplyQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 品牌共建申请仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class BrandCoopApplyRepositoryImpl extends RepositorySupport implements BrandCoopApplyRepository {

    private final BrandCoopApplyDAO brandCoopApplyDAO;
    private final BrandCoopApplyProductDAO brandCoopApplyProductDAO;

    @Override
    public Long applySave(BrandCoopApply apply) {
        BrandCoopApplyDO brandCoopApplyDO = TransferUtils.transfer(apply, BrandCoopApplyDO.class);
        brandCoopApplyDAO.insert(brandCoopApplyDO);
        return brandCoopApplyDO.getId();
    }

    @Override
    public int applyEdit(BrandCoopApply apply) {
        return brandCoopApplyDAO.updateById(TransferUtils.transfer(apply, BrandCoopApplyDO.class));
    }

    @Override
    public void productSave(List<BrandCoopApplyProduct> products) {
        if (products == null || products.isEmpty()) {
            return;
        }
        brandCoopApplyProductDAO.insert(TransferUtils.transfers(products, BrandCoopApplyProductDO.class));
    }

    @Override
    public Page<BrandCoopApply> applyPage(BrandCoopApplyQuery query) {
        Page<BrandCoopApplyDO> page = brandCoopApplyDAO.selectPage(RepositorySupport.page(query), brandCoopApplyDAO.getLw(query));
        return TransferUtils.transferPage(page, BrandCoopApply.class);
    }

    @Override
    public BrandCoopApply apply(Long applyId) {
        return TransferUtils.transfer(brandCoopApplyDAO.selectById(applyId), BrandCoopApply.class);
    }

    @Override
    public List<BrandCoopApplyProduct> productList(Long applyId) {
        return TransferUtils.transfers(brandCoopApplyProductDAO.selectByApplyId(applyId), BrandCoopApplyProduct.class);
    }

    @Override
    public boolean existsAuditing(Long accountId) {
        return brandCoopApplyDAO.countAuditing(accountId) > 0;
    }
}
