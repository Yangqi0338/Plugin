package com.newzkl.platform.plugin.openapi.platform.constant;

/**
 * OpenAPI 常量
 *
 * @author KC
 */
public class OpenapiConstants {

    /**
     * API 版本
     */
    public static final String API_VERSION = "v1";

    /**
     * 基础路径
     */
    public static final String API_BASE_PATH = "/api/" + API_VERSION;

    /**
     * SPU 分页和选品接口
     */
    public static class SpuAPI {
        public static final String BASE = "/spus";
        public static final String SUPPLIER_PENDING_PAGE = "/supplier/pending/page";
        public static final String SUPPLIER_PAGE = "/supplier/page";
        public static final String SELECT = "/select";
        public static final String SUPPLIER_PENDING_PAGE_PATH = API_BASE_PATH + BASE + SUPPLIER_PENDING_PAGE;
        public static final String SUPPLIER_PAGE_PATH = API_BASE_PATH + BASE + SUPPLIER_PAGE;
        public static final String SELECT_PATH = API_BASE_PATH + BASE + SELECT;

        private SpuAPI() {
        }
    }

    /**
     * 供应商相关接口
     */
    public static class SupplierAPI {
        public static final String DETAIL = "/suppliers/detail";
        public static final String REFUND_ADDRESS = "/suppliers/refund-address";
        public static final String SETTLEMENT = "/suppliers/settlement-configs";

        public static final String PENDING_SPUS = API_BASE_PATH + "/suppliers/{id}/spus/pending";
        public static final String APPROVE_SPU = API_BASE_PATH + "/suppliers/{id}/spus/{spuId}/approve";
        public static final String REJECT_SPU = API_BASE_PATH + "/suppliers/{id}/spus/{spuId}/reject";
        public static final String CREATE_STORE_GOODS = API_BASE_PATH + "/suppliers/{id}/spus/{spuId}/store-goods";
        public static final String EDIT_SPU = API_BASE_PATH + "/suppliers/{id}/spus/{spuId}/edit";
    }

    /**
     * 市场相关接口
     */
    public static class MarketAPI {
        public static final String CREATE_MARKET = API_BASE_PATH + "/markets";
        public static final String PUBLISH_SPU = API_BASE_PATH + "/markets/{id}/spus/publish";
    }

    /**
     * 订单相关接口
     */
    public static class OrderAPI {
        public static final String BASE = API_BASE_PATH + "/platform/order";
        public static final String SUBMIT = BASE + "/submit";
        public static final String FREIGHT = BASE + "/freight";
        public static final String CONFIRM = BASE + "/confirm";
        public static final String CANCEL = BASE + "/cancel";
        public static final String ORDER_STATE = BASE + "/orderState";

        private OrderAPI() {
        }
    }

    /**
     * 售后相关接口
     */
    public static class RefundAPI {
        public static final String BASE = API_BASE_PATH + "/platform/refund";
        public static final String SUBMIT = BASE + "/submit";
        public static final String STOP = BASE + "/stop";
        public static final String SUBMIT_FREIGHT = BASE + "/submitFreight";
        public static final String FREIGHT_ADDRESS = BASE + "/freightAddress";
        public static final String REFUND_STATE = BASE + "/refundState";

        private RefundAPI() {
        }
    }

    /**
     * 采购金相关接口
     */
    public static class PurchaseAPI {
        public static final String BALANCE = API_BASE_PATH + "/purchase/balance";
        public static final String RECHARGE = API_BASE_PATH + "/purchase/recharge";
        public static final String HISTORY = API_BASE_PATH + "/purchase/history";
        public static final String CHANNEL_DEDUCT = API_BASE_PATH + "/channel-purchase/deduct";
    }
}
