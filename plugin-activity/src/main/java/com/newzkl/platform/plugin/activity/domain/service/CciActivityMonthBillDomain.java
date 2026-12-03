package com.newzkl.platform.plugin.activity.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityMonthBillDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityOrderRelationDTO;
import com.newzkl.platform.plugin.activity.model.query.CciActivityMonthBillQuery;
import com.newzkl.platform.plugin.activity.model.query.CciBillOrderQuery;
import com.newzkl.platform.plugin.activity.model.query.CciBillUserQuery;
import com.newzkl.platform.plugin.activity.model.res.CciBillOrderRes;
import com.newzkl.platform.plugin.activity.model.res.CciBillSettleInfoRes;
import com.newzkl.platform.plugin.activity.model.res.CciBillUserRes;

import java.time.LocalDateTime;

/**
 * CCI 活动月账单领域服务
 *
 * <p>全部 CCI 活动订单按自然月汇总的全局单账单: 订单支付绑定后增量累加 (一月一活动类型一行,
 * upsert 首建即累加), 月度任务重算回填纠偏与分红参数, 结算与查询能力随后续链路扩展</p>
 *
 * @author noah
 */
public interface CciActivityMonthBillDomain {

    /**
     * 订单支付绑定后累加当月账单 (仅首建事件调用)
     *
     * <p>增量累加非重算: 订单数 +1, 人数/商品数按窗口内是否已出现去重累加, 项目月营收累加订单商品金额;
     * 落库走 upsert (行不存在首建即累加, 撞 uk_month_activity 转累加), 已结算行不累加;
     * 竞态导致的少量重复计数由月度任务重算回填纠正</p>
     *
     * @param relation 落库后的订单关联数据 (携订单ID/下单人/SPU/商品金额快照)
     * @param bindTime 支付绑定时刻 (归属结算周期取其自然月)
     */
    void accumulateOnBind(CciActivityOrderRelationDTO relation, LocalDateTime bindTime);

    /**
     * 月度任务: 统计指定结算周期的个人结算记录并回填账单
     *
     * <p>窗口 [周期首日 00:00, 次月首日 00:00) 按关联表 create_time, 游标分批读订单行
     * 累计个人业绩与直推业绩 (直接上级), 团队业绩 = 个人 + 直推, 占比 = 团队业绩 / 月总销售业绩;
     * 账单行缺失 (当月无订单) 空跑, 已结算账单整周期跳过不覆盖</p>
     *
     * @param billMonth 结算周期 (yyyy-MM)
     * @return 落库个人结算行数 (0 = 空跑或跳过)
     */
    int advanceMonthBill(String billMonth);

    /**
     * 当月周期刷新: 只回填账单汇总行, 个人结算行不生成 (留给下月 1 号月度结算任务)
     *
     * <p>与月度结算同口径的全量重算 (窗口 [周期首日 00:00, 次月首日 00:00) 按关联表 create_time),
     * 回填订单数/商品数/人数/项目月营收与销售总业绩/分红比例/预结算分红, 待结算行才可覆盖;
     * 账单行缺失 (当月无订单) 空跑, 已结算账单跳过不覆盖</p>
     *
     * @param billMonth 结算周期 (yyyy-MM)
     * @return 回填完成标记 (0 = 空跑或跳过)
     */
    int refreshBillSummary(String billMonth);

    /**
     * 结算弹窗查询 (按结算单ID)
     *
     * @param billId 结算单ID (账单行主键)
     * @return 弹窗回显数据 (分红比例取当前配置, 营收/预结算分红取账单行快照, billMonth 回显)
     */
    CciBillSettleInfoRes settleInfo(Long billId);

    /**
     * 确认结算 (按结算单ID)
     *
     * <p>实际结算分红 = 调整后最终值 × 账单快照分红比例, 逐人实际结算CCI = 本值按团队业绩占比分摊;
     * 钱包入账按 bizNo 幂等, 单条失败抛错终止 (账单保持待结算), 重试对已入账行幂等续跑</p>
     *
     * @param billId 结算单ID (账单行主键)
     * @param adjustedRevenue 调整项目月营收 (调整后最终值, 非增量)
     */
    void settle(Long billId, Money adjustedRevenue);

    /**
     * 账单分页 (billMonth 倒序, 活动类型为展示常量)
     *
     * @param query 账单查询 (条件只留周期/状态, office-hours 分歧1 裁定)
     * @return 账单分页
     */
    Page<CciActivityMonthBillDTO> pageBills(CciActivityMonthBillQuery query);

    /**
     * 人员明细分页 (按结算单ID, 团队业绩占比倒序, 用户昵称/头像按页补齐)
     *
     * @param query 人员明细查询 (billId 必传)
     * @return 人员明细分页
     */
    Page<CciBillUserRes> pageUsers(CciBillUserQuery query);

    /**
     * 订单明细分页 (按结算单ID, 周期窗口由账单行 billMonth 推导按关联表 create_time, orderId 倒序, 下单人昵称按页补齐)
     *
     * @param query 订单明细查询 (billId 必传)
     * @return 订单明细分页
     */
    Page<CciBillOrderRes> pageOrders(CciBillOrderQuery query);
}
