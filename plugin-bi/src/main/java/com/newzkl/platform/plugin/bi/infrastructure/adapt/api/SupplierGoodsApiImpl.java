package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SupplierGoodsApi;
import com.newzkl.platform.plugin.bi.model.dto.SupplierSpuBrief;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 供应商商品查询适配器
 *
 * <p>直查商品域仓储, 按供应商统计待审核商品并按主键批量回查商品名称与主图</p>
 */
@Component
@RequiredArgsConstructor
public class SupplierGoodsApiImpl implements SupplierGoodsApi {

    private final SpuRepository spuRepository;

    @Override
    public Map<Long, SupplierSpuBrief> spuBriefs(List<Long> spuIds) {
        Map<Long, SupplierSpuBrief> result = new HashMap<>();
        if (CollUtil.isEmpty(spuIds)) {
            return result;
        }
        SpuQuery query = new SpuQuery();
        query.setIdList(spuIds);
        query.resetQueryList();
        for (SpuDTO spu : spuRepository.listSelect(query)) {
            if (spu.getId() == null) {
                continue;
            }
            SupplierSpuBrief brief = new SupplierSpuBrief();
            brief.setSpuId(spu.getId());
            brief.setSpuName(spu.getName());
            brief.setSpuImg(spu.getImg());
            result.put(spu.getId(), brief);
        }
        return result;
    }

    @Override
    public Long supplierId(Long spuId) {
        SpuDTO spu = spuRepository.detail(spuId);
        return spu == null ? null : spu.getAccountId();
    }
}
