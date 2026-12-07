package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.repository;

import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.plugin.appmarket.infrastructure.dao.AppMarketDividendBillDAO;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketDividendBillDO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketDividendBillDTO;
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
 * 分红账单仓储测试
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("分红账单仓储")
class AppMarketDividendBillRepositoryImplTest {

    @Mock
    private AppMarketDividendBillDAO appMarketDividendBillDAO;

    @InjectMocks
    private AppMarketDividendBillRepositoryImpl appMarketDividendBillRepository;

    @Test
    @DisplayName("更新: 清理旧操作元信息, 保留业务字段")
    void update_clearsStaleMetadata() {
        AppMarketDividendBillDTO bill = TransferUtils.transfer(metadataValues(), AppMarketDividendBillDTO::new);

        appMarketDividendBillRepository.update(bill);

        ArgumentCaptor<AppMarketDividendBillDO> captor = ArgumentCaptor.forClass(AppMarketDividendBillDO.class);
        verify(appMarketDividendBillDAO).updateById(captor.capture());
        AppMarketDividendBillDO written = captor.getValue();
        assertEquals("2026-12", written.getBillMonth());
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
        values.put("billMonth", "2026-12");
        values.put("creatorId", 100L);
        values.put("createTime", LocalDateTime.of(2026, 12, 1, 0, 0));
        values.put("updateTime", LocalDateTime.of(2026, 12, 2, 0, 0));
        values.put("executor", executor);
        return values;
    }
}
