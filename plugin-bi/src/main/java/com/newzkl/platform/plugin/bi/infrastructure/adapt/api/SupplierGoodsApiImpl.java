package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.goods.facade.model.SpuRpcQuery;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.biz.goods.facade.model.SpuIdRpcQuery;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SupplierGoodsApi;
import com.newzkl.platform.plugin.bi.model.dto.SupplierSpuBrief;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 供应商商品查询适配器
 *
 * <p>经商品域 {@link ISpuFacade} 按供应商统计待审核商品, 并按主键批量回查商品名称</p>
 */
@Component
public class SupplierGoodsApiImpl implements SupplierGoodsApi {
    @RpcReference
    private ISpuFacade spuFacade;

    @Override
    public long countPendingAudit(Long accountId) {
        ThrowsException.isNull(accountId, BaseErrorCode.PARAM, "供应商账号不能为空");
        SpuRpcQuery query = new SpuRpcQuery();
        query.setAccountId(accountId);
        query.setAuditState(AuditEnum.State.AUDITING);
        return spuFacade.countSpu(query);
    }

    @Override
    public Map<Long, String> spuNames(List<Long> spuIds) {
        Map<Long, String> nameMap = new HashMap<>();
        if (CollUtil.isEmpty(spuIds)) {
            return nameMap;
        }
        SpuRpcQuery query = new SpuRpcQuery();
        query.setIdList(spuIds);
        query.resetQueryList();
        List<ApiSpuVO> spuList = spuFacade.spuPage(query).getRecords();
        for (ApiSpuVO spu : spuList) {
            if (spu.getId() != null) {
                nameMap.put(spu.getId(), spu.getName());
            }
        }
        return nameMap;
    }

    @Override
    public Map<Long, SupplierSpuBrief> spuBriefs(List<Long> spuIds) {
        Map<Long, SupplierSpuBrief> result = new HashMap<>();
        if (CollUtil.isEmpty(spuIds)) {
            return result;
        }
        SpuRpcQuery query = new SpuRpcQuery();
        query.setIdList(spuIds);
        query.resetQueryList();
        for (ApiSpuVO spu : spuFacade.spuPage(query).getRecords()) {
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
}
