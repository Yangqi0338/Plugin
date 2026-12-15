package com.newzkl.platform.plugin.platform.infrastructure.dao;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSpuDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * SPU (总平台视角) DAO
 *
 * @author KC
 */
@Mapper
public interface PlatformSpuDAO extends BaseMapper<PlatformSpuDO> {

    /** 初审或商品变更后清除旧复审结果。 */
    default void resetPlatformAudit(Long spuId, AuditEnum.State state) {
        update(null, new LambdaUpdateWrapper<PlatformSpuDO>()
                .eq(PlatformSpuDO::getId, spuId)
                .set(PlatformSpuDO::getPlatformAuditState, state)
                .set(PlatformSpuDO::getPlatformAuditReason, null)
                .set(PlatformSpuDO::getPlatformAuditFlag, CommonEnum.YesOrNo.NO));
    }
}
