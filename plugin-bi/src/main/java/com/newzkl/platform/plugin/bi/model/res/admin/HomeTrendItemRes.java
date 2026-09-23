package com.newzkl.platform.plugin.bi.model.res.admin;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * 首页近7日趋势列表元素
 *
 * <p>折线图/柱状图数据点: 每个元素 = 一个日期, 含该日交易额(GMV)与上链量,
 * x 轴 = 日期, y 轴 = 指标值</p>
 */
@Data
public class HomeTrendItemRes implements Serializable {

    /** 日期(MM-dd)
     */
    private String date;

    /** 交易额(GMV)
     * @ext 单位元; 出参序列化为元字符串
     */
    private Money gmv;

    /** 上链量
     */
    private Integer onChainCount;
}