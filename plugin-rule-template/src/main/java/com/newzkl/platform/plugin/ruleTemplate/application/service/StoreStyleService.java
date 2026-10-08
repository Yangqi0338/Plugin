package com.newzkl.platform.plugin.ruleTemplate.application.service;

import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StoreStyleReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.AppPageRes;

import java.util.List;

/**
 * 门店样式应用服务
 *
 * @author KC
 */
public interface StoreStyleService {

    /**
     * 创建门店样式(带样板店时复制样板店铺货行上架 + 扣商品位)
     *
     * @param req 新增入参
     */
    void create(StoreStyleReq req);

    /**
     * 使用门店样式
     *
     * @param styleCode 样式编码
     */
    void useStyle(String styleCode);

    /**
     * 设置默认门店样式（只有 Admin 和 Mmt_channel 能够调用）
     *
     * @param styleCode 样式编码
     */
    void setDefaultStyle(String styleCode);

    /**
     * 获取门店样式
     */
    StoreStyleDTO getModelShopStyle(Long accountId);

    /**
     * 按样式code取关联的页面路由列表
     *
     * <p>取样式 pageRouteIdList, 批量查 app_page 全字段返回;
     * pageStyleCodeList 仅报表标识, 不进本出参</p>
     *
     * @param styleCode 样式编码
     * @return 页面路由列表, 恒非 null
     */
    List<AppPageRes> getPageRoutes(String styleCode);

}