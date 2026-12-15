package com.newzkl.platform.plugin.audit.application.impl;

import com.newzkl.platform.base.biz.finance.application.purse.service.GoodsSeatService;
import com.newzkl.platform.base.biz.goods.application.goods.service.goods.GoodsQueryService;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.facade.SpuAuditFacade;
import com.newzkl.platform.base.biz.goods.facade.model.SpuAuditPassRpcReq;
import com.newzkl.platform.base.biz.goods.facade.model.SpuAuditRefuseRpcReq;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.plugin.audit.application.SpuAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * SPU 审核应用服务实现
 *
 * @author KC
 */
@Service("auditPluginSpuAuditService")
@RequiredArgsConstructor
public class SpuAuditServiceImpl implements SpuAuditService {

    private final SpuDomain spuDomain;
    private final GoodsQueryService goodsQueryService;
    private final GoodsSeatService goodsSeatService;
    private final ObjectProvider<SpuAuditFacade> spuAuditFacadeProvider;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long submit(Long spuId) {
        SpuVO spuVO = requireSpu(spuId, false);
        Long supplierId = SecurityUtils.getAccountId();
        ThrowsException.isFalse(supplierId.equals(spuVO.getAccountId()), BaseErrorCode.PARAM, "只能提交本供应商的SPU");
        // CAS 守卫在 domain 内: 仅 未提交/已拒绝/已终止 可流转, 重复提交在此抛错, 不会触达扣位RPC
        spuDomain.spuSubmit(spuId);
        goodsSeatService.supplierSubmitSubGoodsSeat(supplierId, spuVO.getCode());
        return spuId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pass(Long spuId, Map<Long, String> skuSalePriceMap) {
        SpuAuditPassRpcReq req = new SpuAuditPassRpcReq();
        req.setSpuId(spuId);
        req.setSkuSalePriceMap(skuSalePriceMap == null ? Map.of() : skuSalePriceMap);
        facade().pass(req);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void refuse(Long spuId, String reason) {
        SpuVO spuVO = requireSpu(spuId, false);
        SpuAuditRefuseRpcReq req = new SpuAuditRefuseRpcReq();
        req.setSpuId(spuId);
        req.setReason(reason);
        facade().refuse(req);
        goodsSeatService.goodsAuditFailAddGoodsSeat(spuVO.getAccountId(), spuVO.getCode());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void stop(Long spuId) {
        SpuVO spuVO = requireSpu(spuId, false);
        // CAS 守卫在 domain 内: 仅待审核可终止, 重复终止在此抛错, 不会触达返还RPC
        spuDomain.spuAuditStop(spuVO);
        goodsSeatService.goodsAuditFailAddGoodsSeat(spuVO.getAccountId(), spuVO.getCode());
    }

    /**
     * 取部署入口装配的 SPU 审核实现
     *
     * @return SPU 审核实现
     */
    private SpuAuditFacade facade() {
        SpuAuditFacade facade = spuAuditFacadeProvider.getIfAvailable();
        ThrowsException.isNull(facade, BaseErrorCode.NOT_SERVICE, "SPU审核实现未装配");
        return facade;
    }

    /**
     * 读取SPU并校验存在
     *
     * @param spuId         SPU主键
     * @param needExtraInfo 是否加载SKU与属性等关联数据
     * @return SPU视图
     */
    private SpuVO requireSpu(Long spuId, Boolean needExtraInfo) {
        SpuVO spuVO = goodsQueryService.spuVO(spuId, needExtraInfo);
        ThrowsException.isTrue(spuVO == null, BaseErrorCode.NODATA, "SPU");
        return spuVO;
    }
}
