package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.repository;

import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.plugin.appmarket.infrastructure.dao.AppMarketAppDAO;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketAppDO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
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
 * 应用仓储测试
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("应用市场应用仓储")
class AppMarketAppRepositoryImplTest {

    @Mock
    private AppMarketAppDAO appMarketAppDAO;

    @InjectMocks
    private AppMarketAppRepositoryImpl appMarketAppRepository;

    @Test
    @DisplayName("更新: 清理旧操作元信息, 保留业务字段")
    void update_clearsStaleMetadata() {
        AppMarketAppDTO app = TransferUtils.transfer(metadataValues(), AppMarketAppDTO::new);

        appMarketAppRepository.update(app);

        ArgumentCaptor<AppMarketAppDO> captor = ArgumentCaptor.forClass(AppMarketAppDO.class);
        verify(appMarketAppDAO).updateById(captor.capture());
        AppMarketAppDO written = captor.getValue();
        assertEquals("应用A", written.getName());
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
        values.put("name", "应用A");
        values.put("creatorId", 100L);
        values.put("createTime", LocalDateTime.of(2026, 12, 1, 0, 0));
        values.put("updateTime", LocalDateTime.of(2026, 12, 2, 0, 0));
        values.put("executor", executor);
        return values;
    }
}
