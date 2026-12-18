package com.newzkl.platform.plugin.scm.service;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletCategoryQuery;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletSpuQuery;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.action.config.json.JacksonConfig;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import com.newzkl.platform.plugin.scm.config.PlatformApiConfig;
import com.newzkl.platform.plugin.scm.gateway.PlatformGateway;
import com.newzkl.platform.plugin.scm.spi.PlatformGoodsStrategy;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PlatformPalletIdContractTest {

    private static final long SPU_ID = 9007199254740993L;
    static final long SKU_ID = 9007199254740995L;
    private static final String DETAIL = """
            {"spu":{"id":"9007199254740993","outSpuId":"stale","dealNum":null,"unitPrice":"118.00",
                    "tags":[{"code":"FREE_SHIPPING"},{"code":"NEW_PRODUCT"}]},
             "skuList":[{"id":"9007199254740995","spuId":"9007199254740993","supplyPrice":"5.50","stock":null}]}
            """;

    @Test
    void distinguishesFailedPalletRequestFromAnEmptyPage() {
        PlatformGateway gateway = mock(PlatformGateway.class);
        PalletGoodsService service = new PalletGoodsService();
        ReflectionTestUtils.setField(service, "platformGateway", gateway);
        Page<ApiSpuDetailVO> empty = new Page<>(1, 10);
        when(gateway.getSupplierSpuPage(any())).thenReturn(null).thenReturn(empty);
        PalletSpuQuery query = new PalletSpuQuery();
        BusinessException failure = assertThrows(BusinessException.class, () -> service.palletSpuPage(query));
        assertTrue(failure.equalsCode(BaseErrorCode.REMOTE));
        assertSame(empty, service.palletSpuPage(query));
    }

    @Test
    void palletQueriesUseBusinessEnums() throws IOException {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JacksonConfig().enumDeserializeModule());
        PalletSpuQuery query = mapper.readValue("""
                {"platformType":"HUI_DING_HUO","spuChannelSource":2}
                """, PalletSpuQuery.class);
        assertEquals(PlatformTypeEnum.HUI_DING_HUO, query.getPlatformType());
        assertEquals(SpuEnum.SpuChannelSource.HDH, query.getSpuChannelSource());
        assertEquals(PlatformTypeEnum.LE_TAI, mapper.readValue("{\"platformType\":\"LE_TAI\"}",
                PalletCategoryQuery.class).getPlatformType());
        assertNull(mapper.readValue("{}", PalletSpuQuery.class).getPlatformType());
        assertEquals("\"HUI_DING_HUO\"", mapper.writeValueAsString(query.getPlatformType()));
        assertEquals("2", mapper.writeValueAsString(query.getSpuChannelSource()));
    }

    @Test
    void queriesPalletAndPreservesExternalIds() throws IOException {
        withPlatform((gateway, config, mapper, requests) -> {
            PalletGoodsService goods = new PalletGoodsService();
            SpuRepository repository = mock(SpuRepository.class);
            when(repository.spuId(SpuEnum.ChannelType.OUT, Long.toString(SPU_ID), PlatformTypeEnum.LE_TAI)).thenReturn(1L);
            ReflectionTestUtils.setField(goods, "platformGateway", gateway);
            ReflectionTestUtils.setField(goods, "spuRepository", repository);
            PalletSpuQuery query = new PalletSpuQuery();
            query.setSpuIdList(List.of(SPU_ID));
            query.setCategoryId(7L);
            query.setOutSpuId(Long.toString(SPU_ID));

            var page = goods.palletSpuPage(query);
            var listed = page.getRecords().getFirst();
            assertEquals(1, page.getTotal());
            assertTrue(listed.getChoose());
            assertEquals(Long.toString(SPU_ID), listed.getSpu().getOutSpuId());
            assertEquals(11800L, listed.getSpu().getUnitPrice().getCent());
            assertEquals(List.of("FREE_SHIPPING", "NEW_PRODUCT"),
                    listed.getSpu().getTags().stream().map(DisplayTagVO::code).toList());
            assertEquals(Long.toString(SKU_ID), listed.getSkuList().getFirst().getOutSkuId());
            assertEquals(550L, listed.getSkuList().getFirst().getSupplyPrice().getCent());
            var detail = goods.palletSpu(query);
            assertEquals(Long.toString(SPU_ID), detail.getSpu().getOutSpuId());
            assertNull(detail.getSpu().getId());
            assertEquals(2, detail.getSpu().getTags().size());
            assertEquals(Long.toString(SKU_ID), detail.getSkuList().getFirst().getOutSkuId());
            assertNull(detail.getSkuList().getFirst().getId());
            PlatformGoodsStrategy sync = new PlatformGoodsStrategy();
            ReflectionTestUtils.setField(sync, "platformGateway", gateway);
            ReflectionTestUtils.setField(sync, "apiConfig", config);
            var spuDomain = mock(SpuDomain.class);
            ReflectionTestUtils.setField(sync, "spuDomain", spuDomain);
            assertTrue(sync.supports(PlatformTypeEnum.LE_TAI));
            assertFalse(sync.supports(PlatformTypeEnum.HUI_DING_HUO));
            sync.sync(PlatformTypeEnum.LE_TAI, Long.toString(SPU_ID), "{}");
            verify(spuDomain).syncThirdPartyGoods(argThat(s -> Long.toString(SPU_ID).equals(s.getOutSpuId())
                    && Long.toString(SKU_ID).equals(s.getSkuList().getFirst().getOutSkuId())));
            var snapshot = sync.getProductById(Long.toString(SPU_ID));
            assertEquals(Long.toString(SPU_ID), snapshot.getOutSpuId());
            assertEquals(Long.toString(SKU_ID), snapshot.getSkuList().getFirst().getOutSkuId());
            var listBody = JSONUtil.parseObj(requests.get("/api/v1/spus/supplier/page"));
            assertEquals(7L, listBody.getLong("categoryId"));
            assertEquals(SPU_ID, listBody.getJSONArray("spuIdList").getLong(0));
            assertFalse(requests.containsKey("/api/v1/goods/selectDetail"));
        });
    }

    @FunctionalInterface
    interface PlatformCheck {
        void verify(PlatformGateway gateway, PlatformApiConfig config, ObjectMapper mapper, Map<String, String> requests) throws IOException;
    }

    static void withPlatform(PlatformCheck check) throws IOException {
        Map<String, String> requests = new ConcurrentHashMap<>();
        var mismatches = new java.util.concurrent.ConcurrentLinkedQueue<String>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String route = exchange.getRequestURI().getPath();
            String requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            requests.putIfAbsent(route, requestBody);
            var headers = exchange.getRequestHeaders();
            String expected = com.newzkl.platform.plugin.openapi.model.util.SignatureUtil.notifySign(
                    requestBody, headers.getFirst("appId"), "test-secret",
                    headers.getFirst("timeStamp"), headers.getFirst("randomNumber"));
            if (!expected.equals(headers.getFirst("sign"))) {
                mismatches.add(route);
            }
            String data = switch (route) {
                case "/api/v1/spus/supplier/page" -> "{\"total\":1,\"records\":[" + DETAIL + "]}";
                case "/api/v1/platform/order/submit" -> "{\"orderNo\":\"P1\"}";
                case "/api/v1/platform/order/freight" -> "123";
                default -> "null";
            };
            byte[] response = ("{\"success\":true,\"data\":" + data + "}").getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, response.length);
            try (var responseBody = exchange.getResponseBody()) {
                responseBody.write(response);
            }
        });
        server.start();
        try {
            PlatformGateway gateway = new PlatformGateway();
            PlatformApiConfig config = new PlatformApiConfig();
            config.setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort());
            config.setAppId("test-app");
            config.setAppSecret("test-secret");
            ReflectionTestUtils.setField(gateway, "apiConfig", config);
            JacksonConfig jackson = new JacksonConfig();
            ObjectMapper mapper = new ObjectMapper()
                    .registerModule(jackson.moneyJacksonModule())
                    .registerModule(jackson.enumDeserializeModule())
                    .registerModule(jackson.jsonTimeModule());
            ReflectionTestUtils.setField(gateway, "objectMapper", mapper);
            check.verify(gateway, config, mapper, requests);
            assertTrue(mismatches.isEmpty(), () -> "Signature mismatch " + mismatches);
        } finally {
            server.stop(0);
        }
    }
}
