package com.newzkl.platform.plugin.scm.gateway;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.action.config.json.JacksonConfig;
import com.newzkl.platform.base.common.ddd.facade.SelectListApiReq;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletAreaAddress;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletBrand;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletChannelType;
import com.newzkl.platform.base.biz.order.facade.model.api.order.ApiOrderFreightReq;
import com.newzkl.platform.base.biz.order.facade.model.api.order.ApiOrderSubmitReq;
import com.newzkl.platform.base.common.ddd.facade.ApiCategoryVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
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

    // ===== 商品接口 =====

    /**
     * 获取商品详情
     */
    public ApiSpuDetailVO getSpuDetail(Long spuId) {
        GoodsCmd.SelectDetailReq req = new GoodsCmd.SelectDetailReq();
        req.setId(spuId);
        return execute(OpenApiPaths.Goods.BASE + OpenApiPaths.Goods.SELECT_DETAIL, req, data ->
                TransferUtils.transfer(data, ApiSpuDetailVO.class));
    }

    /**
     * 查询 SPU 分页。
     *
     * @param req 商品筛选条件
     * @return 商品分页数据
     */
    public Page<ApiSpuDetailVO> getSpuPage(SelectListApiReq req) {
        return execute(OpenApiPaths.Goods.BASE + OpenApiPaths.Goods.SELECT_LIST, req, data -> {
                Page<?> bean = JSONUtil.toBean((JSONObject) data, Page.class);
                return TransferUtils.transferPage(bean, ApiSpuDetailVO.class);
        });
    }

    public static void main(String[] args) throws JsonProcessingException {
        String str = """
                {"records":[{"spu":{"tags":[{"code":"FREE_SHIPPING"},{"code":"HIGH_MARGIN"},{"code":"NEW_PRODUCT"}],"id":"874800097726917","dealNum":null,"code":"P261127002901","name":"FILORGA/菲洛嘉十全大补面膜50ml 新款","title":null,"scrollImg":"https://img.picing.com/7350880213017198117_800X800_sW.jpg?imageMogr2/quality/93/thumbnail/800x%3E/format/jpeg","img":"https://img.picing.com/7350880213017198117_800X800_sW.jpg?imageMogr2/quality/93/thumbnail/800x%3E/format/jpeg","video":[],"detail":"<p>< img src=\\"https://img.picing.com/2444300483033996178_800X800_2aW.jpg?imageMogr2/quality/93/thumbnail/800x%3E/format/jpeg\\" style=\\"width:100%;height:auto;display:block;\\">< img src=\\"https://img.picing.com/3346180192008093614_800X800_22W.jpg?imageMogr2/quality/93/thumbnail/800x%3E/format/jpeg\\" style=\\"width:100%;height:auto;display:block;\\">< img src=\\"https://img.picing.com/1066390866045695831_800X800_26W.jpg?imageMogr2/quality/93/thumbnail/800x%3E/format/jpeg\\" style=\\"width:100%;height:auto;display:block;\\">< img src=\\"https://img.picing.com/4046360642097391911_800X800_21W.jpg?imageMogr2/quality/93/thumbnail/800x%3E/format/jpeg\\" style=\\"width:100%;height:auto;display:block;\\">< img src=\\"https://img.picing.com/8926900743011397483_800X800_1zW.jpg?imageMogr2/quality/93/thumbnail/800x%3E/format/jpeg\\" style=\\"width:100%;height:auto;display:block;\\"></p >","categoryId":"864698700988933","categoryName":"超级科技","brandId":null,"brandName":null,"auditPassTime":null,"saleState":1,"freePost":null,"unitPrice":"500.00","discountRate":null,"channelType":2,"outSpuId":null,"saleAttributeList":[{"name":"件数","value":"[\\"1件\\"]"}],"paramAttributeList":[],"sellNum":0,"state":2,"supplierPriceBegan":"113.85","supplierPriceEnd":"99.00","salePriceBegan":"113.85","salePriceEnd":"113.85","freightTemplateId":"2","deliverTimeType":null,"maxDeliverDay":null,"accountId":"2","salePrice":"200.00","goodsInfo":null},"skuList":[{"id":"874800097796549","img":"https://img.picing.com/7350880213017198117_800X800_sW.jpg?imageMogr2/quality/93/thumbnail/800x%3E/format/jpeg","barCode":null,"saleAttribute":[{"name":"件数","value":"1件"}],"weight":null,"name":"FILORGA/菲洛嘉十全大补面膜50ml 新款-1件","volume":null,"spuId":"874800097726917","marketPrice":"500.00","salePrice":"200.00","buyStartQty":1,"supplyPrice":"113.85","unitPrice":"500.00","outSkuId":null,"itemCode":"WM1BI04","salesStatus":1,"stock":null}],"choose":null}],"total":1,"size":10,"current":1,"pages":1}
                """;
        JacksonConfig jacksonConfig = new JacksonConfig();
        ObjectMapper mapper = new ObjectMapper()
                .registerModule(jacksonConfig.moneyJacksonModule())
                .registerModule(jacksonConfig.enumDeserializeModule())
                .registerModule(jacksonConfig.jsonTimeModule());
        Page<ApiSpuDetailVO> page = mapper.readValue(str, new TypeReference<Page<ApiSpuDetailVO>>() { });
        System.out.println(page);
    }

    /**
     * 获取分类列表
     */
    public List<ApiCategoryVO> getCategoryList(GoodsCmd.CategoryListReq req) {
        return executeList(OpenApiPaths.Goods.BASE + OpenApiPaths.Goods.CATEGORY_LIST, req, m ->
                JSONUtil.toBean(JSONUtil.toJsonStr(m), ApiCategoryVO.class));
    }

    /**
     * 品牌分页列表
     */
    public List<PalletBrand> getBrandList(GoodsCmd.BrandListReq req) {
        return executeList(OpenApiPaths.Goods.BASE + OpenApiPaths.Goods.BRAND_LIST, req, m -> {
            PalletBrand b = new PalletBrand();
            b.setBrandId(String.valueOf(m.get("brandId")));
            b.setBrandName((String) m.get("brandName"));
            b.setLogo((String) m.get("logo"));
            return b;
        });
    }

    /**
     * 批量获取品牌
     */
    public List<PalletBrand> getBrands(GoodsCmd.BrandIdsReq req) {
        return executeList(OpenApiPaths.Goods.BASE + OpenApiPaths.Goods.BRANDS, req, m -> {
            PalletBrand b = new PalletBrand();
            b.setBrandId(String.valueOf(m.get("brandId")));
            b.setBrandName((String) m.get("brandName"));
            b.setLogo((String) m.get("logo"));
            return b;
        });
    }

    /**
     * 渠道类型列表（无入参）
     */
    public List<PalletChannelType> getChannelTypeList() {
        return executeList(OpenApiPaths.Goods.BASE + OpenApiPaths.Goods.CHANNEL_TYPE_LIST, null, m -> {
            PalletChannelType ct = new PalletChannelType();
            ct.setChannelType((String) m.get("channelType"));
            ct.setChannelName((String) m.get("channelName"));
            return ct;
        });
    }

    /**
     * 省市区地址列表（无入参）
     */
    public List<PalletAreaAddress> getAreaAddressList() {
        return executeList(OpenApiPaths.Goods.BASE + OpenApiPaths.Goods.AREA_LIST, null, m -> {
            PalletAreaAddress a = new PalletAreaAddress();
            a.setAreaCode((String) m.get("areaCode"));
            a.setAreaName((String) m.get("areaName"));
            a.setParentCode((String) m.get("parentCode"));
            a.setLevel(m.get("level") != null ? ((Number) m.get("level")).intValue() : null);
            return a;
        });
    }

    // ===== 订单接口 =====

    /**
     * 计算运费，返回运费金额（分）
     */
    public Long calculateFreight(ApiOrderFreightReq req) {
        return execute(OpenApiPaths.Order.BASE + OpenApiPaths.Order.FREIGHT, req, data ->
                data instanceof Number ? ((Number) data).longValue() : null);
    }

    /**
     * 创建订单
     */
    public Map<String, Object> createOrder(ApiOrderSubmitReq req) {
        return execute(OpenApiPaths.Order.BASE + OpenApiPaths.Order.SUBMIT, req, data ->
                (Map<String, Object>) data);
    }

    /**
     * 获取订单详情
     */
    public Map<String, Object> getOrderDetail(OrderCmd.OrderId req) {
        return execute(OpenApiPaths.Order.BASE + OpenApiPaths.Order.DETAIL, req, data ->
                (Map<String, Object>) data);
    }

    /**
     * 查询物流轨迹
     */
    public List<Map<String, Object>> queryTrackList(OrderCmd.OrderId req) {
        return execute(OpenApiPaths.Order.BASE + OpenApiPaths.Order.TRACK, req, data ->
                (List<Map<String, Object>>) data);
    }

    /**
     * 获取账户信息（无入参）
     */
    public Map<String, Object> getAccountInfo() {
        return execute(OpenApiPaths.Account.BASE + OpenApiPaths.Account.INFO, null, data ->
                (Map<String, Object>) data);
    }

    // ===== 核心执行方法 =====

    /**
     * 执行单对象请求
     *
     * <p>统一处理：URL 拼接 + 鉴权 Header + JSON 序列化 + 响应解析（data 字段）+ 异常日志</p>
     *
     * @param uri    接口路径（如 /api/goods/spuDetail）
     * @param req    请求对象（任意可序列化对象），null 时发送空 JSON
     * @param mapper 将响应 data 映射为目标类型的函数
     * @param <T>    目标类型
     * @return 目标对象，请求失败或 data 为空返回 null
     */
    private <T> T execute(String uri, Object req, Function<Object, T> mapper) {
        try {
            String body = send(uri, req);
            Map<String, Object> result = JSONUtil.toBean(body, Map.class);

            if (!isSuccess(result)) {
                log.warn("[platform] {} 返回失败: {}", uri, body);
                return null;
            }

            Object data = result.get("data");
            if (data == null) {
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
     * @param mapper 将列表元素（Map）映射为目标类型的函数
     * @param <T>    目标类型
     * @return 目标列表，请求失败或 data 为空返回空列表
     */
    private <T> List<T> executeList(String uri, Object req, Function<Map<String, Object>, T> mapper) {
        try {
            String body = send(uri, req);
            Map<String, Object> result = JSONUtil.toBean(body, Map.class);

            if (!isSuccess(result)) {
                log.warn("[platform] {} 返回失败: {}", uri, body);
                return new ArrayList<>();
            }

            Object data = result.get("data");
            if (!(data instanceof List)) {
                return new ArrayList<>();
            }

            List<Map<String, Object>> dataList = (List<Map<String, Object>>) data;
            List<T> list = new ArrayList<>(dataList.size());
            for (Map<String, Object> item : dataList) {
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
    private boolean isSuccess(Map<String, Object> result) {
        if (result == null) {
            return false;
        }
        // TODO: 根据实际返回格式调整（如 code/msg 字段）
        Object success = result.get("success");
        if (success instanceof Boolean) {
            return (Boolean) success;
        }
        // 也支持 code = 0 / "0" / "200" 等
        Object code = result.get("code");
        if (code != null) {
            return "0".equals(code.toString()) || "200".equals(code.toString());
        }
        return false;
    }
}
