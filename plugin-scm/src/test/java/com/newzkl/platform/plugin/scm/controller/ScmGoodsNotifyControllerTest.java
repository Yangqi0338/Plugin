package com.newzkl.platform.plugin.scm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.service.ThirdPartyGoodsDomain;
import com.newzkl.platform.base.biz.goods.domain.spi.ThirdPartyGoodsRecordProcessor;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLockAspect;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PalletGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.plugin.openapi.model.constants.Constants;
import com.newzkl.platform.plugin.openapi.model.util.SignatureUtil;
import com.newzkl.platform.plugin.scm.config.PlatformApiConfig;
import com.newzkl.platform.plugin.scm.filter.ScmNotifySignatureFilter;
import com.newzkl.platform.plugin.scm.gateway.PlatformGateway;
import com.newzkl.platform.plugin.scm.service.ScmGoodsNotifyService;
import org.junit.jupiter.api.BeforeEach;
import com.newzkl.platform.plugin.scm.event.GoodsMetadataRefreshEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.concurrent.TimeUnit;

import static com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum.LE_TAI;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ScmGoodsNotifyControllerTest {

    @Mock private ApplicationEventPublisher events;
    @Mock private SpuRepository repository;
    @Mock private ThirdPartyGoodsRecordProcessor processor;
    @Mock private ThirdPartyGoodsDomain domain;
    @Mock private PlatformGateway gateway;
    @InjectMocks private ScmGoodsNotifyService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = createMvc(service);
    }

    private MockMvc createMvc(ScmGoodsNotifyService target) {
        PlatformApiConfig config = new PlatformApiConfig();
        config.setAppId("test-app");
        config.setAppSecret("test-secret");
        return MockMvcBuilders.standaloneSetup(new ScmGoodsNotifyController(target, events))
                .addFilters(new ScmNotifySignatureFilter(config)).build();
    }

    @Test
    void signedMetadataRefreshPublishesOnlyAnEvent() throws Exception {
        String body = "{\"eventType\":\"GOODS_METADATA_REFRESH\"}";
        send(body, body).andExpect(jsonPath("$.success").value(true));
        verify(events).publishEvent(new GoodsMetadataRefreshEvent());
        verifyNoInteractions(repository, processor, domain, gateway);
    }

    @Test
    void failedListenerRejectsDeliveryForRetry() throws Exception {
        String body = "{\"eventType\":\"GOODS_METADATA_REFRESH\"}";
        org.mockito.Mockito.doThrow(new IllegalStateException()).when(events).publishEvent(new GoodsMetadataRefreshEvent());
        send(body, body).andExpect(jsonPath("$.success").value(false));
        verifyNoInteractions(repository, processor, domain, gateway);
    }

    @Test
    void rejectsMixedOrUnsignedRefresh() throws Exception {
        String body = "{\"eventType\":\"GOODS_METADATA_REFRESH\"}";
        String mixed = "{\"eventType\":\"GOODS_METADATA_REFRESH\",\"spuId\":42}";
        send("{}", body).andExpect(jsonPath("$.code").value(500)).andExpect(jsonPath("$.data").value(false));
        send(mixed, mixed).andExpect(jsonPath("$.success").value(false));
        verifyNoInteractions(events, repository, processor, domain, gateway);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"spuId\":42}",
            "{\"spuId\":42,\"accountId\":6,\"skuIdList\":[21],\"priceUp\":true,\"occurredAt\":\"2026-12-01 10:00:00\"}",
            "{\"spuIdList\":[42,\"42\"],\"sourceState\":2,\"newState\":3}"
    })
    void acceptsSignedConsumerBodiesAndSkipsUnselectedGoods(String body) throws Exception {
        when(repository.spuId(SpuEnum.ChannelType.OUT, "42", LE_TAI)).thenReturn(null);
        send(body, body).andExpect(jsonPath("$.code").value(200)).andExpect(jsonPath("$.data").value(true));
        verify(repository).spuId(SpuEnum.ChannelType.OUT, "42", LE_TAI);
        verifyNoInteractions(processor, domain, gateway);
    }

    @Test
    void rejectsChangedBodyBeforeLookingUpGoods() throws Exception {
        send("{\"spuId\":42}", "{\"spuId\":43}")
                .andExpect(jsonPath("$.code").value(500)).andExpect(jsonPath("$.data").value(false));
        verifyNoInteractions(repository, processor, domain, gateway);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"spuIdList\":[]}", "{\"spuId\":0}", "{\"spuId\":1.5}", "{\"spuId\":\" \"}",
            "{\"spuId\":9223372036854775808}", "{\"spuIdList\":[42,null]}", "{\"spuId\":42,\"spuIdList\":[43]}"})
    void rejectsInvalidBatchBeforeProcessingAnyItem(String body) throws Exception {
        send(body, body).andExpect(jsonPath("$.code").value(not(200)))
                .andExpect(jsonPath("$.success").value(false)).andExpect(jsonPath("$.data").value(false));
        verifyNoInteractions(repository, processor, domain, gateway);
    }

    @Test
    void continuesAfterAnItemFailsButRejectsTheWholeDelivery() throws Exception {
        String body = "{\"spuIdList\":[42,43,42],\"newState\":2}";
        when(repository.spuId(SpuEnum.ChannelType.OUT, "42", LE_TAI)).thenReturn(123L);
        when(repository.spuId(SpuEnum.ChannelType.OUT, "43", LE_TAI)).thenReturn(null);
        when(processor.sync(LE_TAI, "42", body)).thenThrow(new IllegalStateException("write failed"));
        send(body, body).andExpect(jsonPath("$.code").value(not(200)))
                .andExpect(jsonPath("$.success").value(false)).andExpect(jsonPath("$.data").value(false));
        verify(processor).sync(LE_TAI, "42", body);
        verify(repository).spuId(SpuEnum.ChannelType.OUT, "43", LE_TAI);
        verifyNoInteractions(domain, gateway);
    }

    @Test
    void retriesTimeoutAndAcknowledgesOnlyAfterConfirmedDown() throws Exception {
        String body = "{\"spuIdList\":[42],\"newState\":3}";
        when(repository.spuId(SpuEnum.ChannelType.OUT, "42", LE_TAI)).thenReturn(123L);
        when(processor.sync(LE_TAI, "42", body))
                .thenThrow(new BusinessException(SpuErrorCode.THIRD_PARTY_DATA_UNAVAILABLE));
        when(gateway.getSupplierSpuPage(any())).thenReturn(null).thenReturn(new Page<>());
        send(body, body).andExpect(jsonPath("$.code").value(not(200)))
                .andExpect(jsonPath("$.success").value(false)).andExpect(jsonPath("$.data").value(false));
        verifyNoInteractions(domain);

        when(domain.syncSpuOutState("42", PalletGoodsEnum.OutState.OFF_SHELF, LE_TAI)).thenReturn(123L);
        send(body, body).andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.success").value(true)).andExpect(jsonPath("$.data").value(true));
        verify(domain).syncSpuOutState("42", PalletGoodsEnum.OutState.OFF_SHELF, LE_TAI);
    }

    @Test
    void entersDistributedLockThroughServiceProxyAndRejectsContention() throws Exception {
        RedissonClient redis = mock(RedissonClient.class);
        RLock lock = mock(RLock.class);
        when(redis.getLock("DistributedLock:scm:goods:notify:42")).thenReturn(lock);
        when(lock.tryLock(3, -1, TimeUnit.SECONDS)).thenReturn(false, true);
        when(lock.isLocked()).thenReturn(false, true);
        when(lock.isHeldByCurrentThread()).thenReturn(true);
        AspectJProxyFactory factory = new AspectJProxyFactory(service);
        factory.addAspect(new DistributedLockAspect(redis));
        mvc = createMvc(factory.getProxy());
        String body = "{\"spuId\":42}";
        send(body, body).andExpect(jsonPath("$.success").value(false));
        verifyNoInteractions(repository, processor, domain, gateway);

        when(repository.spuId(SpuEnum.ChannelType.OUT, "42", LE_TAI)).thenReturn(null);
        send(body, body).andExpect(jsonPath("$.success").value(true));
        verify(repository).spuId(SpuEnum.ChannelType.OUT, "42", LE_TAI);
        verify(lock).unlock();
    }

    private ResultActions send(String body, String signedBody) throws Exception {
        String signature = SignatureUtil.notifySign(signedBody, "test-app", "test-secret", "123", "456");
        return mvc.perform(post("/scm/notify/goods").contentType(MediaType.APPLICATION_JSON).content(body)
                .header(Constants.APP_ID, "test-app").header(Constants.SIGN, signature)
                .header(Constants.TIME_STAMP, "123").header(Constants.RANDOM_NUMBER, "456"))
                .andExpect(status().isOk());
    }
}
