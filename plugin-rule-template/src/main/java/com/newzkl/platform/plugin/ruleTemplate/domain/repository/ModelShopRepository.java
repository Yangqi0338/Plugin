package com.newzkl.platform.plugin.ruleTemplate.domain.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import com.newzkl.platform.plugin.ruleTemplate.model.entity.ModelShopDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.req.AuditModelShopReq;
import com.newzkl.platform.plugin.ruleTemplate.model.query.ModelShopQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.res.ModelShopRes;

import java.util.List;

/**
 * @author niu
 * @description:
 * @date 2024/4/7 16:14
 */
public interface ModelShopRepository {

    /**
     * 新增样板店
     * @return
     */
    void create(ModelShopDTO modelShop);

    /**
     * 修改样板店
     * @return
     */
    void update(ModelShopDTO modelShop);

    /**
     * 审核样板店
     * @param req
     */
    void auditModelShop(AuditModelShopReq req);

    /**
     * 查询样板店分页
     * @param query
     * @return
     */
    Page<ModelShopRes> queryModelShopPage(ModelShopQuery query);

    /**
     * 查询样板店
     */
    ModelShopDTO queryByModelShop(ModelShopQuery query);

    /**
     * 查询样板店集合
     */
    List<ModelShopDTO> queryByModelShopList(ModelShopQuery query);

    /**
     * 根据styleCode查询样板店
     * @param styleCode 样式编码
     * @return 样板店信息
     */
    ModelShopDTO queryByStyleCode(String styleCode);

    /**
     * 删除样板店
     */
    void deleteModelShop(Long id);
}
