package com.newzkl.platform.plugin.fission.model.res;

import lombok.Data;

import java.util.List;

/**
 * 供应链金融申请情况出参
 *
 * <p>供应商端快态页展示: 垫资代采/应收账款融资各产品类型最新申请态,
 * 固定两类型各一条, 顺序与 {@link ScfFinanceTypeEnum} 枚举序一致</p>
 *
 * @author noah
 */
@Data
public class ScfFinanceApplyStatusRes {

    /**
     * 各产品类型申请状态列表
     */
    private List<ScfFinanceApplyStatusItem> applyStatuses;
}
