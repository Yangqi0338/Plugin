package com.newzkl.platform.plugin.scm.model;

import lombok.Data;

/**
 * 货盘分类查询条件
 *
 * <p>对应 platform openapi 分类查询</p>
 *
 * @author KC
 */
@Data
public class PalletCategoryQuery {

    /** 父 ID (0 或不传表示查询所有分类) */
    private Long pid;
}
