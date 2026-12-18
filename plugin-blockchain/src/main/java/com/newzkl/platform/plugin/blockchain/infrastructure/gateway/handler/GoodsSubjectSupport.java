package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.newzkl.platform.base.biz.goods.model.biz.vo.CategoryLayerVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;

import java.util.List;
import java.util.Map;

/**
 * 商品快照主体支撑 (3 个商品上链节点共用的展示字段扩展, 口径对齐)
 *
 * <p>在商品卡片基础字段上追加原型明细行展示要素: 类目名/商品状态/售价/规格拼接;
 * 组装时点定格, 名称自包含不落 id</p>
 *
 * @author noah
 */
final class GoodsSubjectSupport {

    private GoodsSubjectSupport() {
    }

    /**
     * 追加商品展示字段到快照 (类目/状态/售价/规格, 空值不落键)
     *
     * @param subject       快照 JSON (已含基础卡片字段)
     * @param spu           商品主数据
     * @param categoryMap   类目映射 (组装前经 SubjectCategorySupport.loadMap 装载)
     */
    static void enrich(JSONObject subject, SpuVO spu, Map<Long, CategoryLayerVO> categoryMap) {
        String categoryName = SubjectCategorySupport.name(categoryMap, spu.getCategoryId());
        if (StrUtil.isNotBlank(categoryName)) {
            subject.set("categoryName", categoryName);
        }
        if (spu.getState() != null) {
            subject.set("state", spu.getState().name());
        }
        if (spu.getSalePrice() != null) {
            subject.set("salePrice", spu.getSalePrice().toString());
        }
        List<String> specs = skuSpecs(spu);
        if (!specs.isEmpty()) {
            subject.set("skuSpecs", specs);
        }
    }

    /**
     * 规格名拼接 (每 SKU 销售属性值按斜杠拼接, 前端顿号分隔展示)
     *
     * @param spu 商品主数据
     * @return 各 SKU 规格名列表, 空返回空列表
     */
    private static List<String> skuSpecs(SpuVO spu) {
        if (CollUtil.isEmpty(spu.getSkuList())) {
            return List.of();
        }
        return spu.getSkuList().stream()
                .map(GoodsSubjectSupport::skuSpec)
                .filter(StrUtil::isNotBlank)
                .toList();
    }

    /**
     * 单 SKU 规格名 (销售属性值斜杠拼接, 如 "M/红色")
     *
     * @param sku SKU
     * @return 规格名, 无属性返回 null
     */
    private static String skuSpec(SkuVO sku) {
        if (sku == null || CollUtil.isEmpty(sku.getSaleAttribute())) {
            return null;
        }
        return sku.getSaleAttribute().stream()
                .map(attr -> attr == null ? null : attr.getValue())
                .filter(StrUtil::isNotBlank)
                .reduce((a, b) -> a + "/" + b)
                .orElse(null);
    }
}
