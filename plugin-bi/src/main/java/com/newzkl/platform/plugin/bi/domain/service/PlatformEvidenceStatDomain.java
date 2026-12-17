package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.plugin.bi.model.res.platform.AiWorkbenchLandingRes;
import com.newzkl.platform.plugin.bi.model.res.platform.PlatformHomePageRes;

/**
 * 平台可信存证网络统计领域服务(平台级, 与门店无关)
 *
 * <p>数字与 /bi/admin 区块链接口同源; 平台级不按主体过滤</p>
 */
public interface PlatformEvidenceStatDomain {

    /**
     * 数字底座首页(数据汇聚中心)总览
     *
     * <p>页面全量指标一次组装, 口径未定义/依赖未落地的字段保持 null(见 Res 字段 TODO 标注)</p>
     *
     * @return 页面全量指标
     */
    PlatformHomePageRes homePage();

    /**
     * 数字中台 AI 工作台落地页统计
     *
     * @return 落地页指标 (入驻供应商/链上存证/今日 AI 生成; 数据资产登记口径未定保持 null)
     */
    AiWorkbenchLandingRes aiWorkbenchLanding();
}
