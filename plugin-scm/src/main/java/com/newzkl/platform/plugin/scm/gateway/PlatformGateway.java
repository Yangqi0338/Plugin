package com.newzkl.platform.plugin.scm.gateway;

import com.newzkl.platform.plugin.openapi.platform.model.PlatformOrderCancelReq;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.newzkl.platform.base.biz.order.model.support.api.SupplierRefundVO;
import com.newzkl.platform.plugin.openapi.platform.model.SupplierDetailRes;
import com.newzkl.platform.plugin.openapi.platform.model.SupplierDetailReq;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigOutVO;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletAreaAddress;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletBrand;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletChannelType;
import com.newzkl.platform.base.biz.order.facade.model.api.order.ApiOrderConfirmReq;
import com.newzkl.platform.base.biz.order.facade.model.api.order.ApiOrderFreightReq;
import com.newzkl.platform.base.biz.order.facade.model.api.order.ApiOrderSubmitReq;
import com.newzkl.platform.base.biz.order.facade.model.api.refund.ApiRefundFreightReq;
import com.newzkl.platform.base.biz.order.facade.model.api.refund.ApiRefundSubmitReq;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.constant.OrderErrorCode;
import com.newzkl.platform.base.common.ddd.facade.ApiCategoryVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.plugin.openapi.action.cmd.GoodsCmd;
import com.newzkl.platform.plugin.openapi.action.cmd.OrderCmd;
import com.newzkl.platform.plugin.openapi.model.paths.OpenApiPaths;
import com.newzkl.platform.plugin.openapi.model.util.SignatureUtil;
import com.newzkl.platform.plugin.openapi.platform.constant.OpenapiConstants;
import com.newzkl.platform.plugin.openapi.platform.model.SupplierSettlementReq;
import com.newzkl.platform.plugin.openapi.platform.model.PendingSpuVO;
import com.newzkl.platform.plugin.openapi.platform.model.SpuPageReq;
import com.newzkl.platform.plugin.openapi.platform.model.SpuSelectReq;
import com.newzkl.platform.plugin.openapi.platform.model.SupplierSpuEditReq;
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

    private static final int CHANNEL_PURCHASE_TIMEOUT_MILLIS = 5_000;

    @Autowired
    private PlatformApiConfig apiConfig;

    @Autowired
    private ObjectMapper objectMapper;

    // ===== 商品接口 =====

    /**
     * 获取商品详情
     */
    public ApiSpuDetailVO getSpuDetail(Long spuId) {
        if (spuId == null) {
            return null;
        }
        SpuPageReq request = new SpuPageReq();
        request.setSpuIdList(List.of(spuId));
        Page<ApiSpuDetailVO> page = getSupplierSpuPage(request);
        if (page == null) {
            throw new BusinessException(BaseErrorCode.REMOTE, "查询平台商品详情失败，请稍后重试");
        }
        if (page.getRecords() == null) {
            return null;
        }
        return page.getRecords().stream()
                .filter(detail -> detail.getSpu() != null && spuId.equals(detail.getSpu().getId()))
                .findFirst().orElse(null);
    }

    /**
     * 查询当前租户供应商待审核商品
     *
     * @param req 分页筛选条件
     * @return 待审核商品分页
     */
    public Page<ApiSpuDetailVO> getSupplierPendingSpuPage(SpuPageReq req) {
        return execute(OpenapiConstants.SpuAPI.SUPPLIER_PENDING_PAGE_PATH, req, data ->
                objectMapper.convertValue(data, PendingPage.class));
    }

    /** 仅待审接口按扩展契约读取 spu，保持通用商品分页的类型和分页信息。 */
    private static class PendingPage extends Page<ApiSpuDetailVO> {
        @Override
        @JsonDeserialize(contentAs = PendingDetail.class)
        public PendingPage setRecords(List<ApiSpuDetailVO> records) {
            super.setRecords(records);
            return this;
        }
    }

    private static class PendingDetail extends ApiSpuDetailVO {
        @Override
        @JsonDeserialize(as = PendingSpuVO.class)
        public void setSpu(ApiSpuVO spu) {
            super.setSpu(spu);
        }
    }

    /**
     * 查询当前租户自有供应商和授权商品
     *
     * @param req 分页筛选条件
     * @return 可选商品分页
     */
    public Page<ApiSpuDetailVO> getSupplierSpuPage(SpuPageReq req) {
        return execute(OpenapiConstants.SpuAPI.SUPPLIER_PAGE_PATH, req, data ->
                objectMapper.convertValue(data, new TypeReference<Page<ApiSpuDetailVO>>() { }));
    }

    /**
     * 将商品加入渠道选品
     *
     * @param req 商品 SPU ID 集合
     * @return 是否成功
     */
    public Boolean selectSupplierSpus(SpuSelectReq req) {
        return execute(OpenapiConstants.SpuAPI.SELECT_PATH, req, JsonNode::asBoolean);
    }

    /**
     * 同步 A 侧供应商 SPU 审核通过
     *
     * @param supplierId 供应商账号 ID
     * @param spuId      SPU ID
     * @param skuSalePriceMap 渠道侧 SKU 销售价调整
     * @return 是否成功
     */
    public Boolean approveSupplierSpu(Long supplierId, Long spuId, java.util.Map<Long, String> skuSalePriceMap) {
        String uri = OpenapiConstants.SupplierAPI.APPROVE_SPU
                .replace("{id}", String.valueOf(supplierId))
                .replace("{spuId}", String.valueOf(spuId));
        com.newzkl.platform.plugin.openapi.platform.model.SupplierSpuApproveReq req =
                new com.newzkl.platform.plugin.openapi.platform.model.SupplierSpuApproveReq();
        req.setSkuSalePriceMap(skuSalePriceMap);
        return execute(uri, req, JsonNode::asBoolean);
    }

    /**
     * 同步 A 侧供应商 SPU 审核拒绝
     *
     * @param supplierId 供应商账号 ID
     * @param spuId      SPU ID
     * @param reason     拒绝原因
     * @return 是否成功
     */
    public Boolean rejectSupplierSpu(Long supplierId, Long spuId, String reason) {
        String uri = OpenapiConstants.SupplierAPI.REJECT_SPU
                .replace("{id}", String.valueOf(supplierId))
                .replace("{spuId}", String.valueOf(spuId));
        if (reason != null && !reason.isBlank()) {
            uri = uri + "?reason=" + java.net.URLEncoder.encode(reason, java.nio.charset.StandardCharsets.UTF_8);
        }
        return execute(uri, null, JsonNode::asBoolean);
    }

    /**
     * 创建 P 侧零利润铺货记录
     *
     * @param supplierId 供应商账号 ID
     * @param spuId      SPU ID
     * @return 是否成功
     */
    /**
     * 同步供应商商品修改到平台
     *
     * @param supplierId 供应商账号 ID
     * @param spuId      SPU ID
     * @param request    修改数据
     * @return 是否成功
     */
    public Boolean syncSupplierSpuEdit(Long supplierId, Long spuId, SupplierSpuEditReq request) {
        String uri = OpenapiConstants.SupplierAPI.EDIT_SPU
                .replace("{id}", String.valueOf(supplierId))
                .replace("{spuId}", String.valueOf(spuId));
        return execute(uri, request, JsonNode::asBoolean);
    }

    public Boolean createZeroProfitStoreGoods(Long supplierId, Long spuId) {
        String uri = OpenapiConstants.SupplierAPI.CREATE_STORE_GOODS
                .replace("{id}", String.valueOf(supplierId))
                .replace("{spuId}", String.valueOf(spuId));
        return execute(uri, null, JsonNode::asBoolean);
    }

    /**
     * 获取分类列表
     */
    public List<ApiCategoryVO> getCategoryList(GoodsCmd.CategoryListReq req) {
        return executeList(OpenApiPaths.Goods.BASE + OpenApiPaths.Goods.CATEGORY_LIST, req, m ->
                objectMapper.convertValue(m, ApiCategoryVO.class));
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
            if (m.path("categoryIdList").isArray()) {
                b.setCategoryIdList(objectMapper.convertValue(m.get("categoryIdList"), new TypeReference<List<Long>>() {}));
            }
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
            if (m.path("categoryIdList").isArray()) {
                b.setCategoryIdList(objectMapper.convertValue(m.get("categoryIdList"), new TypeReference<List<Long>>() {}));
            }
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
        return execute(OpenapiConstants.OrderAPI.FREIGHT, req, data -> {
            if (data.isIntegralNumber() && data.canConvertToLong()) {
                return data.longValue();
            }
            if (data.isTextual() && data.textValue().matches("[0-9]+")) {
                try {
                    return Long.valueOf(data.textValue());
                } catch (NumberFormatException ignored) {
                    return null;
                }
            }
            return null;
        });
    }

    /**
     * 创建订单
     */
    public Map<String, Object> createOrder(ApiOrderSubmitReq req) {
        return execute(OpenApiPaths.Order.BASE + OpenApiPaths.Order.SUBMIT, req, data ->
                objectMapper.convertValue(data, new TypeReference<Map<String, Object>>() { }));
    }

    /**
     * 提交平台渠道订单，由订单支付流程扣减采购金
     *
     * @param req 下单请求
     * @return 订单结果，未确认时返回 null
     * @throws BusinessException 平台明确返回渠道采购金余额不足
     */
    public com.newzkl.platform.base.biz.order.facade.model.api.order.ApiOrderRes submitPlatformOrder(
            ApiOrderSubmitReq req) {
        return execute(OpenapiConstants.OrderAPI.SUBMIT, req, data ->
                objectMapper.convertValue(data,
                        com.newzkl.platform.base.biz.order.facade.model.api.order.ApiOrderRes.class));
    }

    /**
     * 向平台提交售后申请
     *
     * @param req 售后请求
     * @return 平台售后 ID
     */
    public Long submitRefund(ApiRefundSubmitReq req) {
        return execute(OpenApiPaths.Refund.BASE + OpenApiPaths.Refund.SUBMIT, req, data ->
                data.asText().matches("[1-9][0-9]*") ? Long.valueOf(data.asText()) : null);
    }

    /**
     * 确认收货
     *
     * @param req 确认收货请求
     */
    public void confirmOrder(ApiOrderConfirmReq req) {
        executeCommand(OpenApiPaths.Order.BASE + OpenApiPaths.Order.CONFIRM, req);
    }

    /**
     * 撤销售后
     *
     * @param refundId 平台售后 ID
     */
    public void stopRefund(Long refundId) {
        executeCommand(OpenApiPaths.Refund.BASE + OpenApiPaths.Refund.STOP, Map.of("refundId", refundId));
    }

    /**
     * 回填退货物流
     *
     * @param req 退货物流请求
     */
    public void submitRefundFreight(ApiRefundFreightReq req) {
        executeCommand(OpenApiPaths.Refund.BASE + OpenApiPaths.Refund.SUBMIT_FREIGHT, req);
    }

    /**
     * 获取订单详情
     */
    public Map<String, Object> getOrderDetail(OrderCmd.OrderId req) {
        return execute(OpenApiPaths.Order.BASE + OpenApiPaths.Order.DETAIL, req, data ->
                objectMapper.convertValue(data, new TypeReference<Map<String, Object>>() { }));
    }

    /**
     * 查询物流轨迹
     */
    public List<Map<String, Object>> queryTrackList(OrderCmd.OrderId req) {
        return execute(OpenApiPaths.Order.BASE + OpenApiPaths.Order.TRACK, req, data ->
                objectMapper.convertValue(data, new TypeReference<List<Map<String, Object>>>() { }));
    }

    /**
     * 获取账户信息（无入参）
     */
    public Map<String, Object> getAccountInfo() {
        return execute(OpenApiPaths.Account.BASE + OpenApiPaths.Account.INFO, null, data ->
                objectMapper.convertValue(data, new TypeReference<Map<String, Object>>() { }));
    }

    // ===== 核心执行方法 =====

    /**
     * 执行单对象请求
     *
     * <p>统一处理：URL 拼接 + 鉴权 Header + JSON 序列化 + 响应解析（data 字段）+ 异常日志</p>
     *
     * @param uri    接口路径（如 /api/v1/goods/spuDetail）
     * @param req    请求对象（任意可序列化对象），null 时发送空 JSON
     * @param mapper 将响应 data 节点映射为目标类型的函数
     * @param <T>    目标类型
     * @return 目标对象，请求失败或 data 为空返回 null
     */
    private <T> T execute(String uri, Object req, Function<JsonNode, T> mapper) {
        try {
            String body = send(uri, req);
            JsonNode result = objectMapper.readTree(body);

            if (!isSuccess(result)) {
                if (OpenapiConstants.OrderAPI.SUBMIT.equals(uri) && result != null
                        && OrderErrorCode.AMOUNT_LESS.getCode().toString().equals(result.path("code").asText())) {
                    throw new BusinessException(OrderErrorCode.AMOUNT_LESS,
                            result.path("message").asText(OrderErrorCode.AMOUNT_LESS.getMessage()));
                }
                log.warn("[platform] {} 返回失败: {}", uri, body);
                return null;
            }

            JsonNode data = result.get("data");
            if (data == null || data.isNull()) {
                return null;
            }

            return mapper.apply(data);
        } catch (Exception e) {
            if (e instanceof BusinessException business && business.equalsCode(OrderErrorCode.AMOUNT_LESS)
                    && OpenapiConstants.OrderAPI.SUBMIT.equals(uri)) {
                throw business;
            }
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
            JsonNode result = objectMapper.readTree(body);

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

        HttpRequest request = buildRequest(apiConfig.getBaseUrl() + uri, appId, String.valueOf(timeStamp), randomNumber, sign)
                .body(body);
        if (OpenapiConstants.PurchaseAPI.CHANNEL_DEDUCT.equals(uri)) {
            request.timeout(CHANNEL_PURCHASE_TIMEOUT_MILLIS);
        }
        try (var response = request.execute()) {
            ThrowsException.isTrue(!response.isOk(), BaseErrorCode.REMOTE, "平台 HTTP 请求失败");
            String result = response.body();
            if (result != null && (result.contains("sign签名失败") || result.contains("sign不能为空") || result.contains("appId不能为空"))) {
                log.warn("[platform] OpenAPI 验签失败 uri={} requestId={} appIdHash={} bodyHash={}", uri,
                        SignatureUtil.logHash(randomNumber), SignatureUtil.logHash(appId), SignatureUtil.logHash(body));
            }
            return result;
        }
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

    public Boolean cancelPlatformOrder(String outOrderNo, String reason) {
        return execute(OpenapiConstants.OrderAPI.CANCEL, new PlatformOrderCancelReq(outOrderNo, reason),
                data -> data.isBoolean() && data.booleanValue());
    }

    /** 无返回值的写操作必须检查外层结果，不能将失败与合法空 data 混为一谈。 */
    private void executeCommand(String uri, Object req) {
        JsonNode response;
        try {
            response = objectMapper.readTree(send(uri, req));
        } catch (Exception e) {
            log.error("[platform] {} 请求失败", uri, e);
            throw new BusinessException(BaseErrorCode.REMOTE, "平台请求失败，请稍后重试");
        }
        ThrowsException.isTrue(!isSuccess(response) || (response.path("data").isBoolean() && !response.path("data").asBoolean()),
                BaseErrorCode.REMOTE, "平台未确认操作成功");
    }

    /**
     * 查询供应商订单结算配置
     *
     * @param supplierIds 供应商账号 ID 集合
     * @return 按请求顺序排列的结算配置
     */
    public List<SettlementConfigOutVO> settlementConfigs(List<Long> supplierIds) {
        var request = new SupplierSettlementReq();
        request.setSupplierIds(supplierIds);
        List<SettlementConfigOutVO> configs = execute(OpenapiConstants.API_BASE_PATH + OpenapiConstants.SupplierAPI.SETTLEMENT,
                request, data -> objectMapper.convertValue(data, new TypeReference<List<SettlementConfigOutVO>>() {}));
        ThrowsException.isTrue(configs == null || configs.contains(null)
                        || !supplierIds.equals(configs.stream().map(SettlementConfigOutVO::getId).toList()),
                BaseErrorCode.REMOTE, "平台供应商结算配置查询失败");
        return configs;
    }

    /**
     * 查询供应商详情
     *
     * @param supplierId 供应商账号 ID
     * @return 供应商基本信息
     */
    public SupplierDetailRes supplierDetail(Long supplierId) {
        return querySupplier(supplierId, OpenapiConstants.SupplierAPI.DETAIL, SupplierDetailRes.class, SupplierDetailRes::getId);
    }

    /**
     * 查询供应商退货地址
     *
     * @param supplierId 供应商账号 ID
     * @return 供应商退货收件信息
     */
    public SupplierRefundVO refundAddress(Long supplierId) {
        return querySupplier(supplierId, OpenapiConstants.SupplierAPI.REFUND_ADDRESS, SupplierRefundVO.class, SupplierRefundVO::getId);
    }

    private <T> T querySupplier(Long supplierId, String path, Class<T> type, Function<T, Long> id) {
        ThrowsException.isNull(supplierId, BaseErrorCode.PARAM, "供应商账号不能为空");
        var request = new SupplierDetailReq();
        request.setSupplierId(supplierId);
        T result = execute(OpenapiConstants.API_BASE_PATH + path, request, data -> objectMapper.convertValue(data, type));
        ThrowsException.isTrue(result == null || !supplierId.equals(id.apply(result)), BaseErrorCode.REMOTE,
                "平台供应商信息查询失败");
        return result;
    }
}
