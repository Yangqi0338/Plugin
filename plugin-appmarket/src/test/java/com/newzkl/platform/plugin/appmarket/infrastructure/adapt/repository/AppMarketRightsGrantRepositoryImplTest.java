package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.plugin.appmarket.infrastructure.dao.AppMarketRightsGrantDAO;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketRightsGrantDO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.type.TypeHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 权益台账仓储测试
 *
 * <p>覆盖合伙人名单按获权时间截止过滤</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("权益台账仓储")
class AppMarketRightsGrantRepositoryImplTest {

    private static final LocalDateTime CUTOFF = LocalDateTime.of(2026, 12, 1, 0, 0);

    @Mock
    private AppMarketRightsGrantDAO appMarketRightsGrantDAO;

    @InjectMocks
    private AppMarketRightsGrantRepositoryImpl appMarketRightsGrantRepository;

    @BeforeAll
    @SuppressWarnings({"unchecked", "rawtypes"})
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register((Class) ExecutorDTO.class,
                (TypeHandler) new JacksonTypeHandler(Object.class));
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, AppMarketRightsGrantDO.class);
    }

    @Test
    @DisplayName("合伙人名单按获权时间截止过滤")
    void listAccountIds_filtersGrantTimeBeforeCutoff() {
        when(appMarketRightsGrantDAO.selectList(any())).thenReturn(List.of(grant(1L), grant(2L)));

        List<Long> accountIds = appMarketRightsGrantRepository.listAccountIds(
                AppMarketEnum.RightsType.PARTNER_IDENTITY, CUTOFF);

        assertEquals(List.of(1L, 2L), accountIds);
        ArgumentCaptor<Wrapper<AppMarketRightsGrantDO>> captor = ArgumentCaptor.forClass(Wrapper.class);
        verify(appMarketRightsGrantDAO).selectList(captor.capture());
        LambdaQueryWrapper<AppMarketRightsGrantDO> wrapper =
                (LambdaQueryWrapper<AppMarketRightsGrantDO>) captor.getValue();
        assertTrue(wrapper.getSqlSegment().contains("grant_time <"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(CUTOFF));
    }

    private AppMarketRightsGrantDO grant(Long accountId) {
        AppMarketRightsGrantDO grant = new AppMarketRightsGrantDO();
        grant.setAccountId(accountId);
        return grant;
    }
}
