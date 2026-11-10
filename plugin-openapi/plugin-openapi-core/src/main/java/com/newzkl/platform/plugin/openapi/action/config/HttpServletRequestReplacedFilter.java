package com.newzkl.platform.plugin.openapi.action.config;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import com.newzkl.platform.base.common.ddd.action.duplicate.CachedBodyRequestWrapper;
import org.springframework.stereotype.Component;


import java.io.IOException;

/**
 * @author niu
 * @description: 过滤器
 * @date 2023/5/12 19:12
 */
@Component
public class HttpServletRequestReplacedFilter implements Filter {
    
    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        Filter.super.init(filterConfig);
    }

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain filterChain) throws IOException, ServletException {
        // 请求体流只能读一次, 此处换成可重读的缓存包装, 下游签名校验与 @RequestBody 绑定皆能再取报文;
        // 防重复提交过滤器已包装过的直接放行, 勿双重包装
        if (servletRequest instanceof HttpServletRequest httpRequest
                && !(servletRequest instanceof CachedBodyRequestWrapper)) {
            filterChain.doFilter(new CachedBodyRequestWrapper(httpRequest), servletResponse);
            return;
        }
        filterChain.doFilter(servletRequest, servletResponse);
    }

    @Override
    public void destroy() {
        Filter.super.destroy();
    }
}
