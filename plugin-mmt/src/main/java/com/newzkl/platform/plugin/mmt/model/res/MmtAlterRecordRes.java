package com.newzkl.platform.plugin.mmt.model.res;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * MMT 全量动账记录分页行
 */
@Data
public class MmtAlterRecordRes {

    /**
     * 客户id
     */
    private Long accountId;

    /**
     * 客户名称
     */
    private String accountName;

    /**
     * 客户头像
     */
    private String accountHead;

    /**
     * 客户类型
     */
    private PurseEnum.User accountType;

    /**
     * 钱包科目
     */
    private PurseEnum.Type purseType;

    /**
     * 变动类型
     */
    private PurseEnum.AlterType alterType;

    /**
     * 进出方向
     */
    private EarningsEnum.PurseAlterTypeEnum earningAlterType;

    /**
     * 金额
     */
    private Money amount;

    /**
     * 商品位个数
     */
    private Integer seatNum;

    /**
     * 算力值
     */
    private Long computingNum;

    /**
     * 上链次数
     */
    private Integer timesNum;

    /**
     * 关联记录id
     */
    private Long joinRecordId;

    /**
     * 关联记录键
     */
    private String joinRecordKey;

    /**
     * 备注
     */
    private String remark;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
