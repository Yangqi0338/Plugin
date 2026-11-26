package com.newzkl.platform.plugin.scm.service;

import cn.hutool.json.JSONUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.common.ddd.action.config.json.JacksonConfig;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.order.model.pallet.PalletFreightRequest;
import com.newzkl.platform.base.biz.order.model.pallet.PalletFreightSkuItem;
import com.newzkl.platform.base.biz.order.model.pallet.PalletOrderRequest;
import com.newzkl.platform.base.biz.order.model.pallet.PalletOrderSkuItem;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import com.newzkl.platform.plugin.scm.config.PlatformApiConfig;
import com.newzkl.platform.plugin.scm.gateway.PlatformGateway;
import com.newzkl.platform.plugin.scm.model.PalletSpuQuery;
import com.newzkl.platform.plugin.scm.spi.PlatformGoodsSpiImpl;
import com.newzkl.platform.plugin.scm.spi.PlatformOrderSpiImpl;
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
    private static final long SKU_ID = 9007199254740995L;
    private static final String DETAIL = """
            {"spu":{"id":"9007199254740993","outSpuId":"stale","dealNum":null,"unitPrice":"118.00",
                    "tags":[{"code":"FREE_SHIPPING"},{"code":"NEW_PRODUCT"}]},
             "skuList":[{"id":"9007199254740995","spuId":"9007199254740993","supplyPrice":"5.50","stock":null}]}
            """;

    @Test
    void queriesPalletAndSendsTheSameSkuIdToBothOrderEndpoints() throws IOException {
        Map<String, String> requests = new ConcurrentHashMap<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String route = exchange.getRequestURI().getPath();
            requests.put(route, new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            String data = switch (route) {
                case "/api/goods/selectList" -> "{\"total\":1,\"records\":[" + DETAIL + "]}";
                case "/api/goods/selectDetail" -> DETAIL;
                case "/api/order/submit" -> "{\"palletOrderNum\":\"P1\"}";
                case "/api/order/freight" -> "123";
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
            PalletGoodsService goods = new PalletGoodsService();
            SpuRepository repository = mock(SpuRepository.class);
            when(repository.spuId(SpuEnum.ChannelType.OUT, Long.toString(SPU_ID))).thenReturn(1L);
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
            PlatformGoodsSpiImpl sync = new PlatformGoodsSpiImpl();
            ReflectionTestUtils.setField(sync, "platformGateway", gateway);
            ReflectionTestUtils.setField(sync, "apiConfig", config);
            var snapshot = sync.getProductById(Long.toString(SPU_ID));
            assertEquals(Long.toString(SPU_ID), snapshot.getOutSpuId());
            assertEquals(Long.toString(SKU_ID), snapshot.getSkuList().getFirst().getOutSkuId());
            var listBody = JSONUtil.parseObj(requests.get("/api/goods/selectList"));
            assertEquals(7L, listBody.getLong("categoryId"));
            assertEquals(SPU_ID, listBody.getJSONArray("spuIdList").getLong(0));
            assertEquals(SPU_ID, JSONUtil.parseObj(requests.get("/api/goods/selectDetail")).getLong("id"));

            PlatformOrderSpiImpl orders = new PlatformOrderSpiImpl();
            ReflectionTestUtils.setField(orders, "platformGateway", gateway);
            PalletOrderSkuItem item = new PalletOrderSkuItem();
            item.setOutSkuId(Long.toString(SKU_ID));
            item.setNum(2);
            orders.createOrder(new PalletOrderRequest("SCM-1", null, List.of(item), null));
            PalletFreightSkuItem freightItem = new PalletFreightSkuItem();
            freightItem.setOutSkuId(item.getOutSkuId());
            freightItem.setNum(2);
            orders.calculateFreight(new PalletFreightRequest(null, null, null, null, List.of(freightItem)));
            for (String path : List.of("/api/order/submit", "/api/order/freight")) {
                var sku = JSONUtil.parseObj(requests.get(path)).getJSONArray("orderGoodsList").getJSONObject(0);
                assertEquals(SKU_ID, sku.getLong("skuId"));
                assertEquals(2, sku.getInt("count"));
            }
        } finally {
            server.stop(0);
        }
    }
}
