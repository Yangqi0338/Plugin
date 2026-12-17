package com.newzkl.platform.plugin.bi.model.dto;

import lombok.Builder;
import lombok.Data;

import java.io.Serializable;

/**
 * 知链数据展示策略块配置 DTO
 *
 * <p>一行 = 页面上部/下部一块的触发节奏配置;
 * 触发时从该块启用项中随机抽 randomCount 个按各自增长值累加</p>
 */
@Data
@Builder
public class HomePageBlockConfigDTO implements Serializable {

    /**
     * 块存储码
     *
     * @ext HomePageTypeEnum.Block code(TOP/BOTTOM/FOOTER)
     */
    private String block;

    /**
     * 触发间隔秒数
     */
    private Integer intervalSeconds;

    /**
     * 每次随机增长的数据类型个数
     */
    private Integer randomCount;
}
