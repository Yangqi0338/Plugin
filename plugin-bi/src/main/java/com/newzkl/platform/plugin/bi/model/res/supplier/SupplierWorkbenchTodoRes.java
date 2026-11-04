package com.newzkl.platform.plugin.bi.model.res.supplier;

import lombok.Data;

import java.io.Serializable;

/** 供应商工作台分组待办 */
@Data
public class SupplierWorkbenchTodoRes implements Serializable {

    private MerchantTodo merchant = new MerchantTodo();
    private OrderTodo order = new OrderTodo();
    private AfterSaleTodo afterSale = new AfterSaleTodo();
    private GoodsTodo goods = new GoodsTodo();

    @Data
    public static class MerchantTodo implements Serializable {
        private Integer storeWarningCount = 0;
        private Integer pendingViolationCount = 0;
    }

    @Data
    public static class OrderTodo implements Serializable {
        private Integer waitDeliveryCount = 0;
        private Integer waitPayCount = 0;
    }

    @Data
    public static class AfterSaleTodo implements Serializable {
        private Integer pendingAfterSaleCount = 0;
    }

    @Data
    public static class GoodsTodo implements Serializable {
        private Integer lowStockCount = 0;
        private Integer soldOutCount = 0;
    }
}
