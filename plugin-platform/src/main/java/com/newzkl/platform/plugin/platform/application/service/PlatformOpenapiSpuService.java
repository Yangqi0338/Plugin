package com.newzkl.platform.plugin.platform.application.service;

import java.util.HashMap;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigOutVO;
import com.newzkl.platform.base.biz.order.model.support.api.ReceiveAddressOutVO;
import com.alibaba.fastjson2.JSON;
import com.newzkl.platform.plugin.openapi.platform.model.SupplierDetailRes;
import com.newzkl.platform.base.biz.order.model.support.api.SupplierRefundVO;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.facade.AccountConfigFacade;
import com.newzkl.platform.base.biz.finance.facade.model.ChannelConfigRes;
import com.newzkl.platform.base.biz.finance.facade.model.ChannelConfigRpcQuery;
import com.newzkl.platform.base.biz.goods.application.goods.service.spu.SpuService;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery;
import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.store.facade.model.ChannelGoodsRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreGoodsZeroProfitRpcReq;
import com.newzkl.platform.base.biz.tenant.domain.context.TenantContext;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuSaleAttributeVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuAttributeVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.base.common.ddd.model.auth.TenantChannelPolicy;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum;
import com.newzkl.platform.plugin.openapi.platform.model.PendingSpuVO;
import com.newzkl.platform.plugin.openapi.platform.model.SpuPageReq;
import com.newzkl.platform.plugin.openapi.platform.model.SpuSelectReq;
import com.newzkl.platform.plugin.openapi.platform.model.SupplierSpuEditReq;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSpuDAO;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSupplierDAO;
import com.newzkl.platform.base.biz.supplier.domain.SupplierDomain;
import com.newzkl.platform.base.biz.supplier.model.dto.SupplierDTO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSpuDO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 渠道供应商商品开放接口应用服务
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class PlatformOpenapiSpuService {

    // 单品补建与批量选品共享渠道锁，覆盖首次插入到事务提交的整个窗口。
    private static final String VOUCHER_LOCK = "'platform:spu:voucher:' + #channelId";

    private final PlatformSupplierDAO supplierDAO;
    private final SpuDomain spuDomain;
    private final SpuService spuService;
    private final PlatformSpuDAO platformSpuDAO;
    private final StoreGoodsFacade storeGoodsFacade;
    private final AccountConfigFacade accountConfigFacade;
    private final PlatformSpuAuditService auditService;
    private final TenantChannelPolicy tenantChannelPolicy;
    private final SupplierDomain supplierDomain;

    /**
     * 查询当前渠道供应商待审核商品
     *
     * @param channelId 开放平台认证的渠道账号 ID
     * @param request   分页与商品筛选条件
     * @return 待审核商品分页
     */
    public Page<ApiSpuDetailVO> supplierPendingPage(Long channelId, SpuPageReq request) {
        return withChannel(channelId, () -> {
            List<Long> supplierIds = supplierDAO.selectIdsByChannelId(channelId);
            if (CollUtil.isEmpty(supplierIds)) {
                return emptyPage(request);
            }

            SpuQuery query = pageQuery(request);
            query.setAccountIdList(supplierIds);
            query.setIdList(request.getSpuIdList());
            query.setAuditState(AuditEnum.State.AUDITING);
            Page<SpuVO> source = spuDomain.querySpuPage(query);
            List<ApiSpuDetailVO> details = source.getRecords().stream().map(this::pendingDetail).toList();
            fillIndustries(details, supplierIds);
            return toDetailPage(source, details);
        });
    }

    /**
     * 查询当前渠道自有供应商商品和授权商品
     *
     * <p>授权商品通过渠道绑定的市场关联</p>
     *
     * @param channelId 开放平台认证的渠道账号 ID
     * @param request   分页与商品筛选条件
     * @return 可选商品分页
     */
    public Page<ApiSpuDetailVO> supplierPage(Long channelId, SpuPageReq request) {
        return withChannel(channelId, () -> {
            List<Long> supplierIds = supplierDAO.selectIdsByChannelId(channelId);
            Page<PlatformSpuDO> source = selectEligibleSpus(channelId, supplierIds, request, request.getSpuIdList());
            List<ApiSpuDetailVO> details = source.getRecords().stream()
                    .map(spuDO -> {
                        SpuVO spu = spuService.spuVO(spuDO.getId(), false);
                        if (spu == null) {
                            return null;
                        }
                        return purchaseDetail(spu, purchasePrice(spuDO, supplierIds));
                    })
                    .filter(Objects::nonNull)
                    .toList();
            fillIndustries(details, supplierIds);
            markSelected(channelId, details);
            return toDetailPage(source, details);
        });
    }

    /**
     * A 侧审核通过同步到平台
     *
     * <p>SCM 入口完成渠道审核后调用，平台侧复用本地初审并发布到渠道专属市场。</p>
     *
     * @param channelId  开放平台认证的渠道账号 ID
     * @param supplierId 供应商账号 ID
     * @param spuId      SPU ID
     * @param skuSalePriceMap 渠道侧调整的 SKU 销售价
     * @return 是否处理成功
     */
    public Boolean approveSupplierSpu(Long channelId, Long supplierId, Long spuId,
                                      Map<Long, String> skuSalePriceMap) {
        withChannel(channelId, () -> {
            PlatformSpuDO platformSpu = requireOwnedSpu(channelId, supplierId, spuId);
            if (platformSpu.getAuditState() != AuditEnum.State.SUCCESS) {
                auditService.firstPass(spuId, skuSalePriceMap);
            }
        });
        return Boolean.TRUE;
    }

    /**
     * A 侧审核拒绝同步到平台
     *
     * @param channelId  开放平台认证的渠道账号 ID
     * @param supplierId 供应商账号 ID
     * @param spuId      SPU ID
     * @param reason     拒绝原因
     * @return 是否处理成功
     */
    public Boolean rejectSupplierSpu(Long channelId, Long supplierId, Long spuId, String reason) {
        withChannel(channelId, () -> {
            PlatformSpuDO platformSpu = requireOwnedSpu(channelId, supplierId, spuId);
            if (platformSpu.getAuditState() != AuditEnum.State.FAIL) {
                auditService.firstReject(spuId, reason);
            }
        });
        return Boolean.TRUE;
    }

    /**
     * A 侧审核通过后创建 P 侧零利润铺货记录
     *
     * <p>销售价直接取渠道销售价，利润为 0；记录默认不上架，仅用于订单统一对接
     * storeGoods 与模板装修。</p>
     *
     * @param channelId  开放平台认证的渠道账号 ID
     * @param supplierId 供应商账号 ID
     * @param spuId      SPU ID
     * @return 是否处理成功
     */
    @DistributedLock(key = VOUCHER_LOCK, leaseTime = -1)
    @Transactional(rollbackFor = Exception.class)
    public Boolean createZeroProfitStoreGoods(Long channelId, Long supplierId, Long spuId) {
        withChannel(channelId, () -> {
            PlatformSpuDO spu = requireOwnedSpu(channelId, supplierId, spuId);
            ThrowsException.isTrue(spu.getAuditState() != AuditEnum.State.SUCCESS, SpuErrorCode.AUDIT_STATE);
            createVouchers(channelId, List.of(supplierId), List.of(spuId));
        });
        return Boolean.TRUE;
    }

    /**
     * 同步 A 侧审核通过的商品修改
     *
     * @param channelId 开放平台认证的渠道账号 ID
     * @param request   修改同步请求
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public Boolean syncSupplierSpuEdit(Long channelId, SupplierSpuEditReq request) {
        withChannel(channelId, () -> {
            PlatformSpuDO current = requireOwnedSpu(channelId, request.getSupplierId(), request.getSpuId());
            ThrowsException.isTrue(current.getAuditState() != AuditEnum.State.SUCCESS, SpuErrorCode.AUDIT_STATE);
            ThrowsException.isNull(request.getSpu(), BaseErrorCode.PARAM, "商品数据不能为空");
            SpuDTO spu = request.getSpu();
            spu.setAuditState(null);
            spu.setPlatformAuditFlag(null);
            spu.setLastRefuseReason(null);
            spu.setAuditPassTime(null);
            spu.setId(request.getSpuId());
            spu.setAccountId(request.getSupplierId());
            spu.setSupplierId(request.getSupplierId());
            spu.setCode(null);
            if (spu.getSkuList() != null) {
                spu.getSkuList().forEach(sku -> sku.setCode(null));
            }
            if (SpuEnum.OperateTarget.SPU_STATE == request.getOperateTarget()) {
                boolean enable = SpuEnum.State.SALE == spu.getState();
                spuDomain.spuUp(enable ? CommonEnum.YesOrNo.YES : CommonEnum.YesOrNo.NO,
                        List.of(request.getSpuId()));
            } else {
                spu.setState(null);
                spuDomain.spuUpdate(spu);
            }
            platformSpuDAO.resetPlatformAudit(request.getSpuId());
        });
        return Boolean.TRUE;
    }

    private PlatformSpuDO requireOwnedSpu(Long channelId, Long supplierId, Long spuId) {
        ThrowsException.isTrue(supplierId == null || !supplierDAO.selectIdsByChannelId(channelId).contains(supplierId),
                BaseErrorCode.NO_AUTH, "供应商不属于当前渠道");
        PlatformSpuDO spu = platformSpuDAO.selectById(spuId);
        ThrowsException.isTrue(spu == null || !supplierId.equals(spu.getAccountId()),
                BaseErrorCode.NODATA, "SPU 不存在");
        return spu;
    }

    /**
     * 将商品加入当前渠道的选品
     *
     * @param channelId 开放平台认证的渠道账号 ID
     * @param request   商品 SPU ID 集合
     */
    @DistributedLock(key = VOUCHER_LOCK, leaseTime = -1)
    @Transactional(rollbackFor = Exception.class)
    public void select(Long channelId, SpuSelectReq request) {
        withChannel(channelId, () -> {
            List<Long> supplierIds = supplierDAO.selectIdsByChannelId(channelId);
            ThrowsException.isTrue(CollUtil.isEmpty(request.getSpuIdList()), BaseErrorCode.PARAM, "商品不能为空");
            List<Long> requestedIds = request.getSpuIdList().stream()
                    .map(Long::valueOf)
                    .distinct()
                    .toList();
            createVouchers(channelId, supplierIds, requestedIds);
        });
    }

    // 下单与运费入口已校验签名渠道的租户身份，按原始 SKU 批量复核当前采购资格。
    void requirePurchasableSkus(Long channelId, List<Long> skuIds) {
        ThrowsException.isTrue(CollUtil.isEmpty(skuIds) || skuIds.stream().anyMatch(Objects::isNull),
                BaseErrorCode.PARAM, "订单商品不能为空");
        SkuQuery query = new SkuQuery();
        query.setIdList(skuIds.stream().distinct().toList());
        List<SkuVO> skus = spuDomain.skuVOList(query);
        var missing = new HashSet<>(query.getIdList());
        for (SkuVO sku : skus) {
            boolean requested = missing.remove(sku.getId());
            ThrowsException.isTrue(!requested || sku.getSpuId() == null, BaseErrorCode.NO_AUTH, "订单商品无效");
        }
        ThrowsException.isTrue(!missing.isEmpty(), BaseErrorCode.NO_AUTH, "订单商品无效");
        List<Long> spuIds = skus.stream().map(SkuVO::getSpuId).distinct().toList();
        List<Long> supplierIds = supplierDAO.selectIdsByChannelId(channelId);
        requireEligibleSpus(channelId, supplierIds, spuIds).forEach(spu -> purchasePrice(spu, supplierIds));
    }

    private List<PlatformSpuDO> requireEligibleSpus(Long channelId, List<Long> supplierIds, List<Long> requestedIds) {
        List<PlatformSpuDO> eligible = selectEligibleSpus(channelId, supplierIds, null, requestedIds).getRecords();
        var missing = new HashSet<>(requestedIds);
        eligible.forEach(spu -> missing.remove(spu.getId()));
        ThrowsException.isTrue(!missing.isEmpty() || eligible.size() != requestedIds.size(), BaseErrorCode.NO_AUTH,
                "存在不属于当前渠道的商品");
        return eligible;
    }

    private void createVouchers(Long channelId, List<Long> supplierIds, List<Long> requestedIds) {
        List<PlatformSpuDO> eligible = requireEligibleSpus(channelId, supplierIds, requestedIds);
        List<StoreGoodsZeroProfitRpcReq> vouchers = eligible.stream().map(spu -> {
            StoreGoodsZeroProfitRpcReq req = new StoreGoodsZeroProfitRpcReq();
            req.setChannelId(channelId);
            req.setSpuId(spu.getId());
            req.setPurchasePrice(purchasePrice(spu, supplierIds));
            return req;
        }).toList();
        vouchers.forEach(storeGoodsFacade::createZeroProfitStoreGoods);
    }

    /** 自有专属商品按各 SKU 渠道价采购，授权商品必须有已复审的统一平台价。 */
    private Money purchasePrice(PlatformSpuDO spu, List<Long> supplierIds) {
        if (CollUtil.contains(supplierIds, spu.getAccountId())) {
            return null;
        }
        Money price = spu.getPlatformSalePrice();
        ThrowsException.isTrue(spu.getPlatformAuditFlag() != CommonEnum.YesOrNo.YES
                || price == null || price.getCent() <= 0, BaseErrorCode.NO_AUTH, "商品未通过平台定价审核");
        return price;
    }

    // OpenAPI 的归属由签名渠道限定，避免入口域名影响 SQL 和上下架切面。退出时恢复原上下文。
    private <T> T withChannel(Long channelId, java.util.function.Supplier<T> action) {
        ThrowsException.isNull(channelId, BaseErrorCode.NO_AUTH, "开放平台账号无效");
        return TenantContext.callIgnore(() -> {
            TenantContext.set(null);
            ThrowsException.isTrue(!tenantChannelPolicy.isTenantChannel(channelId), BaseErrorCode.NO_AUTH,
                    "渠道账号未关联有效租户");
            return action.get();
        });
    }

    private void withChannel(Long channelId, Runnable action) {
        withChannel(channelId, () -> {
            action.run();
            return null;
        });
    }

    private SpuQuery pageQuery(SpuPageReq request) {
        SpuQuery query = new SpuQuery();
        query.reset(request);
        query.setName(request.getName());
        query.setCategoryId(request.getCategoryId());
        return query;
    }

    private Page<PlatformSpuDO> selectEligibleSpus(Long channelId, List<Long> supplierIds,
                                                    SpuPageReq request, List<Long> requestedIds) {
        Page<PlatformSpuDO> page = request == null
                ? new Page<>(1, Math.max(requestedIds.size(), 1))
                : new Page<>(request.getPageNo(), request.getPageSize());
        ChannelConfigRes config = accountConfigFacade.queryChannelConfig(ChannelConfigRpcQuery.of(channelId));
        ChannelEnum.PalletScope palletScope = config == null ? null : config.getPalletScope();
        ThrowsException.isTrue(palletScope == null || !palletScope.tenantOnly(), BaseErrorCode.NO_AUTH,
                "渠道未配置有效的租户选品范围");
        boolean includeAuthorized = palletScope == ChannelEnum.PalletScope.BIND_ALL_MARKET;
        if (!includeAuthorized && CollUtil.isEmpty(supplierIds)) {
            return page;
        }
        LambdaQueryWrapper<PlatformSpuDO> wrapper = new LambdaQueryWrapper<PlatformSpuDO>()
                .eq(PlatformSpuDO::getDelFlag, 0)
                .eq(PlatformSpuDO::getState, SpuEnum.State.SALE)
                .eq(PlatformSpuDO::getAuditState, AuditEnum.State.SUCCESS)
                // 授权市场只扩展已有专属市场的渠道，授权商品本身无需同时进入专属市场。
                .exists(includeAuthorized, """
                        SELECT 1 FROM market_relation ec
                        JOIN market em ON em.id = ec.market_id AND em.del_flag = 0
                        WHERE ec.target_id = {0} AND ec.relation_type = {1} AND em.market_type = {2}
                        """, channelId, GoodsRelationEnum.GoodsRelation.MARKET_CHANNEL.getCode(),
                        MarketEnum.MarketTypeEnum.EXCLUSIVE.getCode())
                .and(scope -> {
                    if (CollUtil.isNotEmpty(supplierIds)) {
                        scope.and(own -> {
                            own.in(PlatformSpuDO::getAccountId, supplierIds);
                            requireMarket(own, channelId, MarketEnum.MarketTypeEnum.EXCLUSIVE);
                        });
                    }
                    if (includeAuthorized) {
                        scope.or(market -> {
                            market.eq(PlatformSpuDO::getPlatformAuditFlag, CommonEnum.YesOrNo.YES)
                                    .gt(PlatformSpuDO::getPlatformSalePrice, Money.ZERO)
                                    .notIn(CollUtil.isNotEmpty(supplierIds), PlatformSpuDO::getAccountId, supplierIds);
                            requireMarket(market, channelId, MarketEnum.MarketTypeEnum.AUTHORIZED);
                        });
                    }
                })
                .like(request != null && request.getName() != null,
                        PlatformSpuDO::getName, request == null ? null : request.getName())
                .eq(request != null && request.getCategoryId() != null,
                        PlatformSpuDO::getCategoryId, request == null ? null : request.getCategoryId())
                .in(CollUtil.isNotEmpty(requestedIds), PlatformSpuDO::getId, requestedIds);
        return platformSpuDAO.selectPage(page, wrapper);
    }

    private void requireMarket(LambdaQueryWrapper<PlatformSpuDO> scope, Long channelId,
                               MarketEnum.MarketTypeEnum type) {
        scope.exists("""
                SELECT 1 FROM market_relation c
                JOIN market_relation g ON g.market_id = c.market_id
                JOIN market m ON m.id = c.market_id AND m.del_flag = 0
                WHERE c.relation_type = {1} AND c.target_id = {0}
                  AND g.relation_type = {2} AND g.target_id = spu.id
                  AND m.market_type = {3}
                """, channelId, GoodsRelationEnum.GoodsRelation.MARKET_CHANNEL.getCode(),
                GoodsRelationEnum.GoodsRelation.MARKET_GOODS.getCode(), type.getCode());
    }

    private Page<ApiSpuDetailVO> emptyPage(SpuPageReq request) {
        return new Page<>(request.getPageNo(), request.getPageSize());
    }

    private Page<ApiSpuDetailVO> toDetailPage(Page<?> source, List<ApiSpuDetailVO> records) {
        Page<ApiSpuDetailVO> result = new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        result.setRecords(records);
        return result;
    }

    /** 自有商品保留供应商供货价与 A 初审售价。只有授权商品使用平台价隐藏上游价格。 */
    private ApiSpuDetailVO purchaseDetail(SpuVO source, Money platformPrice) {
        ApiSpuDetailVO detail = toDetail(source, TransferUtils.transfer(source, ApiSpuVO.class));
        if (platformPrice == null) {
            return detail;
        }
        ApiSpuVO spu = detail.getSpu();
        spu.setAuthorized(true);
        spu.setSalePrice(platformPrice);
        spu.setSalePriceBegan(platformPrice);
        spu.setSalePriceEnd(platformPrice);
        spu.setSupplierPriceBegan(platformPrice);
        spu.setSupplierPriceEnd(platformPrice);
        for (ApiSkuVO sku : detail.getSkuList()) {
            sku.setSalePrice(platformPrice);
            sku.setSupplyPrice(platformPrice);
        }
        return detail;
    }

    private ApiSpuDetailVO pendingDetail(SpuVO source) {
        PendingSpuVO spu = TransferUtils.transfer(source, PendingSpuVO.class);
        var expand = source.getExpand();
        if (expand != null) {
            spu.setAccountName(expand.getAccountName());
            spu.setMarketPriceBegan(expand.getMarketPriceBegan());
            spu.setMarketPriceEnd(expand.getMarketPriceEnd());
            if (Money.isNull(spu.getMarketPrice())) {
                spu.setMarketPrice(expand.getMarketPriceBegan());
            }
            if (Money.isNull(spu.getSalePrice())) {
                spu.setSalePrice(expand.getSalePriceBegan());
            }
        }
        return toDetail(source, spu);
    }

    private ApiSpuDetailVO toDetail(SpuVO source, ApiSpuVO spu) {
        spu.setFreightTemplateId(source.getFreightTemplateId());
        spu.setFreightTemplate(source.getFreightTemplate());
        spu.setAuthorized(false);
        spu.setSaleState(CommonEnum.YesOrNo.getByBool(source.getState() == SpuEnum.State.SALE));
        spu.setSaleAttributeList(TransferUtils.transfers(
                source.getSpuSaleAttributeList(), ApiSpuAttributeVO.class));
        spu.setParamAttributeList(TransferUtils.transfers(
                source.getSpuParamAttributeList(), ApiSpuAttributeVO.class));
        if (source.getExpand() != null) {
            spu.setCategoryName(source.getExpand().getCategoryName());
            spu.setBrandName(source.getExpand().getBrandName());
            spu.setSupplierPriceBegan(source.getExpand().getSupplierPriceBegan());
            spu.setSupplierPriceEnd(source.getExpand().getSupplierPriceEnd());
            spu.setSalePriceBegan(source.getExpand().getSalePriceBegan());
            spu.setSalePriceEnd(source.getExpand().getSalePriceEnd());
        }
        List<ApiSkuVO> skuList = CollUtil.emptyIfNull(source.getSkuList()).stream()
                .map(this::toSku)
                .toList();
        ApiSpuDetailVO detail = new ApiSpuDetailVO();
        detail.setSpu(spu);
        detail.setSkuList(skuList);
        detail.setChoose(Boolean.FALSE);
        return detail;
    }

    /** 行业只随本渠道自有供应商展示，不向授权市场披露其他供应商的经营范围。 */
    private void fillIndustries(List<ApiSpuDetailVO> details, List<Long> supplierIds) {
        if (CollUtil.isEmpty(supplierIds)) {
            return;
        }
        var ids = details.stream().map(ApiSpuDetailVO::getSpu).map(ApiSpuVO::getAccountId)
                .filter(Objects::nonNull).filter(supplierIds::contains).distinct().toList();
        if (ids.isEmpty()) {
            return;
        }
        Map<Long, String> names = new java.util.HashMap<>();
        for (SupplierDTO supplier : supplierDomain.listByIds(ids)) {
            names.put(supplier.getId(), supplier.getIndustryName());
        }
        details.forEach(detail -> detail.getSpu().setIndustryName(names.get(detail.getSpu().getAccountId())));
    }

    private void markSelected(Long channelId, List<ApiSpuDetailVO> details) {
        List<Long> spuIds = details.stream()
                .map(ApiSpuDetailVO::getSpu)
                .filter(Objects::nonNull)
                .map(ApiSpuVO::getId)
                .filter(Objects::nonNull)
                .toList();
        if (spuIds.isEmpty()) {
            return;
        }
        List<Long> selectedIds = storeGoodsFacade.purchaseVoucherSpuIds(
                ChannelGoodsRpcQuery.of(channelId, spuIds));
        for (ApiSpuDetailVO detail : details) {
            Long spuId = detail.getSpu() == null ? null : detail.getSpu().getId();
            detail.setChoose(spuId != null && selectedIds.contains(spuId));
        }
    }

    private ApiSkuVO toSku(SkuVO source) {
        ApiSkuVO sku = TransferUtils.transfer(source, ApiSkuVO.class);
        sku.setSaleAttribute(TransferUtils.transfers(source.getSaleAttribute(), ApiSkuSaleAttributeVO.class));
        if (source.getExpand() != null) {
            sku.setSalesStatus(source.getExpand().getSalesStatus());
        }
        return sku;
    }

    /**
     * 查询自有供应商及已有采购凭证的授权供应商的订单结算配置
     *
     * @param channelId   渠道账号 ID
     * @param supplierIds 供应商账号 ID 集合
     * @return 按请求顺序排列的结算配置，未配置时保留空配置
     */
    public List<SettlementConfigOutVO> settlementConfigs(Long channelId, List<Long> supplierIds) {
        return withChannel(channelId, () -> {
            ThrowsException.isTrue(CollUtil.isEmpty(supplierIds) || supplierIds.stream().anyMatch(Objects::isNull),
                    BaseErrorCode.PARAM, "供应商账号不能为空");
            var ids = supplierIds.stream().distinct().toList();
            requireSupplierAccess(channelId, ids);
            Map<Long, SettlementConfigVO> configs = new HashMap<>();
            for (var supplier : supplierDomain.listByIds(ids)) {
                var source = supplier.getPeriodSetConfig();
                if (source != null) {
                    var config = new SettlementConfigVO();
                    config.setOrderType(source.getOrderType());
                    config.setOrderTypeDay(source.getOrderTypeDay());
                    config.setDataType(source.getDataType());
                    config.setDataOne(source.getDataOne());
                    config.setDataTow(source.getDataTow());
                    configs.put(supplier.getId(), config);
                }
            }
            return supplierIds.stream().map(id -> {
                var result = new SettlementConfigOutVO();
                result.setId(id);
                result.setConfig(configs.get(id));
                return result;
            }).toList();
        });
    }

    private void requireSupplierAccess(Long channelId, List<Long> ids) {
        var owned = new HashSet<>(supplierDAO.selectIdsByChannelId(channelId));
        var external = ids.stream().filter(id -> !owned.contains(id)).toList();
        if (!external.isEmpty()) {
            var products = platformSpuDAO.supplierProducts(external);
            var spuIds = products.stream().map(PlatformSpuDO::getId).toList();
            ThrowsException.isTrue(spuIds.isEmpty(), BaseErrorCode.NO_AUTH, "渠道未采购该供应商商品");
            var vouchers = new HashSet<>(storeGoodsFacade.purchaseVoucherSpuIds(ChannelGoodsRpcQuery.of(channelId, spuIds)));
            products.stream().filter(spu -> vouchers.contains(spu.getId())).map(PlatformSpuDO::getAccountId)
                    .forEach(owned::add);
            ThrowsException.isTrue(!owned.containsAll(ids), BaseErrorCode.NO_AUTH, "渠道未采购该供应商商品");
        }
    }

    private SupplierDTO requireSupplier(Long channelId, Long supplierId) {
        ThrowsException.isNull(supplierId, BaseErrorCode.PARAM, "供应商账号不能为空");
        requireSupplierAccess(channelId, List.of(supplierId));
        var supplier = supplierDomain.getById(supplierId);
        ThrowsException.isNull(supplier, BaseErrorCode.NODATA, "供应商不存在");
        return supplier;
    }

    /**
     * 查询渠道可访问的供应商详情
     *
     * @param channelId  渠道账号 ID
     * @param supplierId 供应商账号 ID
     * @return 供应商基本信息
     */
    public SupplierDetailRes supplierDetail(Long channelId, Long supplierId) {
        return withChannel(channelId, () -> {
            var supplier = requireSupplier(channelId, supplierId);
            var detail = new SupplierDetailRes();
            detail.setId(supplier.getId());
            detail.setName(supplier.getName());
            detail.setState(supplier.getState());
            return detail;
        });
    }

    /**
     * 查询供应商退货收件信息
     *
     * @param channelId  渠道账号 ID
     * @param supplierId 供应商账号 ID
     * @return 供应商退货信息，未配置时收件地址为空
     */
    public SupplierRefundVO refundAddress(Long channelId, Long supplierId) {
        return withChannel(channelId, () -> {
            var supplier = requireSupplier(channelId, supplierId);
            var result = new SupplierRefundVO();
            result.setId(supplier.getId());
            String address = supplier.getReceiveAddress();
            if (address != null && !address.isBlank()) {
                result.setReceiveAddressVO(JSON.parseObject(address, ReceiveAddressOutVO.class));
            }
            return result;
        });
    }
}
