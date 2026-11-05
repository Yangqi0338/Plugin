package com.newzkl.platform.plugin.notification.model.req;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import com.newzkl.platform.plugin.notification.model.enums.NotificationEnum;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 通知草稿入参
 *
 * <p>创建与编辑共用, 编辑时 id 必填; 正文不可自由输入, 只能选择文章</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class NotificationReq extends BaseReq {

    /**
     * 文章ID
     */
    @NotNull
    private Long articleId;

    /**
     * 下发范围
     */
    @NotNull
    private NotificationEnum.Scope scope;

    /**
     * 目标身份列表
     * @ext 范围为 FILTER 时与目标客户端至少填一项
     */
    private List<AccountEnum.Identity> targetIdentities;

    /**
     * 目标客户端列表
     * @ext 范围为 FILTER 时与目标身份至少填一项
     */
    private List<AccountEnum.Client> targetClients;

    /**
     * 指定接收方列表
     * @ext 范围为 ACCOUNT 时至少一项
     */
    @Valid
    private List<NotificationTargetReq> targets;
}
