package com.newzkl.platform.plugin.bi.infrastructure.entity.growth;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.plugin.bi.model.enums.GrowthSceneEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnDefault;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

/**
 * BI 演示数据增长策略项 DO
 *
 * <p>一行 = 一个场景下一个指标/类型的演示增长策略, demoValue 由增长任务持续累加;
 * 知链/门店两套场景统一落本表, 所属块由指标枚举推导不落库, 指标展示名走枚举描述不落库</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("bi_growth_strategy_config")
@TableIndexes({
        @TableIndex(name = "uk_scene_type", type = IndexTypeEnum.UNIQUE, fields = {"scene", "typeCode", "delFlag"},
                comment = "场景内指标唯一(含逻辑删除标记, 删除行 del_flag=NULL 放行允许重插)")
})
public class BiGrowthStrategyDO extends BaseDO {

    /**
     * 增长配置场景
     *
     * @ext 与 type_code 联合唯一, 场景内指标编码独立取值
     */
    @ColumnNotNull
    private GrowthSceneEnum scene;

    /**
     * 指标编码
     *
     * @ext 取场景对应枚举 name(StoreDisplayTypeEnum / HomePageTypeEnum), 场景内唯一
     */
    @ColumnNotNull
    @ColumnType(value = MysqlTypeConstant.VARCHAR, length = 32)
    private String typeCode;

    /**
     * 启用状态
     *
     * @ext true 参与随机增长, false 仅展示不增长
     */
    @ColumnDefault("1")
    private Boolean enabled;

    /**
     * 当前累计演示值
     */
    @ColumnDefault("0")
    private Long demoValue;

    /**
     * 单次增长值
     */
    @ColumnDefault("0")
    private Integer growthValue;

    /**
     * 排序号
     */
    @ColumnDefault("0")
    private Integer sort;
}
