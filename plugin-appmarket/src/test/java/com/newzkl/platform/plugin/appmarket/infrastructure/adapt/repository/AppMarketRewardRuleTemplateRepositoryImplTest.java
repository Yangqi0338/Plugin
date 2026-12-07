package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.repository;

import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.plugin.appmarket.infrastructure.dao.AppMarketRewardRuleTemplateDAO;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketRewardRuleTemplateDO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleTemplateDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

/**
 * 奖励发放规则模板仓储测试
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("奖励发放规则模板仓储")
class AppMarketRewardRuleTemplateRepositoryImplTest {

    @Mock
    private AppMarketRewardRuleTemplateDAO appMarketRewardRuleTemplateDAO;

    @InjectMocks
    private AppMarketRewardRuleTemplateRepositoryImpl appMarketRewardRuleTemplateRepository;

    @Test
    @DisplayName("更新: 清理旧操作元信息, 保留业务字段")
    void update_clearsStaleMetadata() {
        AppMarketRewardRuleTemplateDTO template =
                TransferUtils.transfer(metadataValues(), AppMarketRewardRuleTemplateDTO::new);

        appMarketRewardRuleTemplateRepository.update(template);

        ArgumentCaptor<AppMarketRewardRuleTemplateDO> captor =
                ArgumentCaptor.forClass(AppMarketRewardRuleTemplateDO.class);
        verify(appMarketRewardRuleTemplateDAO).updateById(captor.capture());
        AppMarketRewardRuleTemplateDO written = captor.getValue();
        assertEquals("模板A", written.getName());
        assertNull(written.getCreatorId());
        assertNull(written.getCreateTime());
        assertNull(written.getExecutor());
        assertNull(written.getUpdateTime());
    }

    private Map<String, Object> metadataValues() {
        ExecutorDTO executor = new ExecutorDTO();
        executor.setCreatorName("张三");
        executor.setUpdater(200L);
        executor.setUpdaterName("李四");
        Map<String, Object> values = new HashMap<>();
        values.put("id", 5L);
        values.put("name", "模板A");
        values.put("creatorId", 100L);
        values.put("createTime", LocalDateTime.of(2026, 12, 1, 0, 0));
        values.put("updateTime", LocalDateTime.of(2026, 12, 2, 0, 0));
        values.put("executor", executor);
        return values;
    }
}
