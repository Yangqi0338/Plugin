package com.newzkl.platform.plugin.appmarket.model.support;

import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 订单业务来源契约
 *
 * <p>插件自持来源值域: bizType 认领本插件类型, bizParam 约定 JSON 文本携带应用ID;
 * Base 不感知具体含义, 解析失败返回 null 由调用方按拦截处理</p>
 *
 * @author noah
 */
public final class AppMarketOrderBizSource {

    /**
     * 订单业务区分类型 (活动页下单)
     */
    public static final String BIZ_TYPE = "appmarket:activity";

    /**
     * 业务参数中的应用ID键
     */
    private static final String KEY_APP_ID = "appId";

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private AppMarketOrderBizSource() {
    }

    /**
     * 判断订单是否携带本插件来源
     *
     * @param bizType 订单业务区分类型, 可空
     * @return 本插件类型返回 true
     */
    public static boolean claims(String bizType) {
        return BIZ_TYPE.equals(bizType);
    }

    /**
     * 解析业务参数中的应用ID
     *
     * @param bizParam 业务参数 JSON 文本, 可空
     * @return 应用ID, 参数缺失或非法返回 null
     */
    public static Long parseAppId(String bizParam) {
        if (StrUtil.isBlank(bizParam)) {
            return null;
        }
        try {
            JsonNode appId = OBJECT_MAPPER.readTree(bizParam).get(KEY_APP_ID);
            if (appId == null) {
                return null;
            }
            if (appId.isIntegralNumber()) {
                return appId.asLong();
            }
            if (appId.isTextual() && NumberUtil.isLong(appId.asText())) {
                return appId.asLong();
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }
}
