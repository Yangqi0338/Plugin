package com.newzkl.platform.plugin.appmarket.model.dto;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;

/**
 * 渠道商身份注册与门店权限入参
 *
 * @author noah
 */
@Data
public class AppMarketChannelRegisterDTO {

    /**
     * 账号ID
     */
    private Long accountId;

    /**
     * 当前身份
     * @ext 会员走渠道身份注册, 渠道商走权限落库
     */
    private AccountEnum.Identity identity;

    /**
     * 门店名称
     */
    private String storeName;

    /**
     * 联系人
     */
    private String contactName;

    /**
     * 联系方式
     */
    private String contactPhone;
}
