package com.newzkl.platform.plugin.notification.dynamic.domain.service;

import com.newzkl.platform.plugin.notification.dynamic.model.res.DynamicRes;

import java.util.List;

/**
 * 智能可信动态查询域
 *
 * @author noah
 */
public interface DynamicQueryDomain {

    /**
     * 最新可见动态
     *
     * <p>文案已渲染, 关闭类型被过滤, 集合非 null</p>
     *
     * @param size 返回条数
     * @return 动态集合, 按业务事件时间倒序
     */
    List<DynamicRes> latest(int size);
}
