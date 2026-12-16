package com.newzkl.platform.plugin.openapi.platform.model;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 渠道初审专用商品快照，价格沿用供应商提交的 SKU 统计口径。 */
@Getter
@Setter
public class PendingSpuVO extends ApiSpuVO {

    /** 供应商名称快照 */
    private String accountName;
    /** P 侧商品创建时间 */
    private LocalDateTime createTime;
    /** P 侧商品更新时间 */
    private LocalDateTime updateTime;
    /** 最低市场价 */
    private Money marketPrice;
    /** 市场价下限 */
    private Money marketPriceBegan;
    /** 市场价上限 */
    private Money marketPriceEnd;
}
