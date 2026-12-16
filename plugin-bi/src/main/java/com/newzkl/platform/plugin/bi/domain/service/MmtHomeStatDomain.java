package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.plugin.bi.model.dto.MmtHomeScope;
import com.newzkl.platform.plugin.bi.model.dto.MmtHomeWindow;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeOverviewRes;

/**
 * MMT 首页经营数据统计领域
 */
public interface MmtHomeStatDomain {

    /**
     * 汇总八项经营数据
     *
     * @param scope 当前小中台范围
     * @param window 统计窗口
     * @return 经营数据及环比
     */
    MmtHomeOverviewRes overview(MmtHomeScope scope, MmtHomeWindow window);
}
