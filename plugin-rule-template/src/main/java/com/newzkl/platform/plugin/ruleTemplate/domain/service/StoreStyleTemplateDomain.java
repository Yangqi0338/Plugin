package com.newzkl.platform.plugin.ruleTemplate.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleTemplateDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleTemplateQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.ApplyModelShopReq;
import com.newzkl.platform.plugin.ruleTemplate.model.req.AuditModelShopReq;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StoreStyleTemplateReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleTemplateRes;

/**
 * 门店样式模板管理
 *
 * <p>维护模板首页与样式集合，校验个人模板归属及样板模板管理权。</p>
 */
public interface StoreStyleTemplateDomain {
    /**
     * 创建个人样式模板。
     *
     * <p>空创建时同步创建首页，指定来源时完整复制已审核且启用的样板模板。</p>
     *
     * @param req 模板信息及可选来源模板 ID
     * @return 已创建且绑定样式集合的个人模板
     */
    StoreStyleTemplateDTO create(StoreStyleTemplateReq req);

    /**
     * 使用已审核启用的样板模板创建个人引用模板。
     *
     * <p>一次完成模板、样式及选品复制，并发布模板创建节点</p>
     *
     * @param req 模板创建请求，必须包含样板模板编码
     * @return 已创建的个人引用模板
     */
    StoreStyleTemplateDTO useModelShop(StoreStyleTemplateReq req);

    /**
     * 将个人模板或可用样板模板完整复制为个人模板。
     *
     * @param code 本人模板或审核通过且启用的样板模板 ID
     * @return 含全部独立样式及首页编码的新个人模板
     */
    StoreStyleTemplateDTO copy(String code);

    /**
     * 申请将个人模板作为样板模板。
     *
     * @param req 当前账号个人模板 ID 及样板模板展示信息
     * @return 独立复制且处于待审核状态的样板模板
     */
    StoreStyleTemplateDTO applyModelShop(ApplyModelShopReq req);

    /**
     * 审核样板模板申请。
     *
     * @param req 待审核模板 ID、通过或拒绝结果及审核说明
     */
    void auditModelShop(AuditModelShopReq req);

    /**
     * 分页查询个人模板或样板模板。
     *
     * <p>个人模板限定当前账号，普通账号仅可查询已审核且启用的样板模板。</p>
     *
     * @param query 分页及模板条件，未指定模板类型时查询个人模板
     * @return 模板分页及各模板关联的样式集合
     */
    Page<StoreStyleTemplateRes> page(StoreStyleTemplateQuery query);

    /**
     * 获取已存在的样式模板。
     *
     * @param id 模板 ID
     * @return 已存在的模板
     */
    StoreStyleTemplateDTO detail(String code);

    /**
     * 设置系统默认模板。
     *
     * <p>仅管理端可操作，原 DEFAULT 模板降为 ENABLE，所选模板设为 DEFAULT，样式状态不变。</p>
     *
     * @param code 模板 code
     */
    void setDefault(String code);

    /**
     * 更新样式模板信息。
     *
     * @param req 模板 ID 及需要更新的展示信息或状态，样板模板须有管理权限
     */
    void update(StoreStyleTemplateReq req);

    /**
     * 删除样式模板及其样式集合。
     *
     * @param id 模板 ID，模板内不得存在已发布样式
     */
    void delete(String code);

}
