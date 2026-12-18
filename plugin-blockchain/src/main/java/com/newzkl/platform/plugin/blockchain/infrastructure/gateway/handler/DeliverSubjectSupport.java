package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.order.model.vo.DeliverVO;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;

import java.util.List;

/**
 * 履约快照物流要素支撑 (发货/签收节点共用的承运商与物流单号提取)
 *
 * <p>从交易单 SKU 行的发货单列表提取物流要素, 优先取与匹配号一致的发货单;
 * 提取不到按缺失展示, 不阻断上链主流程</p>
 *
 * @author noah
 */
final class DeliverSubjectSupport {

    private DeliverSubjectSupport() {
    }

    /**
     * 提取发货单物流要素 (优先与匹配号一致的发货单, 兜底第一条有物流单号的)
     *
     * @param order 交易单 (聚合视图, 含 SKU 行)
     * @param match 匹配号 (发货单号 outOrderNo 或运单号 expressNo, 可空)
     * @return 发货单, 未命中返回 null
     */
    static DeliverVO findDeliver(OrderRes order, String match) {
        List<DeliverVO> delivers = delivers(order);
        if (delivers.isEmpty()) {
            return null;
        }
        if (StrUtil.isNotBlank(match)) {
            for (DeliverVO deliver : delivers) {
                if (StrUtil.equals(deliver.getOutOrderNo(), match) || StrUtil.equals(deliver.getExpressNo(), match)) {
                    return deliver;
                }
            }
        }
        return delivers.stream()
                .filter(deliver -> StrUtil.isNotBlank(deliver.getExpressNo()))
                .findFirst()
                .orElse(null);
    }

    /**
     * 收集交易单全部发货单 (SKU 行维度摊平)
     *
     * @param order 交易单
     * @return 发货单列表, 无返回空列表
     */
    private static List<DeliverVO> delivers(OrderRes order) {
        if (order == null || CollUtil.isEmpty(order.getSkuOrderList())) {
            return List.of();
        }
        return order.getSkuOrderList().stream()
                .filter(sku -> sku != null && CollUtil.isNotEmpty(sku.getDeliverVOList()))
                .flatMap(sku -> sku.getDeliverVOList().stream())
                .filter(deliver -> deliver != null)
                .toList();
    }
}
