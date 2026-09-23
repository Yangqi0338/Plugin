package com.newzkl.platform.plugin.ruleTemplate.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.ModelShopDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.ModelShopDataQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.ApplyModelShopReq;
import com.newzkl.platform.plugin.ruleTemplate.model.req.AuditModelShopReq;
import com.newzkl.platform.plugin.ruleTemplate.model.req.ModelShopUpdateReq;
import com.newzkl.platform.plugin.ruleTemplate.model.query.ModelShopQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.res.ModelShopDataRes;
import com.newzkl.platform.plugin.ruleTemplate.model.res.ModelShopStyleRes;
import com.newzkl.platform.plugin.ruleTemplate.model.res.ModelShopRes;

import java.util.List;

/**
 * @author niu
 * @description: 样板店接口
 * @date 2024/4/7 16:00
 */
public interface ModelShopDomain {

    /**
     * 申请成为样板店
     * @param req
     * @return
     */
    void applyModelShop(ApplyModelShopReq req);

    /**
     * 审核样板店
     * @param req
     */
    void auditModelShop(AuditModelShopReq req);

    /**
     * 查询样板店分页
     * @param req
     * @return
     */
    Page<ModelShopRes> queryModelShopPage(ModelShopQuery req);

    /**
     * 样板店数据
     */
    ModelShopDataRes modelShopData(ModelShopDataQuery query);

    /**
     * 根据styleCode查询样板店
     * @param styleCode 样式编码
     * @return 样板店信息
     */
    ModelShopDTO queryByStyleCode(String styleCode);

    /**
     * 根据id查询样板店
     */
    ModelShopDTO queryById(Long id);

    /**
     * 样板店列表
     * 脉脉通展示
     */
    List<ModelShopStyleRes> queryModelShopList();

    /**
     * 删除样板店
     */
    void deleteModelShop(Long id);

    /**
     * 修改样板店
     */
    void updateModelShop(ModelShopUpdateReq req);

    /**
     * 修改总使用门店数
     */
    void updateTotalUseStoreNum(Long storeId, Long modelShopId);
}
