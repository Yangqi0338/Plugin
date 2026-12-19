package com.newzkl.platform.plugin.mmt.model.req;

import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * MMT 全量动账记录分页查询入参
 */
@Data
public class MmtAlterRecordQuery {

    /**
     * 钱包科目
     */
    @NotNull(message = "钱包科目不能为空")
    private PurseEnum.Type purseType;

    /**
     * 关联业务键
     */
    private String joinRecordKey;

    /**
     * 变动类型列表
     */
    private List<PurseEnum.AlterType> alterTypeList;

    /**
     * 进出方向
     */
    private EarningsEnum.PurseAlterTypeEnum earningAlterType;

    /**
     * 创建开始时间
     */
    private LocalDateTime createStartTime;

    /**
     * 创建结束时间
     */
    private LocalDateTime createEndTime;

    /**
     * 当前页
     */
    private Integer pageNo;

    /**
     * 每页数量
     */
    private Integer pageSize;
}
