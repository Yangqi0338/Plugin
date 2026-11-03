package com.newzkl.platform.plugin.blockchain.infrastructure.gateway;

import com.newzkl.platform.base.common.core.mq.domain.LocalMessageDomain;
import com.newzkl.platform.base.common.core.mq.infrastructure.producer.AbstractMQProducer;
import com.newzkl.platform.base.common.core.mq.model.dto.LocalMessageDTO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code BlockchainMQProducer} 行为测试
 *
 * <p>纯 JUnit 5 + Mockito: 反射注入父类私有协作对象, 不启动 Spring 容器不连 MQ;
 * 钩子的分发/幂等细节由领域侧 {@code EvidenceDomainImplTest} 覆盖, 本类只验证委托与放行</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("上链 Producer: 同步发送前委托领域上链钩子, 钩子异常阻断发送")
class BlockchainMQProducerTest {

    @Mock
    private EvidenceDomain evidenceDomain;

    @Mock
    private LocalMessageDomain localMessageDomain;

    @Mock
    private DefaultMQProducer rocketProducer;

    private BlockchainMQProducer producer;

    @BeforeEach
    void setUp() {
        producer = new BlockchainMQProducer(evidenceDomain);
        // 父类 private 协作对象反射注入, 使 super.syncSend 可执行
        ReflectionTestUtils.setField((AbstractMQProducer) producer, "localMessageDomain", localMessageDomain);
        producer.setProducer(rocketProducer);
    }

    /**
     * 构造一条非 JSON 负载的本地消息(避免触发 buildMessage 反序列化分支)
     */
    private LocalMessageDTO message() {
        LocalMessageDTO dto = new LocalMessageDTO();
        dto.setTopic("test-topic");
        dto.setTag("goods:spu:audit:pass");
        dto.setMessageContent("plain-content");
        return dto;
    }

    @Test
    @DisplayName("同步发送: 先委托领域上链钩子(含 tag 与负载), 再走原发送逻辑")
    void syncSend_delegatesHook_thenSends() throws Exception {
        LocalMessageDTO dto = message();
        when(evidenceDomain.interceptMessageSend("goods:spu:audit:pass", "plain-content")).thenReturn(1);
        when(localMessageDomain.preSave(dto, CommonEnum.YesOrNo.YES)).thenReturn(1L);

        producer.syncSend(dto);

        verify(evidenceDomain).interceptMessageSend("goods:spu:audit:pass", "plain-content");
        verify(localMessageDomain).preSave(dto, CommonEnum.YesOrNo.YES);
        verify(rocketProducer).send(any(org.apache.rocketmq.common.message.Message.class));
    }

    @Test
    @DisplayName("钩子异常: 阻断发送, 异常上抛")
    void syncSend_hookFails_blocksSend() throws Exception {
        LocalMessageDTO dto = message();
        when(evidenceDomain.interceptMessageSend("goods:spu:audit:pass", "plain-content"))
                .thenThrow(new IllegalStateException("db down"));

        assertThrows(IllegalStateException.class, () -> producer.syncSend(dto));

        verify(rocketProducer, never()).send(any(org.apache.rocketmq.common.message.Message.class));
    }

    @Test
    @DisplayName("顺序发送: hashKey 为空回落 syncSend, 钩子只跑一次(防空 hashKey 虚调用双钩子)")
    void syncSendOrderly_emptyHashKey_hookRunsOnce() throws Exception {
        LocalMessageDTO dto = message();
        when(evidenceDomain.interceptMessageSend("goods:spu:audit:pass", "plain-content")).thenReturn(1);
        when(localMessageDomain.preSave(dto, CommonEnum.YesOrNo.YES)).thenReturn(1L);

        producer.syncSendOrderly(dto, "");

        verify(evidenceDomain, times(1)).interceptMessageSend("goods:spu:audit:pass", "plain-content");
        verify(rocketProducer).send(any(org.apache.rocketmq.common.message.Message.class));
    }

    @Test
    @DisplayName("顺序发送: 非空 hashKey 钩子后按 hashKey 投递")
    void syncSendOrderly_delegatesHook_thenSends() throws Exception {
        LocalMessageDTO dto = message();
        when(evidenceDomain.interceptMessageSend("goods:spu:audit:pass", "plain-content")).thenReturn(1);
        when(localMessageDomain.preSave(dto, CommonEnum.YesOrNo.YES)).thenReturn(1L);
        // 顺序投递后父类取 sendResult.getMsgId() 打日志, mock 必须回非空结果
        when(rocketProducer.send(any(org.apache.rocketmq.common.message.Message.class),
                any(org.apache.rocketmq.client.producer.MessageQueueSelector.class), eq("order-1")))
                .thenReturn(new org.apache.rocketmq.client.producer.SendResult());

        producer.syncSendOrderly(dto, "order-1");

        verify(evidenceDomain).interceptMessageSend("goods:spu:audit:pass", "plain-content");
        verify(rocketProducer).send(any(org.apache.rocketmq.common.message.Message.class),
                any(org.apache.rocketmq.client.producer.MessageQueueSelector.class), eq("order-1"));
    }

    @Test
    @DisplayName("异步发送: 钩子后投递")
    void asyncSend_delegatesHook_thenSends() throws Exception {
        LocalMessageDTO dto = message();
        when(evidenceDomain.interceptMessageSend("goods:spu:audit:pass", "plain-content")).thenReturn(1);
        when(localMessageDomain.preSave(dto, CommonEnum.YesOrNo.YES)).thenReturn(1L);

        producer.asyncSend(dto, null);

        verify(evidenceDomain).interceptMessageSend("goods:spu:audit:pass", "plain-content");
        verify(rocketProducer).send(any(org.apache.rocketmq.common.message.Message.class),
                any(org.apache.rocketmq.client.producer.SendCallback.class));
    }
}
