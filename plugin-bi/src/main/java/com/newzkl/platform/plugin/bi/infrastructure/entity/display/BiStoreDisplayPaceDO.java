package com.newzkl.platform.plugin.bi.infrastructure.entity.display;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 门店展示配置累加节奏 DO
 *
 * <p>单行 = 累加任务的触发节奏配置, 每 intervalSeconds 秒从启用指标中
 * 随机抽 randomCount 个按各自累加值增长</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("bi_store_display_pace")
public class BiStoreDisplayPaceDO extends BaseDO {

    /**
     * 触发间隔秒数
     */
    private Integer intervalSeconds;

    /**
     * 每次随机累加的数据指标个数
     */
    private Integer randomCount;
}
