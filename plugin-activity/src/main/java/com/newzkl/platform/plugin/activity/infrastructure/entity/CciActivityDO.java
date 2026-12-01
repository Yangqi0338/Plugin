package com.newzkl.platform.plugin.activity.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityAwardDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciOnlineStoreActivityConfigDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciPartnerActivityConfigDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciRefundFlags;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.mybatis.handler.CharSequenceCommaListTypeHandler;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCode;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnDefault;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.Index;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.time.LocalDateTime;
import java.util.List;

/**
 * CCI 分销活动
 *
 * <p>奖励配置列表以 JSON 列存本表 awards, 活动商品落 {@code cci_activity_goods};
 * 本表是活动主档, 下单/列表读直查 DB 不走缓存</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class CciActivityDO extends BaseDO {

    /**
     * 活动编号
     * @ext @BusinessCode 自动取号, 前缀 CCA
     */
    @BusinessCode(BusinessType.CCI_ACTIVITY)
    private String activityNo;

    /**
     * 活动名称
     */
    private String name;

    /**
     * 活动简介
     * @ext 120 字内
     */
    private String intro;

    /**
     * 活动类型
     * @ext 列默认 0, 历史活动为 DISTRIBUTION
     */
    @ColumnDefault("0")
    @ColumnNotNull(true)
    @Index
    private CciActivityEnum.Type type;

    /**
     * 活动开始时间
     */
    @Index
    private LocalDateTime startTime;

    /**
     * 活动结束时间
     */
    @Index
    private LocalDateTime endTime;

    /**
     * 结算节点
     * @ext 分佣触发节点, 四值均可配
     */
    private CciActivityEnum.SettleNode settleNode;

    /**
     * 售后限制标记
     * @ext JSON 列, 下单时快照转限制项 code list 进订单 refundLimitList
     */
    @JsonSerializable
    private CciRefundFlags refundFlags;

    /**
     * 等级名称列表
     *
     * <p>逗号分隔存储 (TEXT 列), 下标即代际 0-4; 活动级覆盖字典默认值, 名称禁含英文逗号</p>
     */
    @TableField(typeHandler = CharSequenceCommaListTypeHandler.class)
    @ColumnType("text")
    private List<String> levelNames;

    /**
     * 奖项名称列表
     *
     * <p>逗号分隔存储 (TEXT 列), 下标即代际 0-4; 活动级覆盖字典默认值, 名称禁含英文逗号</p>
     */
    @TableField(typeHandler = CharSequenceCommaListTypeHandler.class)
    @ColumnType("text")
    private List<String> awardNames;

    /**
     * 奖励配置列表
     *
     * <p>JSON 列, 一代际一项; 等级/奖项名称按代际取字典固化值, 不读入参</p>
     */
    @JsonSerializable
    private List<CciActivityAwardDTO> awards;

    /**
     * 合伙人活动配置
     * @ext JSON 列, 仅 type=PARTNER 时存在
     */
    @JsonSerializable
    private CciPartnerActivityConfigDTO partnerConfig;

    /**
     * 线上门店活动配置
     * @ext JSON 列, 仅 type=ONLINE_STORE 时存在
     */
    @JsonSerializable
    private CciOnlineStoreActivityConfigDTO onlineStoreConfig;

    /**
     * 活动状态
     */
    @Index
    private CciActivityEnum.State state;
}
