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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code BlockchainMQTransactionProducer} 行为测试
 *
 * <p>纯 JUnit 5 + Mockito: 真实基类实例反射注入私有协作对象, 不启动 Spring 容器不连 MQ,
 * 走"事务外"分支(无事务同步上下文时基类登记后立即投递); 钩子的分发/幂等细节由领域侧
 * {@code EvidenceDomainImplTest} 覆盖, 本类只验证事务入口的委托与放行</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("上链事务 Producer: 三个发送入口均先委托领域上链钩子, 钩子异常阻断登记")
class BlockchainMQTransactionProducerTest {

    @Mock
    private EvidenceDomain evidenceDomain;

    @Mock
    private LocalMessageDomain localMessageDomain;

    @Mock
    private DefaultMQProducer rocketProducer;

    private BlockchainMQTransactionProducer producer;

    @BeforeEach
    void setUp() {
        AbstractMQProducer baseProducer = new AbstractMQProducer();
        ReflectionTestUtils.setField(baseProducer, "localMessageDomain", localMessageDomain);
        baseProducer.setProducer(rocketProducer);
        producer = new BlockchainMQTransactionProducer(baseProducer, evidenceDomain);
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
    @DisplayName("同步发送: 先委托领域上链钩子(含 tag 与负载), 再登记落库并投递")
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
    @DisplayName("同步发送: 钩子异常阻断登记与投递, 异常上抛")
    void syncSend_hookFails_blocksSend() throws Exception {
        LocalMessageDTO dto = message();
        when(evidenceDomain.interceptMessageSend("goods:spu:audit:pass", "plain-content"))
                .thenThrow(new IllegalStateException("db down"));

        assertThrows(IllegalStateException.class, () -> producer.syncSend(dto));

        verify(localMessageDomain, never()).preSave(any(LocalMessageDTO.class), any(CommonEnum.YesOrNo.class));
        verify(rocketProducer, never()).send(any(org.apache.rocketmq.common.message.Message.class));
    }

    @Test
    @DisplayName("顺序发送: 先委托领域上链钩子, 再按 hashKey 投递")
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
    @DisplayName("异步发送: 先委托领域上链钩子, 再投递")
    void asyncSend_delegatesHook_thenSends() throws Exception {
        LocalMessageDTO dto = message();
        when(evidenceDomain.interceptMessageSend("goods:spu:audit:pass", "plain-content")).thenReturn(1);
        when(localMessageDomain.preSave(dto, CommonEnum.YesOrNo.YES)).thenReturn(1L);

        producer.asyncSend(dto, null);

        verify(evidenceDomain).interceptMessageSend("goods:spu:audit:pass", "plain-content");
        verify(rocketProducer).send(any(org.apache.rocketmq.common.message.Message.class),
                any(org.apache.rocketmq.client.producer.SendCallback.class));
    }

    @Test
    @DisplayName("顺序发送: 钩子异常阻断, 不触达 rocketmq 客户端")
    void syncSendOrderly_hookFails_blocksSend() throws Exception {
        LocalMessageDTO dto = message();
        when(evidenceDomain.interceptMessageSend(anyString(), anyString()))
                .thenThrow(new IllegalStateException("db down"));

        assertThrows(IllegalStateException.class, () -> producer.syncSendOrderly(dto, "order-1"));

        verify(rocketProducer, never()).send(any(org.apache.rocketmq.common.message.Message.class),
                any(org.apache.rocketmq.client.producer.MessageQueueSelector.class), anyString());
    }
}
