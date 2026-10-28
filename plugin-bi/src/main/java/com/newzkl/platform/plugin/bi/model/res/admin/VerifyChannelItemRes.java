package com.newzkl.platform.plugin.bi.model.res.admin;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 核验渠道分布项
 */
@Data
public class VerifyChannelItemRes implements Serializable {

    /** 核验渠道码 */
    private Integer channel;

    /** 核验渠道名称 */
    private String channelName;

    /** 核验次数(次) */
    private Long count;

    /** 占比(%), 保留 2 位小数 */
    private BigDecimal ratio;
}
