package com.newzkl.platform.plugin.bi.model.dto;

import lombok.Builder;
import lombok.Data;

import java.io.Serializable;

/**
 * 门店展示配置累加节奏 DTO
 *
 * <p>单行 = 累加任务的触发节奏配置, 每 intervalSeconds 秒从启用指标中
 * 随机抽 randomCount 个按各自增长值累加演示值</p>
 *
 * @author noah
 */
@Data
@Builder
public class StoreDisplayPaceDTO implements Serializable {

    /**
     * 触发间隔秒数
     */
    private Integer intervalSeconds;

    /**
     * 每次随机累加的数据指标个数
     */
    private Integer randomCount;
}
