package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import lombok.Data;
import lombok.EqualsAndHashCode;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;

/** 主体统计宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class ParticipantTypeFieldsDO extends BIBaseDO {

    /** 主体类型码(见 {@link com.newzkl.platform.plugin.bi.model.enums.BiParticipantType}) */
    protected Integer participantType;

    /** 主体数 */
    protected Integer participantCount;
}
