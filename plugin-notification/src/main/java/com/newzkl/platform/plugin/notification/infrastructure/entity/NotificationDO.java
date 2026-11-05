package com.newzkl.platform.plugin.notification.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.notification.model.enums.NotificationEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 站内信
 *
 * <p>一条通知一行, 广播不在写入时扇出; 收件可见性按范围在查询时判定</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "status_publish_time", fields = {"status", "publishTime"}),
        @TableIndex(name = "article", fields = {"articleId"})
})
public class NotificationDO extends BaseDO {

    /**
     * 类别
     */
    private NotificationEnum.Category category;

    /**
     * 标题
     * @ext 文章标题快照
     */
    private String title;

    /**
     * 文章ID
     */
    private Long articleId;

    /**
     * 下发范围
     */
    private NotificationEnum.Scope scope;

    /**
     * 目标身份列表
     * @ext JSON数组, 元素为身份编码
     */
    @JsonSerializable
    private List<AccountEnum.Identity> targetIdentities;

    /**
     * 目标客户端列表
     * @ext JSON数组, 元素为客户端编码
     */
    @JsonSerializable
    private List<AccountEnum.Client> targetClients;

    /**
     * 状态
     */
    private NotificationEnum.Status status;

    /**
     * 发布时间
     */
    private LocalDateTime publishTime;

    /**
     * 撤回时间
     */
    private LocalDateTime revokeTime;
}
