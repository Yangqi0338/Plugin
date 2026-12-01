package com.newzkl.platform.plugin.activity.infrastructure.dao;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.plugin.activity.infrastructure.entity.CciActivityDO;
import com.newzkl.platform.plugin.activity.model.dto.CciOnlineStoreActivityConfigDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciPartnerActivityConfigDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciRefundFlags;
import com.newzkl.platform.plugin.activity.model.query.CciActivityQuery;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;

/**
 * CciActivityDAO 活动类型查询条件
 *
 * @author noah
 */
@DisplayName("CCI 活动类型分页筛选")
@ExtendWith(MockitoExtension.class)
class CciActivityDAOTypeQueryTest {

    @Mock
    private CciActivityDAO cciActivityDAO;

    @BeforeEach
    void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        // JSON 列生产侧由 mpe 注入 JacksonTypeHandler, 单测显式注册
        configuration.getTypeHandlerRegistry().register(CciRefundFlags.class, JacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(List.class, JacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(CciPartnerActivityConfigDTO.class, JacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(CciOnlineStoreActivityConfigDTO.class, JacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, JacksonTypeHandler.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, ""), CciActivityDO.class);
        lenient().when(cciActivityDAO.getLw(any())).thenCallRealMethod();
    }

    @Test
    @DisplayName("传类型时拼类型等值条件")
    void getLw_withType_containsTypeCondition() {
        CciActivityQuery query = new CciActivityQuery();
        query.setType(CciActivityEnum.Type.PARTNER);

        BaseLambdaQueryWrapper<CciActivityDO> lw = cciActivityDAO.getLw(query);

        assertTrue(lw.getSqlSegment().contains("type"));
        assertTrue(lw.getParamNameValuePairs().containsValue(CciActivityEnum.Type.PARTNER));
    }

    @Test
    @DisplayName("不传类型时不拼类型条件")
    void getLw_withoutType_noTypeCondition() {
        BaseLambdaQueryWrapper<CciActivityDO> lw = cciActivityDAO.getLw(new CciActivityQuery());

        String sql = lw.getSqlSegment() == null ? "" : lw.getSqlSegment();
        assertFalse(sql.contains("type"));
    }
}
