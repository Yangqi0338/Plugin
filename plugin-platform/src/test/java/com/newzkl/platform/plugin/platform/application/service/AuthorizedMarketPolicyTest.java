package com.newzkl.platform.plugin.platform.application.service;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.plugin.platform.application.service.impl.PlatformSpuPriceServiceImpl;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSpuDAO;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 授权市场商品准入测试
 */
class AuthorizedMarketPolicyTest {

    @Test
    void rejectsIncompleteBatchAndIdentifiesTheRejectedSpu() {
        var dao = mock(PlatformSpuDAO.class);
        var service = new PlatformSpuPriceServiceImpl(dao);
        var ids = List.of(10L, 20L);
        when(dao.authorizedMarketSpuIds(ids, CommonEnum.YesOrNo.YES)).thenReturn(List.of(10L)).thenReturn(ids);
        var failure = assertThrows(BusinessException.class, () -> service.validateAdmission(ids));
        assertTrue(failure.getMessage().contains("20"));
        assertDoesNotThrow(() -> service.validateAdmission(ids));
    }
}
