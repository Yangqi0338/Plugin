package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.plugin.bi.domain.service.AdminEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiAiTaskFinishEvent;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Map;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AiTaskFinishBiConsumerTest {

    @Test
    void delegatesFinishEventFields() {
        AdminEventDomain domain = mock(AdminEventDomain.class);
        AiTaskFinishBiConsumer consumer = new AiTaskFinishBiConsumer(domain);
        LocalDateTime finishTime = LocalDateTime.of(2026, 11, 25, 10, 30);
        BiAiTaskFinishEvent event = new BiAiTaskFinishEvent("task-1001", 9L, "SCENE", 5, finishTime);

        consumer.remoteProcess(event, Map.of());

        verify(domain).onAiTaskFinish(9L, "SCENE", 5, "task-1001", finishTime);
    }
}
