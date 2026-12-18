package com.newzkl.platform.plugin.bi.infrastructure.entity.display;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;

/**
 * 门店展示配置选中门店 DO
 *
 * <p>一行 = 一个被选中参与指标演示累加的门店, 累加任务对全部选中门店
 * 叠加同一份指标演示值</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("bi_store_display_store")
@TableIndexes({
        @TableIndex(name = "uk_store_id", type = IndexTypeEnum.UNIQUE, fields = {"storeId", "delFlag"},
                comment = "门店唯一(含逻辑删除标记, 删除行 del_flag=NULL 放行允许重选)")
})
public class BiStoreDisplayStoreDO extends BaseDO {

    /**
     * 门店ID
     *
     * @ext 与 del_flag 联合唯一, 同一门店不可重复选中; 逻辑删除行 del_flag=NULL
     * 不参与唯一约束, 删除后可重新添加
     */
    private Long storeId;

    /**
     * 门店名称
     *
     * @ext 添加门店时的名称快照, 不随门店改名同步
     */
    private String storeName;
}
