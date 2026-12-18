package com.newzkl.platform.plugin.openapi.action.config;

import com.alibaba.fastjson.JSON;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.action.auth.SecurityContextFilter;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.openapi.domain.DeveloperApi;
import com.newzkl.platform.plugin.openapi.model.constants.Constants;
import com.newzkl.platform.plugin.openapi.model.util.DeveloperContextUtil;
import com.newzkl.platform.plugin.openapi.model.util.SignatureUtil;
import com.newzkl.platform.plugin.openapi.model.vo.DeveloperAuthVO;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 开放平台签名过滤器测试
 *
 * <p>锁定：关闭 10 秒时间窗后，过期时间戳在签名正确时放行；
 * appId/sign 必填与签名比对保持不变；认证上下文 accountId 以 String 写入，
 * 开发者上下文保留 Long。</p>
 *
 * @author KC
 */
@DisplayName("开放平台签名过滤器")
class SignatureFilterTest {

    private static final String APP_ID = "app-1";
    private static final String SECRET = "secret-1";
    private static final String RANDOM_NUMBER = "random-1";
    private static final Long ACCOUNT_ID = 1001L;

    private SignatureFilter filter;

    @BeforeEach
    void setUp() {
        filter = new SignatureFilter();
        DeveloperApi developerApi = appId -> APP_ID.equals(appId)
                ? new DeveloperAuthVO(APP_ID, ACCOUNT_ID, SECRET)
                : null;
        ReflectionTestUtils.setField(filter, "developerApi", developerApi);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.remove();
        DeveloperContextUtil.remove();
    }

    @Test
    @DisplayName("待审列表未传 client 时，验签后请求头与上下文均为渠道端")
    void pendingPageUsesChannelClient() throws Exception {
        MockHttpServletRequest request = request(System.currentTimeMillis(), null);
        request.setRequestURI("/api/v1/spus/supplier/pending/page");
        assertChannelClient(request);
    }

    @Test
    @DisplayName("签名请求自带的 client 不改变渠道身份")
    void signedRequestOverridesIncomingClient() throws Exception {
        MockHttpServletRequest request = request(System.currentTimeMillis(), null);
        request.addHeader("Client", "admin");
        assertChannelClient(request);
    }

    private void assertChannelClient(MockHttpServletRequest request) throws Exception {
        AtomicBoolean invoked = new AtomicBoolean();
        new SecurityContextFilter().doFilter(request, new MockHttpServletResponse(), (req, res) ->
                filter.doFilter(req, res, (downstream, response) -> {
                    invoked.set(true);
                    assertEquals(AccountEnum.Client.CHANNEL, SecurityUtils.getRequestClient());
                    assertEquals(AccountEnum.Client.CHANNEL, SecurityUtils.getClient());
                    HttpServletRequest signed = (HttpServletRequest) downstream;
                    assertEquals("channel", signed.getHeader("CLIENT"));
                    assertEquals(List.of("channel"), Collections.list(signed.getHeaders("client")));
                    assertEquals(1, Collections.list(signed.getHeaderNames()).stream()
                            .filter("client"::equalsIgnoreCase).count());
                    assertEquals(APP_ID, signed.getHeader(Constants.APP_ID));
                }));
        assertTrue(invoked.get());
        assertNull(SecurityUtils.getClientOrNull());
    }

    @Test
    @DisplayName("过期时间戳且签名正确：放行")
    void expiredTimestampAccepted() throws Exception {
        MockHttpServletRequest request = request(System.currentTimeMillis() - 60_000L, null);
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean invoked = new AtomicBoolean(false);
        FilterChain chain = (req, res) -> invoked.set(true);

        filter.doFilter(request, response, chain);

        assertTrue(invoked.get(), "过期时间戳不应被拦截");
        assertFalse(body(response).contains("已超时"));
    }

    @Test
    @DisplayName("签名通过后 accountId 以 String 写入上下文")
    void accountIdContextIsString() throws Exception {
        MockHttpServletRequest request = request(System.currentTimeMillis(), null);
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean invoked = new AtomicBoolean(false);
        AtomicReference<Long> developerAccountId = new AtomicReference<>();
        FilterChain chain = (req, res) -> {
            invoked.set(true);
            developerAccountId.set(DeveloperContextUtil.get(Constants.ACCOUNT_ID, Long.class));
        };

        filter.doFilter(request, response, chain);

        assertTrue(invoked.get());
        assertEquals(ACCOUNT_ID, SecurityUtils.getAccountId());
        assertEquals(ACCOUNT_ID, developerAccountId.get());
    }

    @Test
    @DisplayName("accountId 为空：上下文保持空值语义")
    void nullAccountIdContext() throws Exception {
        SignatureFilter nullAccountFilter = new SignatureFilter();
        ReflectionTestUtils.setField(nullAccountFilter, "developerApi",
                (DeveloperApi) appId -> new DeveloperAuthVO(APP_ID, null, SECRET));
        MockHttpServletRequest request = request(System.currentTimeMillis(), null);
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean invoked = new AtomicBoolean(false);
        FilterChain chain = (req, res) -> invoked.set(true);

        nullAccountFilter.doFilter(request, response, chain);

        assertTrue(invoked.get());
        assertNull(SecurityUtils.getAccountId());
        assertEquals("", SecurityContextHolder.get(TokenConstants.DETAILS_ACCOUNT_ID, String.class));
    }

    @Test
    @DisplayName("签名错误：仍拒绝")
    @ExtendWith(OutputCaptureExtension.class)
    void wrongSignRejected(CapturedOutput output) throws Exception {
        MockHttpServletRequest request = request(System.currentTimeMillis(), "bad-sign");
        request.setContent("{\"name\":\"private-product\"}".getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean invoked = new AtomicBoolean(false);
        FilterChain chain = (req, res) -> invoked.set(true);

        filter.doFilter(request, response, chain);

        assertFalse(invoked.get());
        assertTrue(body(response).contains("sign签名失败"));
        assertTrue(output.getAll().contains("reason=SIGN_MISMATCH"));
        assertTrue(output.getAll().contains("requestId="));
        assertTrue(output.getAll().contains("bodyHash="));
        for (String sensitive : new String[]{SECRET, "private-product", "bad-sign", RANDOM_NUMBER, APP_ID}) {
            assertFalse(output.getAll().contains(sensitive));
        }
    }

    @Test
    @DisplayName("appId 缺失：仍拒绝")
    void missingAppIdRejected() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/test");
        request.setContentType("application/json");
        request.setContent("{}".getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean invoked = new AtomicBoolean(false);
        FilterChain chain = (req, res) -> invoked.set(true);

        filter.doFilter(request, response, chain);

        assertFalse(invoked.get());
        assertTrue(body(response).contains("appId不能为空"));
    }

    /**
     * 构造带合法签名的 POST 请求
     *
     * @param timestamp    时间戳
     * @param signOverride 非空时覆盖签名
     * @return 请求
     */
    private static MockHttpServletRequest request(long timestamp, String signOverride) {
        String body = "{}";
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/test");
        request.setContentType("application/json");
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        request.addHeader(Constants.APP_ID, APP_ID);
        request.addHeader(Constants.TIME_STAMP, String.valueOf(timestamp));
        request.addHeader(Constants.RANDOM_NUMBER, RANDOM_NUMBER);
        request.addHeader(Constants.SIGN, signOverride == null ? sign(body, timestamp) : signOverride);
        return request;
    }

    /**
     * 按过滤器实际写出的默认编码读取响应
     *
     * @param response 响应
     * @return 响应文本
     */
    private static String body(MockHttpServletResponse response) {
        return new String(response.getContentAsByteArray(), Charset.defaultCharset());
    }

    /**
     * 按服务端算法计算签名
     *
     * @param body      JSON 报文
     * @param timestamp 时间戳
     * @return 小写 MD5
     */
    private static String sign(String body, long timestamp) {
        Map<String, Object> params = JSON.parseObject(body, Map.class);
        params.put(Constants.APP_ID, APP_ID);
        params.put(Constants.TIME_STAMP, String.valueOf(timestamp));
        params.put(Constants.RANDOM_NUMBER, RANDOM_NUMBER);
        return SignatureUtil.sign(params, SECRET, Constants.SIGN);
    }
}
