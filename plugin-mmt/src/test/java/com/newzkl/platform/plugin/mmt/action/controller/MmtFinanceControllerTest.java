package com.newzkl.platform.plugin.mmt.action.controller;

import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.mmt.application.service.MmtFinanceService;
import com.newzkl.platform.plugin.mmt.model.req.MmtAlterRecordQuery;
import com.newzkl.platform.plugin.mmt.model.req.MmtPaymentRecordQuery;
import com.newzkl.platform.plugin.mmt.model.req.MmtPurseSummaryReq;
import com.newzkl.platform.plugin.mmt.model.req.MmtPurseUserQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.PostMapping;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("MMT 财务账户控制器")
class MmtFinanceControllerTest {

    @Test
    @DisplayName("控制器限定 MMT_CHANNEL 角色并声明 4 个路由")
    void controllerHasRoleLimitAndRoutes() throws NoSuchMethodException {
        RoleLimit roleLimit = MmtFinanceController.class.getAnnotation(RoleLimit.class);
        assertTrue(roleLimit != null
                && Arrays.asList(roleLimit.client()).contains(AccountEnum.Client.MMT_CHANNEL));
        Method summary = MmtFinanceController.class.getMethod("purseSummary", MmtPurseSummaryReq.class);
        assertEquals("/purse/summary", summary.getAnnotation(PostMapping.class).value()[0]);
        Method payments = MmtFinanceController.class.getMethod("paymentRecords", MmtPaymentRecordQuery.class);
        assertEquals("/payment/records", payments.getAnnotation(PostMapping.class).value()[0]);
        Method alters = MmtFinanceController.class.getMethod("alterRecords", MmtAlterRecordQuery.class);
        assertEquals("/purse/alter-records", alters.getAnnotation(PostMapping.class).value()[0]);
        Method users = MmtFinanceController.class.getMethod("purseUsers", MmtPurseUserQuery.class);
        assertEquals("/purse/users", users.getAnnotation(PostMapping.class).value()[0]);
    }
}
