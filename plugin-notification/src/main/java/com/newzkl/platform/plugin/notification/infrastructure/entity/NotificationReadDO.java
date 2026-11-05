package com.newzkl.platform.plugin.notification.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

import java.time.LocalDateTime;

/**
 * 站内信已读回执
 *
 * <p>读时懒建, 不预建收件行; 唯一索引保证同一接收方只记一次首读时间</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "notification_account_identity", fields = {"notificationId", "accountId", "identity"}, type = IndexTypeEnum.UNIQUE),
        @TableIndex(name = "account_identity", fields = {"accountId", "identity"})
})
public class NotificationReadDO extends BaseDO {

    /**
     * 通知ID
     */
    private Long notificationId;

    /**
     * 账号ID
     */
    private Long accountId;

    /**
     * 身份
     */
    private AccountEnum.Identity identity;

    /**
     * 已读时间
     */
    private LocalDateTime readTime;
}
