package com.newzkl.platform.plugin.ruleTemplate.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StyleQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StyleReq;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StyleUpdateReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StyleRes;

/**
 * 样式领域服务，管理模板内样式、归属校验及默认首页切换
 */
public interface StyleDomain {
    /**
     * 分页查询当前账号的样式
     *
     * <p>主数据为样式；不额外装配模板信息</p>
     *
     * @param query 样式筛选及分页条件；指定模板时校验模板归属
     * @return 当前账号的样式分页
     */
    Page<StyleRes> page(StyleQuery query);
    /**
     * 在当前账号的可编辑模板内新增启用状态样式，并登记样式编码
     *
     * @param req 所属模板、页面类型及样式内容；不允许直接指定发布状态
     * @return 持久化后的样式，含新生成的样式编码
     */
    StyleDTO create(StyleReq req);
    /**
     * 复制样式到指定模板并生成新编码。
     *
     * @param source 源样式
     * @param templateCode 目标模板编码
     * @return 新样式
     */
    StyleDTO copy(StyleDTO source, String templateCode);
    /**
     * 按编码更新本人样式，保留模板归属与创建人
     *
     * @param req 样式编码及更新内容；默认首页须保留 HOME_PAGE 类型
     */
    void updateByCode(StyleUpdateReq req);
    /**
     * 删除本人模板中的非默认首页样式，并移除模板编码列表中的关联
     *
     * @param styleCode 待删除的样式编码
     */
    void delete(String styleCode);

    /**
     * 按编码查询已激活的样式
     *
     * <p>主数据为样式；指定编码仅匹配 ACTIVE 状态</p>
     *
     * @param styleCode 门店绑定的样式编码；为空时返回 null
     * @return 首条匹配样式，无匹配时为 null
     */
    StyleDTO getActiveStyle(String styleCode);
    /**
     * 读取并校验样式及所属模板均可由当前账号编辑
     *
     * @param styleCode 待校验的样式编码
     * @return 通过归属校验的样式
     */
    StyleDTO detail(String styleCode);

    /**
     * 将模板内 HOME_PAGE 样式设为默认首页，并停用原首页的激活状态
     *
     * @param styleCode 待设为默认首页的样式编码
     */
    void setHomeStyle(String styleCode);
}
