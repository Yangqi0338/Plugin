package com.newzkl.platform.plugin.notification.model.vo;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

/**
 * 站内信接收方
 *
 * <p>由入口层从登录态构造, 不来自请求参数; 账号与身份确定收件归属, 客户端仅参与筛选广播判定</p>
 *
 * @param accountId 账号ID
 * @param identity  身份
 * @param client    客户端, 可为空
 * @author KC
 */
public record NotificationReceiverVO(Long accountId, AccountEnum.Identity identity, AccountEnum.Client client) {

    /**
     * 身份编码的 JSON 表示
     *
     * @return 供 JSON_CONTAINS 使用的身份编码, 身份为空时返回 null
     */
    public String identityJson() {
        return identity == null ? null : String.valueOf(identity.getCode());
    }

    /**
     * 客户端编码的 JSON 表示
     *
     * @return 供 JSON_CONTAINS 使用的带引号客户端编码, 客户端为空时返回 null
     */
    public String clientJson() {
        return client == null ? null : "\"" + client.getCode() + "\"";
    }
}
