package com.newzkl.platform.plugin.mmt.model.req;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * MMT 余额与 CCI币账户用户列表分页查询入参
 */
@Data
public class MmtPurseUserQuery {

    /**
     * 钱包科目
     */
    @NotNull(message = "钱包科目不能为空")
    private PurseEnum.Type purseType;

    /**
     * 会员ID
     */
    private Long accountId;

    /**
     * 会员昵称
     */
    private String nickname;

    /**
     * 当前页
     */
    private Integer pageNo;

    /**
     * 每页数量
     */
    private Integer pageSize;
}
