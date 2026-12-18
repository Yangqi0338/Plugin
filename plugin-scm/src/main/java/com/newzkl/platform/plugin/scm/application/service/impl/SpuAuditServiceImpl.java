package com.newzkl.platform.plugin.scm.application.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.facade.SpuAuditFacade;
import com.newzkl.platform.base.biz.goods.facade.model.SpuAuditPassRpcReq;
import com.newzkl.platform.base.biz.goods.facade.model.SpuAuditRefuseRpcReq;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SkuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.biz.goods.model.goods.res.spu.SpuAuditRes;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuExpandVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuSaleAttributeVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuAttributeVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuExpandVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PalletGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import com.newzkl.platform.plugin.openapi.platform.model.SpuPageReq;
import com.newzkl.platform.plugin.scm.application.service.SpuAuditService;
import com.newzkl.platform.plugin.scm.config.PlatformApiConfig;
import com.newzkl.platform.plugin.scm.gateway.PlatformGateway;
import com.newzkl.platform.plugin.scm.service.PlatformFreightTemplateService;
import com.newzkl.platform.plugin.scm.service.PlatformCatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 渠道供应商初审与自有商品导入
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class SpuAuditServiceImpl implements SpuAuditService, SpuAuditFacade {

    private final PlatformGateway platformGateway;
    private final SpuRepository spuRepository;
    private final SpuDomain spuDomain;
    private final PlatformApiConfig apiConfig;
    private final PlatformFreightTemplateService freightTemplates;
    private final PlatformCatalogService catalog;

    @Override
    public Page<SpuAuditRes> pendingPage(SpuQuery query) {
        SpuPageReq request = new SpuPageReq();
        request.setPageNo(query.getPageNo());
        request.setPageSize(query.getPageSize());
        request.setName(query.getName());
        request.setCategoryId(CollUtil.getFirst(query.getCategoryIdList()));
        request.setSpuIdList(query.getIdList());
        Page<ApiSpuDetailVO> source = pending(request);
        Page<SpuAuditRes> result = new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        result.setRecords(source.getRecords().stream().map(detail -> {
            ApiSpuVO spu = requireOwned(detail, null, null);
            SpuAuditRes row = TransferUtils.transfer(spu, SpuAuditRes.class);
            row.setAuditState(AuditEnum.State.AUDITING);
            row.setSupplyPrice(spu.getSupplierPriceBegan());
            row.setExpand(TransferUtils.transfer(spu, SpuExpandVO.class));
            return row;
        }).toList());
        return result;
    }

    @Override
    public SpuVO pendingDetail(Long spuId) {
        ApiSpuDetailVO detail = findPending(spuId);
        ApiSpuVO spu = requireOwned(detail, spuId, null);
        validateSkus(detail);
        SpuVO result = TransferUtils.transfer(spu, SpuVO.class);
        result.setAuditState(AuditEnum.State.AUDITING);
        result.setPlatformType(PlatformTypeEnum.LE_TAI);
        result.setOutSpuId(spuId.toString());
        result.setSupplyPrice(spu.getSupplierPriceBegan());
        result.setExpand(TransferUtils.transfer(spu, SpuExpandVO.class));
        result.setSpuSaleAttributeList(TransferUtils.transfers(spu.getSaleAttributeList(), SpuAttributeVO.class));
        result.setSpuParamAttributeList(TransferUtils.transfers(spu.getParamAttributeList(), SpuAttributeVO.class));
        result.setSkuList(TransferUtils.transfers(detail.getSkuList(), SkuVO::new, (source, sku) -> {
            sku.setOutSkuId(source.getId().toString());
            sku.setSaleAttribute(TransferUtils.transfers(source.getSaleAttribute(), SkuSaleAttributeVO.class));
        }));
        return result;
    }

    @Override
    @DistributedLock(key = "'scm:spu:audit:' + #spuId")
    @Transactional(rollbackFor = Exception.class)
    public void approveSupplierSpu(Long spuId, Long supplierId, Map<Long, String> skuSalePriceMap) {
        ApiSpuDetailVO pending = findPending(spuId);
        if (pending != null) {
            supplierId = requireOwned(pending, spuId, supplierId).getAccountId();
            Boolean approved = platformGateway.approveSupplierSpu(supplierId, spuId,
                    skuSalePriceMap == null ? Map.of() : skuSalePriceMap);
            ThrowsException.isFalse(Boolean.TRUE.equals(approved), BaseErrorCode.NOT_SERVICE, "平台商品审核通过失败");
        }

        // P 已通过时待审页为空。重读已通过快照，补建时不重复审核或套用重试请求里的价格。
        ApiSpuDetailVO approved = platformGateway.getSpuDetail(spuId);
        ApiSpuVO spu = requireOwned(approved, spuId, supplierId);
        Long localId = spuRepository.spuId(SpuEnum.ChannelType.OUT, spuId.toString(), PlatformTypeEnum.LE_TAI);
        if (localId == null) {
            validateSkus(approved);
        }
        // P 的 choose 仅代表采购关系，不能据此跳过 A 侧建品。
        if (!Boolean.TRUE.equals(approved.getChoose())) {
            Boolean created = platformGateway.createZeroProfitStoreGoods(spu.getAccountId(), spuId);
            ThrowsException.isFalse(Boolean.TRUE.equals(created), BaseErrorCode.NOT_SERVICE, "平台采购关系创建失败");
        }
        if (localId == null) {
            importApproved(approved);
        }
    }

    @Override
    public void rejectSupplierSpu(Long spuId, Long supplierId, String reason) {
        ApiSpuVO spu = requireOwned(findPending(spuId), spuId, supplierId);
        Boolean rejected = platformGateway.rejectSupplierSpu(spu.getAccountId(), spuId, reason);
        ThrowsException.isFalse(Boolean.TRUE.equals(rejected), BaseErrorCode.NOT_SERVICE, "平台商品驳回失败");
    }

    @Override
    @DistributedLock(key = "'scm:spu:audit:' + #req.spuId")
    @Transactional(rollbackFor = Exception.class)
    public void pass(SpuAuditPassRpcReq req) {
        approveSupplierSpu(req.getSpuId(), null, req.getSkuSalePriceMap());
    }

    @Override
    public void refuse(SpuAuditRefuseRpcReq req) {
        rejectSupplierSpu(req.getSpuId(), null, req.getReason());
    }

    @Override
    public void checkCancelable(Long goodsId) {
        SpuDTO local = spuRepository.detail(goodsId);
        if (local == null || local.getChannelType() != SpuEnum.ChannelType.OUT
                || local.getPlatformType() != PlatformTypeEnum.LE_TAI) {
            return;
        }
        Long spuId = Long.valueOf(local.getOutSpuId());
        ApiSpuDetailVO detail = platformGateway.getSpuDetail(spuId);
        ThrowsException.isTrue(detail == null || detail.getSpu() == null || !spuId.equals(detail.getSpu().getId()),
                SpuErrorCode.THIRD_PARTY_DATA_UNAVAILABLE);
        ThrowsException.isFalse(Boolean.TRUE.equals(detail.getSpu().getAuthorized()), BaseErrorCode.PARAM,
                "自有供应商商品不能取消选品");
    }

    private Page<ApiSpuDetailVO> pending(SpuPageReq request) {
        Page<ApiSpuDetailVO> page = platformGateway.getSupplierPendingSpuPage(request);
        ThrowsException.isTrue(page == null || page.getRecords() == null, BaseErrorCode.NOT_SERVICE, "获取平台待审商品失败");
        return page;
    }

    private ApiSpuDetailVO findPending(Long spuId) {
        SpuPageReq request = new SpuPageReq();
        request.setSpuIdList(List.of(spuId));
        request.setPageSize(1);
        List<ApiSpuDetailVO> records = pending(request).getRecords();
        return CollUtil.getFirst(records);
    }

    private ApiSpuVO requireOwned(ApiSpuDetailVO detail, Long spuId, Long supplierId) {
        ThrowsException.isTrue(detail == null || detail.getSpu() == null, BaseErrorCode.NODATA, "未找到供应商商品");
        ApiSpuVO spu = detail.getSpu();
        ThrowsException.isTrue(spu.getId() == null || spu.getAccountId() == null
                || !Boolean.FALSE.equals(spu.getAuthorized()) || (spuId != null && !spuId.equals(spu.getId()))
                || (supplierId != null && !supplierId.equals(spu.getAccountId())), BaseErrorCode.PARAM, "商品与渠道供应商不匹配");
        return spu;
    }

    private void validateSkus(ApiSpuDetailVO detail) {
        ThrowsException.isTrue(CollUtil.isEmpty(detail.getSkuList()), SpuErrorCode.THIRD_PARTY_DATA_UNAVAILABLE);
        Set<Long> skuIds = new HashSet<>();
        for (ApiSkuVO sku : detail.getSkuList()) {
            ThrowsException.isTrue(sku == null || sku.getId() == null || !skuIds.add(sku.getId())
                    || (sku.getSpuId() != null && !detail.getSpu().getId().equals(sku.getSpuId())),
                    SpuErrorCode.THIRD_PARTY_DATA_UNAVAILABLE);
        }
    }

    private void importApproved(ApiSpuDetailVO detail) {
        ApiSpuVO spu = detail.getSpu();
        SpuDTO local = TransferUtils.transfer(spu, SpuDTO.class);
        local.setId(null);
        catalog.bind(spu, local);
        local.setFreightTemplateId(freightTemplates.localId(spu));
        local.setCode(null);
        local.setIdentity(AccountEnum.Identity.PLATFORM);
        local.setChannelType(SpuEnum.ChannelType.OUT);
        local.setPlatformType(PlatformTypeEnum.LE_TAI);
        local.setOutSpuId(spu.getId().toString());
        local.setOutState(PalletGoodsEnum.OutState.getByLogicGate(spu.getSaleState()));
        local.setSpuSaleAttributeList(TransferUtils.transfers(spu.getSaleAttributeList(), SpuAttributeVO.class));
        local.setSpuParamAttributeList(TransferUtils.transfers(spu.getParamAttributeList(), SpuAttributeVO.class));
        local.setSkuList(TransferUtils.transfers(detail.getSkuList(), SkuDTO::new, (source, sku) -> {
            sku.setId(null);
            sku.setSpuId(null);
            sku.setOutSkuId(source.getId().toString());
            sku.setSaleAttribute(TransferUtils.transfers(source.getSaleAttribute(), SkuSaleAttributeVO.class));
            SkuExpandVO expand = new SkuExpandVO();
            expand.setChannelType(apiConfig.getChannelType());
            expand.setSalesStatus(source.getSalesStatus());
            sku.setExpand(expand);
        }));
        // 预保存生成本地主键和编码，默认是草稿。仅推进本次新建商品，不触发供应商初审事件。
        Long localId = spuDomain.spuPreSave(local);
        SpuDTO update = new SpuDTO();
        update.setId(localId);
        // 补建时 P 侧可能已真实下架，仅在最新快照仍在售时直接上架。
        boolean onShelf = local.getOutState() == PalletGoodsEnum.OutState.ON_SHELF;
        update.setState(onShelf ? SpuEnum.State.SALE : SpuEnum.State.DOWN);
        update.setAuditState(AuditEnum.State.SUCCESS);
        int rows = spuRepository.spuAuditStateEdit(update, List.of(AuditEnum.State.CUSTOM), true);
        ThrowsException.isTrue(rows != 1, SpuErrorCode.AUDIT_STATE);
        if (onShelf) {
            spuRepository.markFirstListTime(List.of(localId));
        }
    }
}
