package com.newzkl.platform.plugin.scm.filter;

import cn.hutool.core.io.IoUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.plugin.openapi.model.constants.Constants;
import com.newzkl.platform.plugin.openapi.model.paths.OpenApiPaths.ScmNotify;
import com.newzkl.platform.plugin.openapi.model.util.SignatureUtil;
import com.newzkl.platform.plugin.scm.config.PlatformApiConfig;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * SCM 平台回调验签过滤器
 *
 * <p>校验 P 侧开发者通知的 app-id/sign/timestamp/random-number，使用 platform.api 凭证。</p>
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScmNotifySignatureFilter extends OncePerRequestFilter {

    private static final String NOTIFY_PATH_PREFIX = ScmNotify.BASE + "/";

    private final PlatformApiConfig apiConfig;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(NOTIFY_PATH_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (!HttpMethod.POST.name().equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }
        byte[] bodyBytes = IoUtil.readBytes(request.getInputStream());
        String body = new String(bodyBytes, StandardCharsets.UTF_8);
        String appId = request.getHeader(Constants.APP_ID);
        String sign = request.getHeader(Constants.SIGN);
        String timeStamp = request.getHeader(Constants.TIME_STAMP);
        String randomNumber = request.getHeader(Constants.RANDOM_NUMBER);
        if (StrUtil.hasBlank(appId, sign, timeStamp, randomNumber)
                || !appId.equals(apiConfig.getAppId())) {
            fail(response, "回调签名参数缺失");
            return;
        }
        String expected = SignatureUtil.notifySign(body, appId, apiConfig.getAppSecret(), timeStamp, randomNumber);
        if (!expected.equals(sign)) {
            fail(response, "回调签名校验失败");
            return;
        }
        filterChain.doFilter(new CachedBodyRequest(request, bodyBytes), response);
    }

    private void fail(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":500,\"message\":\"" + message + "\",\"data\":false}");
        response.getWriter().flush();
    }

    /**
     * 缓存 body 的请求包装
     */
    private static final class CachedBodyRequest extends HttpServletRequestWrapper {

        private final byte[] body;

        private CachedBodyRequest(HttpServletRequest request, byte[] body) {
            super(request);
            this.body = body;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream input = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override
                public boolean isFinished() {
                    return input.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener readListener) {
                }

                @Override
                public int read() {
                    return input.read();
                }
            };
        }

        @Override
        public BufferedReader getReader() {
            return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }
    }
}
