package com.newzkl.platform.plugin.appmarket.model.res;

import lombok.Data;

/**
 * 应用市场门店出参
 *
 * <p>供应用配置选择门店, 只返回选择所需最小字段</p>
 *
 * @author noah
 */
@Data
public class AppMarketStoreRes {

    /**
     * 门店ID
     */
    private Long id;

    /**
     * 门店名称
     */
    private String name;

    /**
     * 门店归属渠道商账号
     */
    private Long channelId;

    /**
     * 门店LOGO
     */
    private String logo;
}
