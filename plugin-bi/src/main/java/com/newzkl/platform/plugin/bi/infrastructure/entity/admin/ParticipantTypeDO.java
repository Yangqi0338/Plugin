package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 主体统计宽表(平台端)
 *
 * <p>数字底座「接入经营主体」数据源: 供应商/数字中台/MMT/门店注册创建成功各写一行 +1。
 * 实时表: dws_realtime_admin_participant_type
 * 日表:   dws_day_admin_participant_type</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.ADMIN)
public class ParticipantTypeDO extends ParticipantTypeFieldsDO {
}
