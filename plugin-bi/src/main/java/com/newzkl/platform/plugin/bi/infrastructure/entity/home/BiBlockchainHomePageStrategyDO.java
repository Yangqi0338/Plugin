package com.newzkl.platform.plugin.bi.infrastructure.entity.home;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

/**
 * 知链数据展示策略项 DO
 *
 * <p>一行 = 一个数据类型的演示增长策略; demoValue 为运行态累计值, 由增长任务持续累加,
 * 后台保存以提交值覆盖为新的当前值</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("bi_blockchain_home_page_strategy")
public class BiBlockchainHomePageStrategyDO extends BaseDO {

    /**
     * 策略块
     *
     * @ext HomePageTypeEnum.Block code(TOP/BOTTOM/FOOTER)
     */
    private String block;

    /**
     * 数据类型
     *
     * @ext HomePageTypeEnum name 存储, 全表唯一
     */
    @Index(type = IndexTypeEnum.UNIQUE)
    private String typeCode;

    /**
     * 启用状态
     *
     * @ext true 参与随机增长, false 仅展示不增长
     */
    private Boolean enabled;

    /**
     * 当前累计演示值
     */
    private Long demoValue;

    /**
     * 单次增长值
     */
    private Integer growthValue;

    /**
     * 排序号
     */
    private Integer sort;
}
