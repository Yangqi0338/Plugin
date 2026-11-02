package com.newzkl.platform.plugin.blockchain.infrastructure.gateway;

import com.newzkl.platform.base.common.core.mq.domain.LocalMessageDomain;
import com.newzkl.platform.base.common.core.mq.infrastructure.producer.AbstractMQProducer;
import com.newzkl.platform.base.common.core.mq.model.dto.LocalMessageDTO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.domain.impl.EvidenceNodeDispatcher;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code BlockchainMQProducer} 行为测试
 *
 * <p>纯 JUnit 5 + Mockito: 反射注入父类私有协作对象, 不启动 Spring 容器不连 MQ</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("上链 Producer: 白名单命中先逐条落记录再放行原发送逻辑")
class BlockchainMQProducerTest {

    @Mock
    private EvidenceNodeDispatcher dispatcher;

    @Mock
    private EvidenceDomain evidenceDomain;

    @Mock
    private LocalMessageDomain localMessageDomain;

    @Mock
    private DefaultMQProducer rocketProducer;

    private BlockchainMQProducer producer;

    @BeforeEach
    void setUp() {
        producer = new BlockchainMQProducer(dispatcher, evidenceDomain);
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
    @DisplayName("白名单命中: 先幂等落待上链记录, 再走原发送逻辑")
    void syncSend_whitelistHit_preEvidenceThenSend() throws Exception {
        LocalMessageDTO dto = message();
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        when(dispatcher.build("goods:spu:audit:pass", "plain-content")).thenReturn(List.of(record));
        when(evidenceDomain.preEvidence(record)).thenReturn(true);
        when(localMessageDomain.preSave(dto, CommonEnum.YesOrNo.YES)).thenReturn(1L);

        producer.syncSend(dto);

        verify(evidenceDomain).preEvidence(record);
        verify(localMessageDomain).preSave(dto, CommonEnum.YesOrNo.YES);
        verify(rocketProducer).send(any(org.apache.rocketmq.common.message.Message.class));
    }

    @Test
    @DisplayName("白名单命中多角色: 逐条幂等落库后再走原发送逻辑")
    void syncSend_multiRoleRecords_preEvidenceEachThenSend() throws Exception {
        LocalMessageDTO dto = message();
        BlockEvidenceDTO supplierRecord = new BlockEvidenceDTO();
        BlockEvidenceDTO channelRecord = new BlockEvidenceDTO();
        when(dispatcher.build("goods:spu:audit:pass", "plain-content"))
                .thenReturn(List.of(supplierRecord, channelRecord));
        when(evidenceDomain.preEvidence(any())).thenReturn(true);
        when(localMessageDomain.preSave(dto, CommonEnum.YesOrNo.YES)).thenReturn(1L);

        producer.syncSend(dto);

        // 两条空记录字段全等, 用 any() 断言逐条各落一次
        verify(evidenceDomain, times(2)).preEvidence(any());
        verify(rocketProducer).send(any(org.apache.rocketmq.common.message.Message.class));
    }

    @Test
    @DisplayName("白名单未命中: 不落记录, 直接走原发送逻辑")
    void syncSend_whitelistMiss_sendsWithoutEvidence() throws Exception {
        LocalMessageDTO dto = message();
        when(dispatcher.build("goods:spu:audit:pass", "plain-content")).thenReturn(List.of());
        when(localMessageDomain.preSave(dto, CommonEnum.YesOrNo.YES)).thenReturn(1L);

        producer.syncSend(dto);

        verify(evidenceDomain, never()).preEvidence(any());
        verify(rocketProducer).send(any(org.apache.rocketmq.common.message.Message.class));
    }

    @Test
    @DisplayName("记录已存在(重发幂等): 返回 false 不重复落库, 发送照常放行")
    void syncSend_duplicateRecord_sendsAnyway() throws Exception {
        LocalMessageDTO dto = message();
        when(dispatcher.build("goods:spu:audit:pass", "plain-content")).thenReturn(List.of(new BlockEvidenceDTO()));
        when(evidenceDomain.preEvidence(any())).thenReturn(false);
        when(localMessageDomain.preSave(dto, CommonEnum.YesOrNo.YES)).thenReturn(1L);

        producer.syncSend(dto);

        verify(rocketProducer).send(any(org.apache.rocketmq.common.message.Message.class));
    }

    @Test
    @DisplayName("落记录异常: 阻断发送, 异常上抛")
    void syncSend_preEvidenceFails_blocksSend() throws Exception {
        LocalMessageDTO dto = message();
        when(dispatcher.build("goods:spu:audit:pass", "plain-content")).thenReturn(List.of(new BlockEvidenceDTO()));
        when(evidenceDomain.preEvidence(any())).thenThrow(new IllegalStateException("db down"));

        assertThrows(IllegalStateException.class, () -> producer.syncSend(dto));

        verify(rocketProducer, never()).send(any(org.apache.rocketmq.common.message.Message.class));
    }

    @Test
    @DisplayName("多角色第二条落库异常: 前一条已落, 发送阻断异常上抛")
    void syncSend_secondRecordFails_blocksSend() throws Exception {
        LocalMessageDTO dto = message();
        when(dispatcher.build("goods:spu:audit:pass", "plain-content"))
                .thenReturn(List.of(new BlockEvidenceDTO(), new BlockEvidenceDTO()));
        when(evidenceDomain.preEvidence(any()))
                .thenReturn(true)
                .thenThrow(new IllegalStateException("db down"));

        assertThrows(IllegalStateException.class, () -> producer.syncSend(dto));

        verify(evidenceDomain, times(2)).preEvidence(any());
        verify(rocketProducer, never()).send(any(org.apache.rocketmq.common.message.Message.class));
    }
}
