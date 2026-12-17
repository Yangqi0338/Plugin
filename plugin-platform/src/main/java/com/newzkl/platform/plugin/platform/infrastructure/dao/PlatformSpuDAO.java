package com.newzkl.platform.plugin.platform.infrastructure.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSpuDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * SPU (总平台视角) DAO
 *
 * @author KC
 */
@Mapper
public interface PlatformSpuDAO extends BaseMapper<PlatformSpuDO> {

    /**
     * 查询已复审且平台定价完整的授权市场候选商品
     *
     * @param ids 商品 ID 集合
     * @param approved 平台复审通过标记
     * @return 允许加入授权市场的商品 ID
     */
    List<Long> authorizedMarketSpuIds(@Param("ids") List<Long> ids, @Param("approved") CommonEnum.YesOrNo approved);

    /**
     * 商品规格定价
     *
     * @param id                SKU ID
     * @param salePrice         渠道销售价
     * @param platformSalePrice 平台销售价，未定价时为空
     */
    record SkuPrice(Long id, Money salePrice, Money platformSalePrice) {}

    /**
     * 查询待定价商品的全部有效规格并锁定价格
     *
     * @param spuId 商品 ID
     * @return 按 SKU ID 升序排列的规格价格
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SkuPrice> lockSkuPrices(@Param("spuId") Long spuId);

    /**
     * 查询已设置平台价的有效规格
     *
     * @param ids 非空商品 ID 集合
     * @return 规格价格列表
     */
    List<SkuPrice> listSkuPrices(@Param("ids") Collection<Long> ids);

    /**
     * 查询商品的规格平台价
     *
     * @param spuIds 商品 ID 集合
     * @return 按 SKU ID 索引的平台销售价，仅包含已定价规格
     */
    default Map<Long, Money> skuPrices(Collection<Long> spuIds) {
        if (spuIds == null || spuIds.isEmpty()) {
            return Map.of();
        }
        return listSkuPrices(spuIds).stream().collect(Collectors.toMap(SkuPrice::id, SkuPrice::platformSalePrice));
    }

    /**
     * 设置有效规格的平台销售价
     *
     * @param spuId 商品 ID
     * @param id    SKU ID
     * @param price 不低于渠道价的平台销售价
     * @return 更新的规格数量
     */
    int updateSkuPrice(@Param("spuId") Long spuId, @Param("id") Long id, @Param("price") Money price);

    /**
     * 已绑定渠道的客户商品范围
     */
    String CUSTOMER_SCOPE = "tenant_id IN (SELECT id FROM tenant WHERE del_flag = 0 AND channel_id > 0)";

    /**
     * 查询符合平台复审条件的客户商品
     *
     * @param spuId 商品 ID
     * @return 客户商品，不符合条件时为空
     */
    default PlatformSpuDO selectReview(Long spuId) {
        return selectOne(new LambdaQueryWrapper<PlatformSpuDO>()
                .eq(PlatformSpuDO::getId, spuId)
                .eq(PlatformSpuDO::getAuditState, AuditEnum.State.SUCCESS)
                .eq(PlatformSpuDO::getIdentity, AccountEnum.Identity.SUPPLIER)
                .eq(PlatformSpuDO::getChannelType, SpuEnum.ChannelType.SELECTION)
                .apply(CUSTOMER_SCOPE));
    }

    /**
     * 通过客户商品复审
     *
     * @param spuId         商品 ID
     * @param platformPrice 最低规格平台价
     * @return 通过复审的商品数量
     */
    default int approveReview(Long spuId, Money platformPrice) {
        return update(null, new LambdaUpdateWrapper<PlatformSpuDO>()
                .eq(PlatformSpuDO::getId, spuId)
                .eq(PlatformSpuDO::getAuditState, AuditEnum.State.SUCCESS)
                .eq(PlatformSpuDO::getIdentity, AccountEnum.Identity.SUPPLIER)
                .eq(PlatformSpuDO::getChannelType, SpuEnum.ChannelType.SELECTION)
                .apply(CUSTOMER_SCOPE)
                .and(p -> p.eq(PlatformSpuDO::getPlatformAuditFlag, CommonEnum.YesOrNo.NO)
                        .or().isNull(PlatformSpuDO::getPlatformAuditFlag))
                .and(p -> p.isNull(PlatformSpuDO::getSalePrice).or().le(PlatformSpuDO::getSalePrice, platformPrice))
                .set(PlatformSpuDO::getPlatformSalePrice, platformPrice)
                .set(PlatformSpuDO::getPlatformAuditFlag, CommonEnum.YesOrNo.YES));
    }

    /**
     * 重置商品的平台复审状态
     *
     * @param spuId 商品 ID
     */
    default void resetPlatformAudit(Long spuId) {
        update(null, new LambdaUpdateWrapper<PlatformSpuDO>()
                .eq(PlatformSpuDO::getId, spuId)
                .set(PlatformSpuDO::getPlatformAuditFlag, CommonEnum.YesOrNo.NO));
    }

    /**
     * 查询供应商商品的归属信息
     *
     * @param supplierIds 供应商账号 ID 集合
     * @return 商品 ID 及所属供应商账号 ID
     */
    default List<PlatformSpuDO> supplierProducts(List<Long> supplierIds) {
        if (supplierIds.isEmpty()) {
            return List.of();
        }
        return selectList(new LambdaQueryWrapper<PlatformSpuDO>()
                .select(PlatformSpuDO::getId, PlatformSpuDO::getAccountId)
                .in(PlatformSpuDO::getAccountId, supplierIds));
    }
}
