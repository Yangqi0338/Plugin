package com.newzkl.platform.plugin.bi.model.res.supplier;

import lombok.Data;

import java.io.Serializable;

/**
 * 供应商工作台分组待办
 */
@Data
public class SupplierWorkbenchTodoRes implements Serializable {

    /**
     * 商家待办
     */
    private MerchantTodo merchant = new MerchantTodo();

    /**
     * 订单待办
     */
    private OrderTodo order = new OrderTodo();

    /**
     * 售后待办
     */
    private AfterSaleTodo afterSale = new AfterSaleTodo();

    /**
     * 商品待办
     */
    private GoodsTodo goods = new GoodsTodo();

    /**
     * 商家待办
     */
    @Data
    public static class MerchantTodo implements Serializable {

        /**
         * 经营待办数
         *
         * @ext 事实源未接入, 当前返回 0
         */
        private Integer operationTodoCount = 0;

        /**
         * 待处理违规数
         */
        private Integer pendingViolationCount = 0;
    }

    /**
     * 订单待办
     */
    @Data
    public static class OrderTodo implements Serializable {

        /**
         * 待发货订单数
         */
        private Integer waitDeliveryCount = 0;

        /**
         * 即将超时订单数
         *
         * @ext 事实源未接入, 当前返回 0
         */
        private Integer nearTimeoutCount = 0;
    }

    /**
     * 售后待办
     */
    @Data
    public static class AfterSaleTodo implements Serializable {

        /**
         * 待处理售后数
         */
        private Integer pendingAfterSaleCount = 0;
    }

    /**
     * 商品待办
     */
    @Data
    public static class GoodsTodo implements Serializable {

        /**
         * 库存紧张商品数
         */
        private Integer lowStockCount = 0;

        /**
         * 售罄商品数
         */
        private Integer soldOutCount = 0;
    }
}
