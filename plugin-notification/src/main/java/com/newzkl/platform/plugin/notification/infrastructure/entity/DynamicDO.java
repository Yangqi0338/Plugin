package com.newzkl.platform.plugin.notification.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.plugin.notification.model.enums.DynamicEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 智能可信动态
 *
 * <p>逐条展示行 kind=RAW 且 visible=1, 汇总行 kind=SUMMARY 且 visible=1 (统计类隐藏原始行已下线, 存量可见 history);
 * 唯一键 (event_type, biz_no, biz_time) 防重, 汇总行以 biz_no 固定 SUMMARY、biz_time 当日零点占用唯一键</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "type_biz_no_biz_time", type = IndexTypeEnum.UNIQUE, fields = {"eventType", "bizNo", "bizTime"}),
        @TableIndex(name = "visible_biz_time", fields = {"visible", "bizTime"}),
        @TableIndex(name = "type_date_kind", fields = {"eventType", "eventDate", "kind"})
})
public class DynamicDO extends BaseDO {

    /**
     * 动态类型
     *
     * @ext 1xx 上链场景, 2xx 核验场景, 3xx AI 场景预留
     */
    @ColumnNotNull(true)
    private DynamicEnum.Type eventType;

    /**
     * 行种类
     *
     * @ext 1 原始行, 2 汇总行
     */
    @ColumnNotNull(true)
    private DynamicEnum.Kind kind;

    /**
     * 是否可见
     *
     * @ext 逐条行为 true, 统计原始行为 false, 汇总行为 true
     */
    @ColumnNotNull(true)
    private Boolean visible;

    /**
     * 业务单据编号
     *
     * @ext 单据号/SPU编码/存证号原文, 汇总行固定 SUMMARY, 唯一键成分
     */
    @ColumnNotNull(true)
    @ColumnType(length = 64)
    private String bizNo;

    /**
     * 展示码
     *
     * @ext 存源串原文, 查询侧按类型规则打码渲染, 统计类型无展示码可空
     */
    @ColumnType(length = 64)
    private String displayNo;

    /**
     * 素材主体
     *
     * @ext 供应商名等, 可空, 商品名查询侧经 goods facade 取
     */
    private String subject;

    /**
     * 主体类型
     *
     * @ext PurseEnum.User 编码, 0 会员, 1 供应商, 2 渠道商, 3 脉脉通渠道商
     */
    private Integer accountType;

    /**
     * 统计数值
     *
     * @ext 汇总行为当日计数或最新区块高度, 原始行记录区块高度, 可空
     */
    private Long metricValue;

    /**
     * 视频时长(秒)
     *
     * @ext 仅 AI 带货视频批次使用, 其他类型为空
     */
    private Integer durationSeconds;

    /**
     * 业务事件时间
     *
     * @ext 汇总行为当日零点, 展示排序依据, 唯一键成分
     */
    @ColumnNotNull(true)
    private LocalDateTime bizTime;

    /**
     * 事件日期
     *
     * @ext yyyy-MM-dd, 统计窗口与汇总去重用
     */
    @ColumnNotNull(true)
    @ColumnType(length = 10)
    private String eventDate;
}
