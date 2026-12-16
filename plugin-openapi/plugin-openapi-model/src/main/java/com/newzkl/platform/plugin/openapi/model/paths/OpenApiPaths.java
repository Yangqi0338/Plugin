package com.newzkl.platform.plugin.openapi.model.paths;

/**
 * 开放平台接口路径常量
 *
 * <p>controller 与 gateway 共享, 路径变更只改此处, 编译期即感知不一致。</p>
 *
 * @author KC
 */
public final class OpenApiPaths {

    public static final String API_BASE_PATH = "/api/v1";

    private OpenApiPaths() {
    }

    /**
     * 商品接口路径
     */
    public static final class Goods {
        public static final String BASE               = API_BASE_PATH + "/goods";
        public static final String SELECT_LIST        = "/selectList";
        public static final String SELECT_DETAIL      = "/selectDetail";
        public static final String SPU_LIST           = "/spuList";
        public static final String SKU_LIST          = "/skuList";
        public static final String SPU_DETAIL        = "/spuDetail";
        public static final String SPU_SALE_STATE    = "/spuSaleState";
        public static final String CATEGORY_LIST     = "/categoryList";
        public static final String BRAND_LIST        = "/brandList";
        public static final String BRANDS            = "/brands";
        public static final String CHANNEL_TYPE_LIST = "/channelTypeList";
        public static final String AREA_LIST         = "/areaList";
        public static final String UPDATE_MARKET_GOODS_LABEL = "/updateMarketGoodsLabel";
        public static final String QUERY_ACCOUNT_BIND_MARKET = "/queryAccountBindMarket";

        private Goods() {
        }
    }

    /**
     * 订单接口路径
     */
    public static final class Order {
        public static final String BASE       = API_BASE_PATH + "/order";
        public static final String SUBMIT    = "/submit";
        public static final String FREIGHT   = "/freight";
        public static final String LIST      = "/list";
        public static final String DETAIL    = "/detail";
        public static final String CONFIRM   = "/confirm";
        public static final String ORDER_STATE = "/orderState";
        public static final String TRACK     = "/track";

        private Order() {
        }
    }

    /**
     * 账户接口路径
     */
    public static final class Account {
        public static final String BASE = API_BASE_PATH + "/account";
        public static final String INFO = "/info";

        private Account() {
        }
    }

    /**
     * 渠道商接口路径
     */
    public static final class Channel {
        public static final String BASE      = API_BASE_PATH + "/channel";
        public static final String SYNC_BASE = "/syncBase";

        private Channel() {
        }
    }

    /**
     * 财务接口路径
     */
    public static final class Finance {
        public static final String BASE                       = API_BASE_PATH + "/finance";
        public static final String CHARGE_SYNC_AMOUNT_RECORD  = "/chargeSyncAmountRecord";

        private Finance() {
        }
    }

    /**
     * 退款接口路径
     */
    public static final class Refund {
        public static final String BASE             = API_BASE_PATH + "/refund";
        public static final String SUBMIT          = "/submit";
        public static final String STOP            = "/stop";
        public static final String SUBMIT_FREIGHT = "/submitFreight";
        public static final String FREIGHT_ADDRESS = "/freightAddress";
        public static final String REFUND_STATE    = "/refundState";
        public static final String LIST            = "/list";
        public static final String DETAIL          = "/detail";

        private Refund() {
        }
    }

    /** SCM 开发者通知。P 侧地址生成、A 侧验签和接收入口共用。 */
    public static final class ScmNotify {
        public static final String BASE = "/scm/notify";
        public static final String GOODS = "/goods";
        public static final String GOODS_METADATA_REFRESH = "GOODS_METADATA_REFRESH";
        public static final String ORDER = "/order";
        public static final String REFUND = "/refund";

        private ScmNotify() {
        }
    }
}
