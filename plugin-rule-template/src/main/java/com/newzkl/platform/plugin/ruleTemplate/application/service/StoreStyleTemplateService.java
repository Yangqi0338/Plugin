package com.newzkl.platform.plugin.ruleTemplate.application.service;

import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleTemplateDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleTemplateQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StoreStyleTemplateReq;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StyleReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleAppDetailRes;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleTemplateAppRes;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleTemplateRes;
import java.util.List;

/**
 * 门店样式模板使用与展示用例
 */
public interface StoreStyleTemplateService {

    /**
     * 创建样式模板；引用样板模板时同步复制其商品选品。
     *
     * @param req 模板创建请求
     * @return 创建后的模板
     */
    StoreStyleTemplateDTO create(StoreStyleTemplateReq req);

    StoreStyleTemplateRes detail(String code);

    StoreStyleTemplateDTO copy(String code);

    /**
     * 使用模板首页
     *
     * <p>样板模板先复制为个人模板再选品发布，个人模板直接发布绑定首页</p>
     *
     * @param code 模板id
     */
    void use(String code);

    /**
     * 获取当前账号全部非样板模板的 APP 展示列表
     *
     * @param query 模板筛选条件，强制本人普通及引用模板并取消分页
     * @return 模板及绑定首页展示信息，空列表非 null
     */
    List<StoreStyleTemplateAppRes> list(StoreStyleTemplateQuery query);

    /**
     * 获取小程序当前门店的页面样式
     *
     * @param accountId 当前账号 ID
     * @param pageType 页面类型, 空或非 MINE_PAGE 时取已发布首页, MINE_PAGE 时取模板下的个人中心页
     * @return 对应页面类型的样式, 未找到时返回 null
     */
    StoreStyleAppDetailRes getStyle(Long accountId, StoreStyleEnum.PageType pageType);
}

