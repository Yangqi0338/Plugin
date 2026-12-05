package com.newzkl.platform.plugin.wxapp.action.cmd;

import com.newzkl.platform.base.common.ddd.model.enums.goods.RecommendEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 推荐位列表查询命令
 */
@Data
public class RecommendCmd {
    /**
     * 推荐位类型
     */
    @NotNull
    private RecommendEnum.Type type;
}