package com.newzkl.platform.plugin.notification.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

/**
 * 站内信指定接收方
 *
 * <p>仅 ACCOUNT 范围的通知写入, 同一账号不同身份视为不同接收方</p>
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
public class NotificationTargetDO extends BaseDO {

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
}
