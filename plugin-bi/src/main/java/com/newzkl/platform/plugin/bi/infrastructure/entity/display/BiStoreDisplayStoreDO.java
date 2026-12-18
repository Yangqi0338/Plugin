package com.newzkl.platform.plugin.bi.infrastructure.entity.display;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

/**
 * 门店展示配置选中门店 DO
 *
 * <p>一行 = 一个被选中参与指标演示累加的门店, 累加任务对全部选中门店
 * 叠加同一份指标演示值</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("bi_store_display_store")
public class BiStoreDisplayStoreDO extends BaseDO {

    /**
     * 门店ID
     *
     * @ext 全表唯一, 同一门店不可重复选中
     */
    @Index(type = IndexTypeEnum.UNIQUE)
    private Long storeId;

    /**
     * 门店名称
     *
     * @ext 添加门店时的名称快照, 不随门店改名同步
     */
    private String storeName;
}
