package com.newzkl.platform.plugin.activity.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.activity.action.cmd.CciBillSettleCmd;
import com.newzkl.platform.plugin.activity.domain.service.CciActivityMonthBillDomain;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityMonthBillDTO;
import com.newzkl.platform.plugin.activity.model.query.CciActivityMonthBillQuery;
import com.newzkl.platform.plugin.activity.model.query.CciBillOrderQuery;
import com.newzkl.platform.plugin.activity.model.query.CciBillUserQuery;
import com.newzkl.platform.plugin.activity.model.res.CciBillOrderRes;
import com.newzkl.platform.plugin.activity.model.res.CciBillSettleInfoRes;
import com.newzkl.platform.plugin.activity.model.res.CciBillUserRes;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * CCI 活动月账单控制器 (管理端)
 *
 * <p>月度分红结算运营链路: 结算弹窗查询 / 确认结算; 查询接口另见本控制器分页端点</p>
 *
 * @author noah
 */
@RestController
@RequestMapping("/cci/bill")
@RequiredArgsConstructor
@Slf4j
@FuncPermission(value = "CCI活动账单")
public class CciActivityBillController {

    private final CciActivityMonthBillDomain cciActivityMonthBillDomain;

    /**
     * 结算弹窗查询 (按结算单ID)
     *
     * <p>分红比例回显当前配置实时值 (展示用), 确认结算按账单行快照比例计算</p>
     *
     * @param billId 结算单ID (账单行主键)
     * @return 弹窗回显数据
     */
    @PostMapping("/settleInfo")
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.CHANNEL, AccountEnum.Client.MMT_CHANNEL})
    @FuncPermission(value = "CCI账单结算弹窗")
    public PlatformResult<CciBillSettleInfoRes> settleInfo(@RequestParam("billId") Long billId) {
        return PlatformResult.success(cciActivityMonthBillDomain.settleInfo(billId));
    }

    /**
     * 确认结算
     *
     * <p>实际结算分红 = 调整后最终值 × 账单快照比例, 逐人按团队业绩占比分摊入 CCI 账户
     * (bizNo 幂等); 当月账单不可结算, 已结算重复点击直接拒绝</p>
     *
     * @param cmd 结算入参
     * @return 操作结果
     */
    @PostMapping("/settle")
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.CHANNEL, AccountEnum.Client.MMT_CHANNEL})
    @FuncPermission(value = "CCI账单确认结算")
    public PlatformResult<Object> settle(@Valid @RequestBody CciBillSettleCmd.Settle cmd) {
        cciActivityMonthBillDomain.settle(cmd.getBillId(), cmd.getAdjustedRevenue());
        return PlatformResult.success();
    }

    /**
     * 账单分页
     *
     * <p>全局单账单, 查询条件只留周期/状态 (office-hours 分歧1 裁定)</p>
     *
     * @param query 账单查询
     * @return 账单分页 (billMonth 倒序)
     */
    @PostMapping("/page")
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.CHANNEL, AccountEnum.Client.MMT_CHANNEL})
    @FuncPermission(value = "CCI账单分页")
    public PlatformResult<Page<CciActivityMonthBillDTO>> page(@Valid @RequestBody CciActivityMonthBillQuery query) {
        return PlatformResult.success(cciActivityMonthBillDomain.pageBills(query));
    }

    /**
     * 人员明细分页 (按结算单ID)
     *
     * @param query 人员明细查询 (billId 必传)
     * @return 人员明细分页 (团队业绩占比倒序, 含用户昵称/头像)
     */
    @PostMapping("/userPage")
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.CHANNEL, AccountEnum.Client.MMT_CHANNEL})
    @FuncPermission(value = "CCI账单人员明细")
    public PlatformResult<Page<CciBillUserRes>> userPage(@Valid @RequestBody CciBillUserQuery query) {
        return PlatformResult.success(cciActivityMonthBillDomain.pageUsers(query));
    }

    /**
     * 订单明细分页 (按结算单ID)
     *
     * @param query 订单明细查询 (billId 必传)
     * @return 订单明细分页 (orderId 倒序, 含下单人昵称)
     */
    @PostMapping("/orderPage")
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.CHANNEL, AccountEnum.Client.MMT_CHANNEL})
    @FuncPermission(value = "CCI账单订单明细")
    public PlatformResult<Page<CciBillOrderRes>> orderPage(@Valid @RequestBody CciBillOrderQuery query) {
        return PlatformResult.success(cciActivityMonthBillDomain.pageOrders(query));
    }
}
