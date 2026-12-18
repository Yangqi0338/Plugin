package com.newzkl.platform.plugin.openapi.action.config;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;

import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.plugin.openapi.model.constants.Constants;
import com.newzkl.platform.plugin.openapi.domain.DeveloperApi;
import com.newzkl.platform.plugin.openapi.model.vo.DeveloperAuthVO;
import com.newzkl.platform.plugin.openapi.model.util.DeveloperContextUtil;
import com.newzkl.platform.plugin.openapi.model.util.SignatureUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * @author fang
 */
@Slf4j
@Component
public class SignatureFilter implements Filter {

    @Autowired
    private DeveloperApi developerApi;

    LoadingCache<String, DeveloperAuthVO> loadingCache = CacheBuilder.newBuilder()
            .maximumSize(20)
            .expireAfterWrite(7, TimeUnit.DAYS)
            .build(new CacheLoader<String, DeveloperAuthVO>() {
                @Nullable
                @Override
                public DeveloperAuthVO load(@Nullable String key){
                    return developerApi.getDeveloperSecret(key);
                }
            });

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain filterChain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        if (request.getMethod().equals(HttpMethod.POST.name())) {
            String bodyInfo = "";
            String stage = "HEADERS";
            //开发者id
            String appId = request.getHeader(Constants.APP_ID);
            //开发者的sign
            String developerSign = request.getHeader(Constants.SIGN);
            // 按需求关闭 10 秒时间窗：过期 timeStamp 不再拦截，签名校验保持不变
            // String timestamp = request.getHeader(Constants.TIME_STAMP);
            try {
                if (StrUtil.isBlank(appId)) {
                    logFailure(request, "MISSING_APP_ID", bodyInfo, null);
                    failResponse(servletResponse,"appId不能为空");
                    return;
                }
                if (StrUtil.isBlank(developerSign)) {
                    logFailure(request, "MISSING_SIGN", bodyInfo, null);
                    failResponse(servletResponse,"sign不能为空");
                    return;
                }
                // 按需求关闭 10 秒时间窗，过期时间戳不再返回“已超时”
                // if (!validateTimestamp(timestamp)) {
                //     failResponse(servletResponse,"已超时");
                //     return;
                // }
                //开发者的密钥
                stage = "DEVELOPER_LOOKUP";
                DeveloperAuthVO developer = loadingCache.get(appId);
                String secret = developer.secret();
                //获取参数Map
                stage = "READ_BODY";
                InputStream is = request.getInputStream();
                bodyInfo = IOUtils.toString(is, "utf-8");

                stage = "PARSE_BODY";
                Map<String, Object> params = buildParam(bodyInfo, request);
                //根据不同的请求参数进行验签
                stage = "VERIFY";
                String sign = SignatureUtil.sign(params, secret, "sign");
                if (!sign.equals(developerSign)) {
                    //把返回值输出到客户端
                    failResponse(servletResponse,"sign签名失败");
                    logFailure(request, "SIGN_MISMATCH", bodyInfo, null);
                    return;
                } else {
                    stage = "SET_CONTEXT";
                    Long accountId = developer.accountId();
                    //存储账号ID
                    DeveloperContextUtil.set(Constants.ACCOUNT_ID, accountId);
                    SecurityContextHolder.set(TokenConstants.DETAILS_ACCOUNT_ID, accountId);
                    SecurityContextHolder.set(TokenConstants.DETAILS_COMPANY_ROLE, AccountEnum.Identity.CHANNEL.getCode());
                }
            } catch (Exception e) {
                logFailure(request, stage, bodyInfo, e);
                failResponse(servletResponse,"sign签名失败");
                return;
            }
            try {
                // 通用过滤器已读取原始 client，验签通过后同步更新上下文和下游请求头。
                String client = AccountEnum.Client.CHANNEL.getCode();
                SecurityContextHolder.set(TokenConstants.REQUEST_CLIENT, client);
                filterChain.doFilter(withChannelClient(request, client), servletResponse);
            } finally {
                DeveloperContextUtil.remove();
            }
        } else {
            ThrowsException.exception(BaseErrorCode.REMOTE, "仅支持POST请求");
        }
    }

    private HttpServletRequest withChannelClient(HttpServletRequest request, String client) {
        return new HttpServletRequestWrapper(request) {
            @Override
            public String getHeader(String name) {
                return TokenConstants.REQUEST_CLIENT.equalsIgnoreCase(name) ? client : super.getHeader(name);
            }

            @Override
            public Enumeration<String> getHeaders(String name) {
                return TokenConstants.REQUEST_CLIENT.equalsIgnoreCase(name)
                        ? Collections.enumeration(Collections.singleton(client)) : super.getHeaders(name);
            }

            @Override
            public Enumeration<String> getHeaderNames() {
                var names = Collections.list(super.getHeaderNames());
                names.removeIf(TokenConstants.REQUEST_CLIENT::equalsIgnoreCase);
                names.add(TokenConstants.REQUEST_CLIENT);
                return Collections.enumeration(names);
            }
        };
    }

    private void logFailure(HttpServletRequest request, String reason, String body, Exception error) {
        Throwable cause = error != null && error.getCause() != null ? error.getCause() : error;
        log.warn("[openapi] reason={} uri={} requestId={} appIdHash={} bodyHash={} timestampPresent={} errorType={}",
                reason, request.getRequestURI(), SignatureUtil.logHash(request.getHeader(Constants.RANDOM_NUMBER)),
                SignatureUtil.logHash(request.getHeader(Constants.APP_ID)), SignatureUtil.logHash(body),
                StrUtil.isNotBlank(request.getHeader(Constants.TIME_STAMP)), cause == null ? "-" : cause.getClass().getSimpleName());
    }

    private Map<String,Object> buildParam(String bodyInfo,HttpServletRequest request){
        Map<String, Object> params = null;
        if(StrUtil.isEmpty(bodyInfo)){
            params = new HashMap<String, Object>();
        } else {
            params = JSON.parseObject(bodyInfo,Map.class);
        }
        params.put(Constants.APP_ID, request.getHeader(Constants.APP_ID));
        params.put(Constants.SIGN, request.getHeader(Constants.SIGN));
        params.put(Constants.RANDOM_NUMBER, request.getHeader(Constants.RANDOM_NUMBER));
        params.put(Constants.TIME_STAMP, request.getHeader(Constants.TIME_STAMP));
        return params;
    }

    // 时间窗校验按需求关闭；恢复时取消本方法及 doFilter 中调用处注释
    // public static boolean validateTimestamp(String timestamp) {
    //     if (timestamp == null) {
    //         return false;
    //     }
    //
    //     Date date = new Date(Long.parseLong(timestamp));
    //     return !date.before(new Date(System.currentTimeMillis() - 10000));
    // }

    /**
     * 异常响应
     * @param servletResponse
     * @param failMsg
     * @throws IOException
     */
    private void failResponse(ServletResponse servletResponse, String failMsg) throws IOException {
        ServletOutputStream out = servletResponse.getOutputStream();
        out.write(JSON.toJSONString(PlatformResult.fail(failMsg)).getBytes());
        out.flush();
        out.close();
    }
}