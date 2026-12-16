package com.newzkl.platform.plugin.scm.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.plugin.openapi.model.paths.OpenApiPaths.ScmNotify;
import com.newzkl.platform.plugin.scm.service.ScmGoodsNotifyService;
import com.newzkl.platform.plugin.scm.event.GoodsMetadataRefreshEvent;
import org.springframework.context.ApplicationEventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * SCM 商品通知入口
 *
 * <p>验签由 {@code ScmNotifySignatureFilter} 统一完成，保留 P 侧原始事件报文</p>
 *
 * @author KC
 */
@Slf4j
@RestController
@RequestMapping(ScmNotify.BASE)
@RequiredArgsConstructor
public class ScmGoodsNotifyController {

    private final ScmGoodsNotifyService goodsNotifyService;
    private final ApplicationEventPublisher events;

    /**
     * 接收 P 侧 SPU、SKU 和销售状态通知
     *
     * @param body P 侧原始事件报文
     * @return 处理结果
     */
    @PostMapping(ScmNotify.GOODS)
    public PlatformResult<Boolean> goods(@RequestBody JsonNode body) {
        if (body != null && ScmNotify.GOODS_METADATA_REFRESH.equals(body.path("eventType").textValue())) {
            if (body.size() != 1) {
                return PlatformResult.fail(false, "商品基础数据刷新信号不能携带业务数据");
            }
            try {
                events.publishEvent(new GoodsMetadataRefreshEvent());
                return PlatformResult.success(true);
            } catch (RuntimeException exception) {
                log.error("[ScmGoodsNotify] 商品基础数据刷新事件发布失败", exception);
                return PlatformResult.fail(false, "商品基础数据刷新失败");
            }
        }
        Set<String> ids = extractSpuIds(body);
        if (ids.isEmpty()) {
            return PlatformResult.fail(false, "商品通知缺少有效的原始 SPU ID");
        }
        boolean handled = true;
        String payload = body.toString();
        for (String outSpuId : ids) {
            try {
                if (!goodsNotifyService.handleOne(outSpuId, payload)) {
                    handled = false;
                }
            } catch (RuntimeException exception) {
                log.error("[ScmGoodsNotify] 商品通知处理异常 outSpuId={}", outSpuId, exception);
                handled = false;
            }
        }
        return handled ? PlatformResult.success(true) : PlatformResult.fail(false, "商品通知处理失败");
    }

    // SPU、SKU 编辑发送 spuId，销售状态变更发送 spuIdList。先校验整批，再按原始 ID 去重。
    private Set<String> extractSpuIds(JsonNode body) {
        if (body == null || body.has("spuId") == body.has("spuIdList")) {
            return Set.of();
        }
        JsonNode list = body.get("spuIdList");
        if (list != null && !list.isArray()) {
            return Set.of();
        }
        Iterable<JsonNode> values = list == null ? List.of(body.get("spuId")) : list;
        Set<String> ids = new LinkedHashSet<>();
        for (JsonNode value : values) {
            String id = value.asText();
            if (!id.matches("[0-9]{1,19}")) {
                return Set.of();
            }
            try {
                long rawId = Long.parseLong(id);
                if (rawId <= 0) {
                    return Set.of();
                }
                ids.add(Long.toString(rawId));
            } catch (NumberFormatException exception) {
                return Set.of();
            }
        }
        return ids;
    }
}
