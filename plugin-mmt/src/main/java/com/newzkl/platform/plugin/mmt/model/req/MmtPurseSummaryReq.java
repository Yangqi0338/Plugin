package com.newzkl.platform.plugin.mmt.model.req;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * MMT 钱包科目汇总查询入参
 */
@Data
public class MmtPurseSummaryReq {

    /**
     * 钱包科目
     */
    @NotNull(message = "钱包科目不能为空")
    private PurseEnum.Type purseType;
}
