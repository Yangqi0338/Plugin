package com.newzkl.platform.plugin.openapi.application.mq;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONException;
import com.alibaba.fastjson2.JSONObject;
import com.newzkl.platform.plugin.openapi.model.paths.OpenApiPaths.ScmNotify;
import com.newzkl.platform.plugin.openapi.model.vo.DeveloperRes;

/** 首发与补偿均按原始签名报文路由，兼容历史单地址配置。 */
final class DeveloperNotification {
    private DeveloperNotification() {
    }

    static String address(DeveloperRes developer, String body) {
        JSONObject event = JSONObject.parseObject(body);
        String address = null;
        if (event != null) {
            if (event.containsKey("refundId")) {
                address = developer.getRefundNotifyAddress();
            } else if (event.containsKey("outOrderNo") || event.containsKey("skuDeliverList")) {
                address = developer.getOrderNotifyAddress();
            } else if (event.containsKey("spuId") || event.containsKey("spuIdList")
                    || ScmNotify.GOODS_METADATA_REFRESH.equals(event.get("eventType"))) {
                address = developer.getGoodsNotifyAddress();
            }
        }
        return StrUtil.blankToDefault(address, developer.getNotifyAddress());
    }

    static boolean success(String body, int status) {
        if (status < 200 || status >= 300 || StrUtil.isBlank(body)) {
            return false;
        }
        if ("ok".equalsIgnoreCase(body.trim())) {
            return true;
        }
        try {
            JSONObject result = JSONObject.parseObject(body);
            return result != null && "200".equals(result.getString("code"))
                    && !Boolean.FALSE.equals(result.get("success")) && !Boolean.FALSE.equals(result.get("data"));
        } catch (JSONException ex) {
            return false;
        }
    }
}
