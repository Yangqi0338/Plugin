package com.newzkl.platform.plugin.appmarket.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.appmarket.action.cmd.AppMarketDividendSettleCommand;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketDividendDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketDividendBillDTO;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketDividendBillQuery;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketDividendUserBillQuery;
import com.newzkl.platform.plugin.appmarket.model.res.AppMarketDividendUserBillRes;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 应用市场月度分红控制器 (管理端)
 *
 * <p>账单查询、人员明细、调整营收与人工结算发放</p>
 *
 * @author noah
 */
@RestController
@RequestMapping("/appmarket/dividend")
@RequiredArgsConstructor
@FuncPermission(value = "应用市场分红账单", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
public class AppMarketDividendController {

    private final AppMarketDividendDomain appMarketDividendDomain;

    /**
     * 分红账单分页
     *
     * @param query 查询条件
     * @return 账单分页, 按周期倒序
     */
    @PostMapping("/page")
    @FuncPermission(value = "分红账单分页", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<Page<AppMarketDividendBillDTO>> page(@RequestBody AppMarketDividendBillQuery query) {
        return PlatformResult.success(appMarketDividendDomain.pageBills(query));
    }

    /**
     * 分红人员明细分页
     *
     * @param query 查询条件
     * @return 人员明细分页, 含账号昵称与头像
     */
    @PostMapping("/userPage")
    @FuncPermission(value = "分红人员明细分页", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<Page<AppMarketDividendUserBillRes>> userPage(
            @Valid @RequestBody AppMarketDividendUserBillQuery query) {
        return PlatformResult.success(appMarketDividendDomain.pageUsers(query));
    }

    /**
     * 人工结算并发放 CCI
     *
     * @param command 结算命令, 可携带调整后项目月营收
     * @return 操作结果
     */
    @PostMapping("/settle")
    @FuncPermission(value = "分红账单结算", client = {AccountEnum.Client.ADMIN, AccountEnum.Client.MMT_CHANNEL})
    public PlatformResult<Object> settle(@Valid @RequestBody AppMarketDividendSettleCommand command) {
        appMarketDividendDomain.settle(command.getBillId(), command.getAdjustedRevenue());
        return PlatformResult.success();
    }
}
