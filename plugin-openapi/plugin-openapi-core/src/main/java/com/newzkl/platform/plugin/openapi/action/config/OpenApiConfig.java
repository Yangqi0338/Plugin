package com.newzkl.platform.plugin.openapi.action.config;

import com.newzkl.platform.plugin.openapi.domain.DeveloperApi;
import com.newzkl.platform.plugin.openapi.model.vo.DeveloperAuthVO;
import com.newzkl.platform.plugin.openapi.model.vo.DeveloperAuthVOBuilder;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.plugin.openapi.model.vo.DeveloperRes;
import com.newzkl.platform.plugin.openapi.domain.IDeveloperDomain;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @author muc_fang
 * @Description:
 * @date 2023/12/1510:13
 */
@Configuration
public class OpenApiConfig {

    private static final String[] SIGNED_API_URL_PATTERNS = {"/api/*", "/openapi/v1/*"};

    private final IDeveloperDomain developerDomain;

    public OpenApiConfig(IDeveloperDomain developerDomain) {
        this.developerDomain = developerDomain;
    }

    @Bean
    public DeveloperApi developerApi(){
        return new DeveloperApi() {
            @Override
            public DeveloperAuthVO getDeveloperSecret(String appId) {
                DeveloperRes developerRes = developerDomain.developerVOByAppId(appId);
                ThrowsException.isTrue(developerRes == null, BaseErrorCode.PARAM, "appId 错误");
                return DeveloperAuthVOBuilder.builder()
                        .appId(appId)
                        .accountId(developerRes.getAccountId())
                        .secret(developerRes.getSecret())
                        .build();
            }
        };
    }
    
    @Autowired
    private HttpServletRequestReplacedFilter httpServletRequestReplacedFilter;
    @Autowired
    private SignatureFilter signatureFilter;
    
    @Bean
    public FilterRegistrationBean httpServletRequestReplacedFilterRegistration() {
        FilterRegistrationBean registrationBean = new FilterRegistrationBean();
        registrationBean.setFilter(httpServletRequestReplacedFilter);
        // 验签和控制器需要分别读取同一请求体
        registrationBean.addUrlPatterns(SIGNED_API_URL_PATTERNS);
        //给自定义的filter设置顺序，值越小，优先级越高，建议可以稍微高一些，防止影响框架的一些filter
        registrationBean.setOrder(10);
        return registrationBean;
    }
    
    @Bean
    public FilterRegistrationBean<SignatureFilter> signatureFilterRegistration() {
        FilterRegistrationBean<SignatureFilter> filter = new FilterRegistrationBean<>();
        filter.setFilter(signatureFilter);
        filter.addUrlPatterns(SIGNED_API_URL_PATTERNS);
        filter.setName("signatureFilter");
        filter.setOrder(11);
        return filter;
    }
}
