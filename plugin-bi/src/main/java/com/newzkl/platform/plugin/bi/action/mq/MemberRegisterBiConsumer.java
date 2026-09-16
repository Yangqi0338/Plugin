package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.AdminEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiMemberRegisterEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 会员注册消费者
 *
 * <p>消费 {@code member:register}, 写 OverviewDO(首页实时概况·今日新增会员) + MemberSummaryDO(会员总数)。
 * client 固定 ADMIN(两宽表均 @BITableName(ADMIN))。</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.MEMBER_REGISTER_BI_MESSAGE, tag = MQ.Tag.MEMBER_REGISTER)
public class MemberRegisterBiConsumer extends AbstractMessageMQPushConsumer<BiMemberRegisterEvent> {

    @Autowired
    private AdminEventDomain adminEventDomain;

    @Override
    public void remoteProcess(BiMemberRegisterEvent message, Map<String, Object> extMap) {
        log.info("BI 会员注册消费, memberId: {}", message.getMemberId());
        adminEventDomain.onMemberRegister(AccountEnum.Client.ADMIN, message.getMemberId(), null,
                message.getOccurredAt(), BiMessageExtUtils.eventId(extMap));
    }
}