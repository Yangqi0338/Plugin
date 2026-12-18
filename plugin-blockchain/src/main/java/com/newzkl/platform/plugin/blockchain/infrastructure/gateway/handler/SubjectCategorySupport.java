package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.goods.application.goods.service.spu.SpuCategoryService;
import com.newzkl.platform.base.biz.goods.model.biz.vo.CategoryLayerVO;
import com.newzkl.platform.base.biz.goods.model.goods.query.spu.SpuCategoryQuery;
import com.newzkl.platform.base.biz.goods.model.goods.vo.brand.SpuCategoryVO;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 存证主体类目名称支撑 (组装时点把类目 id 翻译成名称, subject 脱离代码字典自包含)
 *
 * <p>类目全量一次装载为 id → 节点映射, 供商品快照落当前类目名、消费画像落一级类目名;
 * 查询失败返回空映射不阻断上链主流程, 名称缺失读侧按 "-" 兜底</p>
 *
 * @author noah
 */
@Slf4j
final class SubjectCategorySupport {

    private SubjectCategorySupport() {
    }

    /**
     * 装载全量类目映射 (id → 类目节点, 含子级递归收集)
     *
     * @param categoryService 类目查询服务
     * @return 类目节点映射, 查询失败返回空映射
     */
    static Map<Long, CategoryLayerVO> loadMap(SpuCategoryService categoryService) {
        try {
            SpuCategoryQuery query = new SpuCategoryQuery();
            query.setNonPaged(true);
            Map<Long, CategoryLayerVO> map = new HashMap<>();
            collect(categoryService.categoryList(query), map);
            return map;
        } catch (Exception e) {
            log.warn("类目名称装载失败, 快照类目按缺失展示");
            return Map.of();
        }
    }

    /**
     * 递归收集类目树节点
     *
     * @param rows 当前层类目列表
     * @param map  收集目标映射
     */
    private static void collect(List<? extends CategoryLayerVO> rows, Map<Long, CategoryLayerVO> map) {
        if (CollUtil.isEmpty(rows)) {
            return;
        }
        for (CategoryLayerVO row : rows) {
            map.put(row.getId(), row);
            collect(row.getChildren(), map);
        }
    }

    /**
     * 类目名称 (当前类目名, 不上溯)
     *
     * @param map        类目映射
     * @param categoryId 类目 id
     * @return 类目名称, 缺失返回 null
     */
    static String name(Map<Long, CategoryLayerVO> map, Long categoryId) {
        CategoryLayerVO node = categoryId == null ? null : map.get(categoryId);
        return node == null ? null : node.getName();
    }

    /**
     * 一级类目名称 (沿 pid 上溯到顶层节点取名, 常购类目口径)
     *
     * @param map        类目映射
     * @param categoryId 类目 id
     * @return 一级类目名称, 缺失返回 null
     */
    static String topName(Map<Long, CategoryLayerVO> map, Long categoryId) {
        CategoryLayerVO node = categoryId == null ? null : map.get(categoryId);
        int guard = 0;
        while (node != null && node.getPid() != null && map.containsKey(node.getPid()) && guard++ < 10) {
            node = map.get(node.getPid());
        }
        return node == null ? null : node.getName();
    }
}
