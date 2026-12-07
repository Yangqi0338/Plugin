package com.newzkl.platform.plugin.appmarket.model.dto;

import lombok.Data;

/**
 * 账号摘要 (开户资料回填用)
 *
 * @author noah
 */
@Data
public class AppMarketAccountBriefDTO {

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 头像
     * @ext 账号资料缺失时为空
     */
    private String head;

    /**
     * 手机号
     */
    private String phone;
}
