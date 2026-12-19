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
 * BI 演示数据增长节奏配置 DO
 *
 * <p>一行 = 一个场景下一个范围的触发节奏配置, 到点后从该场景启用项中随机抽
 * randomCount 个按各自增长值累加; 门店展示 GLOBAL 单行, 知链首页 TOP/BOTTOM/FOOTER 三行</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("bi_growth_pace_config")
@TableIndexes({
        @TableIndex(name = "uk_scene_scope", type = IndexTypeEnum.UNIQUE, fields = {"scene", "scope", "delFlag"},
                comment = "场景内范围唯一(含逻辑删除标记, 删除行 del_flag=NULL 放行允许重插)")
})
public class BiGrowthPaceConfigDO extends BaseDO {

    /**
     * 增长配置场景
     *
     * @ext 与 scope 联合唯一
     */
    @ColumnNotNull
    private GrowthSceneEnum scene;

    /**
     * 范围编码
     *
     * @ext 门店展示固定 GLOBAL; 知链首页取 HomePageTypeEnum.Block code(TOP/BOTTOM/FOOTER)
     */
    @ColumnNotNull
    @ColumnType(value = MysqlTypeConstant.VARCHAR, length = 16)
    private String scope;

    /**
     * 触发间隔秒数
     *
     * @ext 0 或缺行视为未配置不触发(知链侧); 门店侧缺行走仓储默认 3 秒
     */
    @ColumnDefault("3")
    private Integer intervalSeconds;

    /**
     * 每次随机增长的数据项个数
     */
    @ColumnDefault("3")
    private Integer randomCount;
}
