package com.newzkl.platform.plugin.platform.infrastructure.dao;

import java.util.List;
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

/**
 * SPU (总平台视角) DAO
 *
 * @author KC
 */
@Mapper
public interface PlatformSpuDAO extends BaseMapper<PlatformSpuDO> {

    /** 客户商品必须归属已绑定渠道的租户，列表、详情、复审写入使用相同范围。 */
    String CUSTOMER_SCOPE = "tenant_id IN (SELECT id FROM tenant WHERE del_flag = 0 AND channel_id > 0)";

    default PlatformSpuDO selectReview(Long spuId) {
        return selectOne(new LambdaQueryWrapper<PlatformSpuDO>()
                .eq(PlatformSpuDO::getId, spuId)
                .eq(PlatformSpuDO::getAuditState, AuditEnum.State.SUCCESS)
                .eq(PlatformSpuDO::getIdentity, AccountEnum.Identity.SUPPLIER)
                .eq(PlatformSpuDO::getChannelType, SpuEnum.ChannelType.SELECTION)
                .apply(CUSTOMER_SCOPE));
    }

    /** 同时校验复审资格和渠道价，防止并发改价或重复通过。 */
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

    /** 初审或商品变更后清除旧复审结果。 */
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
