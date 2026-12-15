package com.newzkl.platform.plugin.bi.infrastructure.entity.home;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

/**
 * 知链数据展示策略块配置 DO
 *
 * <p>一行 = 页面上部/下部/底部一块的触发节奏配置, 触发时从该块启用项中
 * 随机抽 randomCount 个按各自增长值累加</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("bi_blockchain_home_page_block_config")
public class BiBlockchainHomePageBlockConfigDO extends BaseDO {

    /**
     * 策略块
     *
     * @ext HomePageTypeEnum.Block code(TOP/BOTTOM/FOOTER), 全表唯一
     */
    @Index(type = IndexTypeEnum.UNIQUE)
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
