package com.newzkl.platform.plugin.scm.model;

import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 货盘 SPU 查询条件
 *
 * <p>对应 platform openapi 的SPU 分页查询</p>
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PalletSpuQuery extends PageQuery {

    /** 外部商品 ID (详情用) */
    private String outSpuId;

    /** SPU_ID 集合 */
    private List<Long> spuIdList;

    /** 商品名称关键字 */
    private String spuName;

    /** 类目 ID */
    private Long categoryId;
}
