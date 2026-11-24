package com.newzkl.platform.plugin.scm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.spi.GoodsPalletSpi;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletCategory;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.ApiCategoryVO;
import com.newzkl.platform.base.common.ddd.facade.ApiChannelSpuRelationVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.plugin.openapi.action.cmd.GoodsCmd;
import com.newzkl.platform.plugin.scm.gateway.PlatformGateway;
import com.newzkl.platform.plugin.scm.model.PalletCategoryQuery;
import com.newzkl.platform.plugin.scm.model.PalletSpuQuery;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 货盘选品服务
 *
 * <p>走 platform openapi {@link PlatformGateway} 获取商品/分类，直接返回 platform 数据结构</p>
 *
 * @author KC
 */
@Slf4j
@Service
public class PalletGoodsService {

    @Autowired
    private PlatformGateway platformGateway;

    @Autowired
    private GoodsPalletSpi goodsPalletSpi;

    @Autowired
    private SpuRepository spuRepository;

    /**
     * 货盘 SPU 分页
     *
     * @param spuQuery 查询条件
     * @return SPU 分页（platform openapi 结构）
     */
    public Page<ApiSpuDetailVO> palletSpuPage(PalletSpuQuery spuQuery) {
        // 构建请求参数（对应 GoodsCmd.StoreGoodsListReq）
        Map<String, Object> req = new java.util.HashMap<>();
        req.put("pageNo", spuQuery.getPageNo());
        req.put("pageSize", spuQuery.getPageSize());
        if (CollUtil.isNotEmpty(spuQuery.getSpuIdList())) {
            req.put("spuIdList", spuQuery.getSpuIdList());
        }
        if (cn.hutool.core.util.StrUtil.isNotBlank(spuQuery.getSpuName())) {
            req.put("spuName", spuQuery.getSpuName());
        }
        if (spuQuery.getCategoryId() != null) {
            req.put("categoryId", spuQuery.getCategoryId());
        }

        // 调用 platform openapi storeGoodsList
        Map<String, Object> result = platformGateway.getStoreGoodsList(req);

        if (result == null) {
            log.warn("[platform] storeGoodsList 返回 null");
            return new Page<>(spuQuery.getPageNo(), spuQuery.getPageSize());
        }

        // 解析分页数据
        Object records = result.get("records");
        if (!(records instanceof List)) {
            log.warn("[platform] storeGoodsList records 不是列表: {}", result);
            return new Page<>(spuQuery.getPageNo(), spuQuery.getPageSize());
        }

        Page<ApiSpuDetailVO> page = new Page<>(spuQuery.getPageNo(), spuQuery.getPageSize());

        // 解析总数
        Object total = result.get("total");
        if (total instanceof Number) {
            page.setTotal(((Number) total).longValue());
        }

        // 转换 records 列表为 ApiSpuDetailVO
        List<Map<String, Object>> recordList = (List<Map<String, Object>>) records;
        List<ApiSpuDetailVO> detailList = new ArrayList<>(recordList.size());
        for (Map<String, Object> record : recordList) {
            ApiSpuDetailVO detail = JSONUtil.toBean(JSONUtil.toJsonStr(record), ApiSpuDetailVO.class);
            if (detail != null) {
                // 设置 choose 字段：查询该商品是否已存在于本地商品库
                if (detail.getSpu() != null && detail.getSpu().getOutSpuId() != null) {
                    Long existSpuId = spuRepository.spuId(SpuEnum.ChannelType.OUT, detail.getSpu().getOutSpuId());
                    detail.setChoose(existSpuId != null);
                } else {
                    detail.setChoose(false);
                }
                detailList.add(detail);
            }
        }
        page.setRecords(detailList);

        return page;
    }

    /**
     * 货盘 SPU 详情
     *
     * @param spuQuery 查询条件 (需 outSpuId)
     * @return SPU 详情
     */
    public ApiSpuDetailVO palletSpu(PalletSpuQuery spuQuery) {
        if (spuQuery.getOutSpuId() == null) {
            log.warn("[platform] palletSpu 缺少 outSpuId");
            return null;
        }

        GoodsCmd.SpuIdReq req = new GoodsCmd.SpuIdReq();
        req.setSpuId(Long.parseLong(spuQuery.getOutSpuId()));

        return platformGateway.getSpuDetail(req);
    }

    /**
     * 货盘分类列表
     *
     * @param categoryQuery 查询条件
     * @return 分类列表
     */
    public List<ApiCategoryVO> palletCategoryList(PalletCategoryQuery categoryQuery) {
        // 复用 GoodsPalletSpi.getCategoryList（返回 PalletCategory），转为 ApiCategoryVO
        List<PalletCategory> palletCategories = goodsPalletSpi.getCategoryList();
        if (CollUtil.isEmpty(palletCategories)) {
            return new ArrayList<>();
        }

        return TransferUtils.transfers(palletCategories, ApiCategoryVO.class);
    }
}
