package com.newzkl.platform.plugin.platform.application.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.money.MoneyJsonDeserializer;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.plugin.openapi.platform.constant.OpenapiConstants;
import com.newzkl.platform.plugin.platform.action.controller.PlatformSpuPriceController;
import com.newzkl.platform.plugin.platform.application.service.impl.PlatformSpuPriceServiceImpl;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSpuDAO;
import com.newzkl.platform.plugin.platform.model.req.PlatformSpuAuditPassReq;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PlatformSkuMoneyTest {

    @Test
    void acceptsDecimalAndStringSkuAmountsInYuan() throws Exception {
        var mapper = new ObjectMapper().registerModule(new SimpleModule()
                .addDeserializer(Money.class, new MoneyJsonDeserializer()));
        var request = mapper.readValue("""
                {"spuId":10,"skuPlatformSalePriceMap":{"11":"25.50","12":42.80}}
                """, PlatformSpuAuditPassReq.class);
        assertThat(request.getSkuPlatformSalePriceJson()).containsExactlyInAnyOrderEntriesOf(
                Map.of(11L, Money.of("25.50"), 12L, Money.of("42.80")));
    }

    @Test
    void bindsBothPriceParametersInYuan() throws Exception {
        var service = mock(PlatformSpuPriceServiceImpl.class);
        var mvc = MockMvcBuilders.standaloneSetup(new PlatformSpuPriceController(service)).build();
        String path = OpenapiConstants.API_BASE_PATH + "/platform/spus/10/";
        mvc.perform(post(path + "platform-price").param("price", "25.50")).andExpect(status().isOk());
        mvc.perform(post(path + "channel-price").param("price", "20")).andExpect(status().isOk());
        verify(service).setPlatformSalePrice(10L, Money.of("25.50"));
        verify(service).setChannelSalePrice(10L, Money.of("20"));
    }

    @Test
    void mapsBothSkuPricesAndUpdateParametersWithMoneyHandler() throws Exception {
        var config = new Configuration();
        String resource = "mapper/PlatformSpuDAO.xml";
        try (var stream = Resources.getResourceAsStream(resource)) {
            new XMLMapperBuilder(stream, config, resource, config.getSqlFragments()).parse();
        }
        String namespace = PlatformSpuDAO.class.getName() + ".";
        var select = config.getMappedStatement(namespace + "lockSkuPrices");
        var args = select.getResultMaps().getFirst().getConstructorResultMappings();
        assertThat(args).hasSize(3);
        assertThat(args.subList(1, 3)).allSatisfy(arg ->
                assertThat(arg.getTypeHandler()).isInstanceOf(MoneyTypeHandler.class));
        var batch = config.getMappedStatement(namespace + "listSkuPrices").getBoundSql(Map.of("ids", List.of(1L, 2L)));
        assertThat(batch.getParameterMappings()).hasSize(2);
        var update = config.getMappedStatement(namespace + "updateSkuPrice")
                .getBoundSql(Map.of("spuId", 10L, "id", 11L, "price", Money.of("25.50")));
        assertThat(update.getParameterMappings()).filteredOn(arg -> arg.getProperty().equals("price"))
                .hasSize(2).allSatisfy(arg -> assertThat(arg.getTypeHandler()).isInstanceOf(MoneyTypeHandler.class));
    }
}
