package com.newzkl.platform.plugin.scm.gateway;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.introspect.Annotated;
import com.fasterxml.jackson.databind.introspect.JacksonAnnotationIntrospector;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletAreaAddress;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletBrand;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletChannelType;
import com.newzkl.platform.base.biz.order.facade.model.api.order.ApiOrderFreightReq;
import com.newzkl.platform.base.biz.order.facade.model.api.order.ApiOrderSubmitReq;
import com.newzkl.platform.base.common.ddd.facade.ApiCategoryVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.base.common.ddd.facade.SelectListApiReq;
import com.newzkl.platform.plugin.openapi.action.cmd.GoodsCmd;
import com.newzkl.platform.plugin.openapi.action.cmd.OrderCmd;
import com.newzkl.platform.plugin.openapi.model.paths.OpenApiPaths;
import com.newzkl.platform.plugin.scm.config.PlatformApiConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Platform API 网关
 *
 * <p>专门负责与 platform 的 openapi 通信，封装所有 HTTP 调用细节。
 * 统一处理 URL 拼接、鉴权 Header、响应解析和异常日志。
 * 公开方法入参直接使用 openapi 的 Req/Cmd 类，compile-time 类型安全。</p>
 *
 * @author KC
 */
@Slf4j
@Component
public class PlatformGateway {

    @Autowired
    private PlatformApiConfig apiConfig;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 平台响应反序列化副本
     *
     * <p>平台契约以 {@code @JsonProperty(access = READ_ONLY)} 标注仅出参字段（如
     * {@code ApiSpuVO.tags}），标准 ObjectMapper 会把这类字段当作不可写入而跳过；
     * 本网关作为平台回包消费方需要完整还原，故仅在读取方向放开 READ_ONLY</p>
     */
    private ObjectMapper responseMapper;

    private ObjectMapper responseMapper() {
        if (responseMapper == null) {
            responseMapper = objectMapper.copy().setAnnotationIntrospector(new ResponseIntrospector());
        }
        return responseMapper;
    }

    // ===== 商品接口 =====

    /**
     * 获取商品详情
     */
    public ApiSpuDetailVO getSpuDetail(Long spuId) {
        GoodsCmd.SelectDetailReq req = new GoodsCmd.SelectDetailReq();
        req.setId(spuId);
        return execute(OpenApiPaths.Goods.BASE + OpenApiPaths.Goods.SELECT_DETAIL, req, data ->
                responseMapper().convertValue(data, ApiSpuDetailVO.class));
    }

    /**
     * 查询 SPU 分页。
     *
     * @param req 商品筛选条件
     * @return 商品分页数据
     */
    public Page<ApiSpuDetailVO> getSpuPage(SelectListApiReq req) {
        return execute(OpenApiPaths.Goods.BASE + OpenApiPaths.Goods.SELECT_LIST, req, data ->
                responseMapper().convertValue(data, new TypeReference<Page<ApiSpuDetailVO>>() { }));
    }

    /**
     * 获取分类列表
     */
    public List<ApiCategoryVO> getCategoryList(GoodsCmd.CategoryListReq req) {
        return executeList(OpenApiPaths.Goods.BASE + OpenApiPaths.Goods.CATEGORY_LIST, req, m ->
                responseMapper().convertValue(m, ApiCategoryVO.class));
    }

    /**
     * 品牌分页列表
     */
    public List<PalletBrand> getBrandList(GoodsCmd.BrandListReq req) {
        return executeList(OpenApiPaths.Goods.BASE + OpenApiPaths.Goods.BRAND_LIST, req, m -> {
            PalletBrand b = new PalletBrand();
            b.setBrandId(m.path("brandId").asText(null));
            b.setBrandName(m.path("brandName").asText(null));
            b.setLogo(m.path("logo").asText(null));
            return b;
        });
    }

    /**
     * 批量获取品牌
     */
    public List<PalletBrand> getBrands(GoodsCmd.BrandIdsReq req) {
        return executeList(OpenApiPaths.Goods.BASE + OpenApiPaths.Goods.BRANDS, req, m -> {
            PalletBrand b = new PalletBrand();
            b.setBrandId(m.path("brandId").asText(null));
            b.setBrandName(m.path("brandName").asText(null));
            b.setLogo(m.path("logo").asText(null));
            return b;
        });
    }

    /**
     * 渠道类型列表（无入参）
     */
    public List<PalletChannelType> getChannelTypeList() {
        return executeList(OpenApiPaths.Goods.BASE + OpenApiPaths.Goods.CHANNEL_TYPE_LIST, null, m -> {
            PalletChannelType ct = new PalletChannelType();
            ct.setChannelType(m.path("channelType").asText(null));
            ct.setChannelName(m.path("channelName").asText(null));
            return ct;
        });
    }

    /**
     * 省市区地址列表（无入参）
     */
    public List<PalletAreaAddress> getAreaAddressList() {
        return executeList(OpenApiPaths.Goods.BASE + OpenApiPaths.Goods.AREA_LIST, null, m -> {
            PalletAreaAddress a = new PalletAreaAddress();
            a.setAreaCode(m.path("areaCode").asText(null));
            a.setAreaName(m.path("areaName").asText(null));
            a.setParentCode(m.path("parentCode").asText(null));
            JsonNode level = m.get("level");
            a.setLevel(level == null || level.isNull() ? null : level.asInt());
            return a;
        });
    }

    // ===== 订单接口 =====

    /**
     * 计算运费，返回运费金额（分）
     */
    public Long calculateFreight(ApiOrderFreightReq req) {
        return execute(OpenApiPaths.Order.BASE + OpenApiPaths.Order.FREIGHT, req, data ->
                data.isNumber() ? data.asLong() : null);
    }

    /**
     * 创建订单
     */
    public Map<String, Object> createOrder(ApiOrderSubmitReq req) {
        return execute(OpenApiPaths.Order.BASE + OpenApiPaths.Order.SUBMIT, req, data ->
                responseMapper().convertValue(data, new TypeReference<Map<String, Object>>() { }));
    }

    /**
     * 获取订单详情
     */
    public Map<String, Object> getOrderDetail(OrderCmd.OrderId req) {
        return execute(OpenApiPaths.Order.BASE + OpenApiPaths.Order.DETAIL, req, data ->
                responseMapper().convertValue(data, new TypeReference<Map<String, Object>>() { }));
    }

    /**
     * 查询物流轨迹
     */
    public List<Map<String, Object>> queryTrackList(OrderCmd.OrderId req) {
        return execute(OpenApiPaths.Order.BASE + OpenApiPaths.Order.TRACK, req, data ->
                responseMapper().convertValue(data, new TypeReference<List<Map<String, Object>>>() { }));
    }

    /**
     * 获取账户信息（无入参）
     */
    public Map<String, Object> getAccountInfo() {
        return execute(OpenApiPaths.Account.BASE + OpenApiPaths.Account.INFO, null, data ->
                responseMapper().convertValue(data, new TypeReference<Map<String, Object>>() { }));
    }

    // ===== 核心执行方法 =====

    /**
     * 执行单对象请求
     *
     * <p>统一处理：URL 拼接 + 鉴权 Header + JSON 序列化 + 响应解析（data 字段）+ 异常日志</p>
     *
     * @param uri    接口路径（如 /api/goods/spuDetail）
     * @param req    请求对象（任意可序列化对象），null 时发送空 JSON
     * @param mapper 将响应 data 节点映射为目标类型的函数
     * @param <T>    目标类型
     * @return 目标对象，请求失败或 data 为空返回 null
     */
    private <T> T execute(String uri, Object req, Function<JsonNode, T> mapper) {
        try {
            String body = send(uri, req);
            JsonNode result = responseMapper().readTree(body);

            if (!isSuccess(result)) {
                log.warn("[platform] {} 返回失败: {}", uri, body);
                return null;
            }

            JsonNode data = result.get("data");
            if (data == null || data.isNull()) {
                return null;
            }

            return mapper.apply(data);
        } catch (Exception e) {
            log.error("[platform] {} 请求异常，req={}", uri, req, e);
            return null;
        }
    }

    /**
     * 执行列表请求
     *
     * <p>统一处理：URL 拼接 + 鉴权 Header + JSON 序列化 + 响应解析（data 列表）+ 异常日志。
     * data 字段必须为列表，每个元素经 mapper 转换。</p>
     *
     * @param uri    接口路径
     * @param req    请求对象，null 时发送空 JSON
     * @param mapper 将列表元素节点映射为目标类型的函数
     * @param <T>    目标类型
     * @return 目标列表，请求失败或 data 为空返回空列表
     */
    private <T> List<T> executeList(String uri, Object req, Function<JsonNode, T> mapper) {
        try {
            String body = send(uri, req);
            JsonNode result = responseMapper().readTree(body);

            if (!isSuccess(result)) {
                log.warn("[platform] {} 返回失败: {}", uri, body);
                return new ArrayList<>();
            }

            JsonNode data = result.get("data");
            if (data == null || !data.isArray()) {
                return new ArrayList<>();
            }

            List<T> list = new ArrayList<>(data.size());
            for (JsonNode item : data) {
                T mapped = mapper.apply(item);
                if (mapped != null) {
                    list.add(mapped);
                }
            }
            return list;
        } catch (Exception e) {
            log.error("[platform] {} 请求异常，req={}", uri, req, e);
            return new ArrayList<>();
        }
    }

    /**
     * 发起 HTTP 请求并返回响应体
     *
     * <p>拼接 baseUrl + uri，注入鉴权 Header，将 req 对象序列化为 JSON body。</p>
     */
    private String send(String uri, Object req) {
        String body = req == null ? "{}" : JSONUtil.toJsonStr(req);

        // 生成签名参数
        long timeStamp = System.currentTimeMillis();
        String randomNumber = cn.hutool.core.util.IdUtil.fastSimpleUUID();
        String appId = apiConfig.getAppId();
        String appSecret = apiConfig.getAppSecret();

        // 构建待签名参数（body 参数 + header 参数）
        Map<String, Object> signParams = new java.util.HashMap<>();
        if (req != null) {
            // 将 req 对象转为 Map 参与签名
            Map<String, Object> reqMap = JSONUtil.toBean(body, Map.class);
            signParams.putAll(reqMap);
        }
        signParams.put("appId", appId);
        signParams.put("timeStamp", String.valueOf(timeStamp));
        signParams.put("randomNumber", randomNumber);

        // 生成签名（参数名升序拼接，跳过 sign 字段和空值，尾部拼 appSecret，取 MD5）
        String sign = generateSign(signParams, appSecret);

        return buildRequest(apiConfig.getBaseUrl() + uri, appId, String.valueOf(timeStamp), randomNumber, sign)
                .body(body)
                .execute()
                .body();
    }

    /**
     * 构建带鉴权 Header 的 POST 请求
     */
    private HttpRequest buildRequest(String url, String appId, String timeStamp, String randomNumber, String sign) {
        return HttpUtil.createPost(url)
                .header("Content-Type", "application/json")
                .header("appId", appId)
                .header("timeStamp", timeStamp)
                .header("randomNumber", randomNumber)
                .header("sign", sign);
    }

    /**
     * 生成签名（与 SignatureUtil.sign 逻辑一致）
     *
     * <p>参数名升序拼接 k=v&，跳过 sign 字段和空值，尾部拼 appSecret，取小写 MD5</p>
     */
    private String generateSign(Map<String, Object> params, String appSecret) {
        java.util.Set<String> keySet = params.keySet();
        String[] keyArray = keySet.toArray(new String[0]);
        java.util.Arrays.sort(keyArray);

        StringBuilder sb = new StringBuilder();
        for (String k : keyArray) {
            if ("sign".equals(k)) {
                continue;
            }
            String value = String.valueOf(params.get(k)).trim();
            if (value.length() > 0 && !"null".equals(value)) {
                sb.append(k).append("=").append(value).append("&");
            }
        }
        sb.append(appSecret);

        // MD5 小写
        return cn.hutool.crypto.digest.DigestUtil.md5Hex(sb.toString());
    }

    /**
     * 判断 platform openapi 返回是否成功
     */
    private boolean isSuccess(JsonNode result) {
        if (result == null) {
            return false;
        }
        JsonNode success = result.get("success");
        if (success != null && success.isBoolean()) {
            return success.booleanValue();
        }
        // 也支持 code = 0 / "0" / "200" 等
        JsonNode code = result.get("code");
        if (code != null && !code.isNull()) {
            String value = code.asText();
            return "0".equals(value) || "200".equals(value);
        }
        return false;
    }

    /**
     * 平台回包读取方向的注解解释器
     *
     * <p>把 {@code READ_ONLY} 视为默认（可读写），其余访问级别保持不变</p>
     */
    private static class ResponseIntrospector extends JacksonAnnotationIntrospector {

        @Override
        public JsonProperty.Access findPropertyAccess(Annotated member) {
            JsonProperty.Access access = super.findPropertyAccess(member);
            return access == JsonProperty.Access.READ_ONLY ? JsonProperty.Access.AUTO : access;
        }
    }
}
