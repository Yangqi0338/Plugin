package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.AdminEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiAccountRegisteredEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 账号注册(入驻)消费者
 *
 * <p>消费 {@code account:registered}, 按身份分流(单一 MQ tag 单一 BI 消费组):
 * 会员 → OverviewDO(今日新增会员)/MemberSummaryDO(memberCount)/MonthSummaryDO(memberCount);
 * 商户类身份 → MonthSummaryDO(本月新入驻 newEnterCount)。client 固定 ADMIN。</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.ACCOUNT_REGISTERED_BI_MESSAGE, tag = MQ.Tag.ACCOUNT_REGISTERED)
public class AccountRegisteredBiConsumer extends AbstractMessageMQPushConsumer<BiAccountRegisteredEvent> {

    @Autowired
    private AdminEventDomain adminEventDomain;

    @Override
    public void remoteProcess(BiAccountRegisteredEvent message, Map<String, Object> extMap) {
        String eventId = BiMessageExtUtils.eventId(extMap);
        AccountEnum.Client client = AccountEnum.Client.ADMIN;
        AccountEnum.Identity identity = message.getIdentity();
        log.info("BI 账号注册消费, accountId: {}, identity: {}", message.getAccountId(), identity);

        if (identity == AccountEnum.Identity.MEMBER) {
            adminEventDomain.onMemberRegister(client, message.getAccountId(), null,
                    message.getOccurredAt(), eventId);
        } else if (identity == AccountEnum.Identity.SUPPLIER
                || identity == AccountEnum.Identity.CHANNEL
                || identity == AccountEnum.Identity.PARTNER
                || identity == AccountEnum.Identity.MMT_CHANNEL) {
            adminEventDomain.onMerchantRegistered(client, message.getAccountId(),
                    message.getOccurredAt(), eventId);
        }
    }
}