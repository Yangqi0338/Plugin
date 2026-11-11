package com.newzkl.platform.plugin.openapi.action.cmd;

import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import lombok.Data;

import java.util.List;

/**
 * @author muc_fang
 * @Description:
 * @date 2023/12/159:43
 */
public class GoodsCmd {
    @Data
    public static class SpuIdReq {
        /**
         * spuId
         */
        private Long spuId;
    }
    @Data
    public static class SpuIdListReq {
        /**
         * spuId集合
         */
        private List<Long> spuIdList;
    }
    @Data
    public static class CategoryListReq {
        /**
         * 上级ID: 0或不传表示查询所有分类
         */
        private Long pid;
    }

    @Data
    public static class BrandListReq extends PageQuery {
    }

    @Data
    public static class BrandIdsReq {
        /**
         * 品牌ID列表
         */
        private List<String> brandIds;
    }
    @Data
    public static class MarketGoodsInfoReq {
        /**
         * 商品id
         */
        private Long goodsId;
        /**
         * 商品标签
         */
        private String label;
    }
    @Data
    public static class GoldRealTimePriceReq {
        /**
         * 实时金价
         */
        private String price;
    }
    @Data
    public static class Header{
        String appId= "appId";
        String sign = "sign";
        String waitSignString = "waitSignString";
        String timeStamp= "timeStamp";
        String randomNumber= "randomNumber";
    }

    /**
     * store_goods 列表查询入参（返回完整商品信息）
     */
    @Data
    public static class StoreGoodsListReq {
        /** 页码 */
        private Integer pageNo = 1;

        /** 每页条数 */
        private Integer pageSize = 10;

        /** SPU_ID 集合 */
        private List<Long> spuIdList;

        /** SPU 名称（模糊） */
        private String spuName;

        /** 商品上下架状态 (0 上架 / 1 下架) */
        private Integer spuState;
    }
}
