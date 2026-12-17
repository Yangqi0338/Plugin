package com.newzkl.platform.plugin.activity.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.plugin.activity.infrastructure.entity.CciActivityMonthBillDO;
import com.newzkl.platform.plugin.activity.model.query.CciActivityMonthBillQuery;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * CCI 活动月账单 DAO
 *
 * @author noah
 */
@Mapper
public interface CciActivityMonthBillDAO extends BaseMapper<CciActivityMonthBillDO> {

    /**
     * 构建单结算周期单活动类型查询条件
     *
     * @param billMonth 结算周期 (yyyy-MM)
     * @param activityType 账单活动类型
     * @return 查询条件包装
     */
    default BaseLambdaQueryWrapper<CciActivityMonthBillDO> getLw(String billMonth, CciActivityEnum.ActivityType activityType) {
        BaseLambdaQueryWrapper<CciActivityMonthBillDO> wrapper = new BaseLambdaQueryWrapper<>(CciActivityMonthBillDO.class);
        wrapper.eq(CciActivityMonthBillDO::getBillMonth, billMonth);
        wrapper.eq(CciActivityMonthBillDO::getActivityType, activityType);
        return wrapper;
    }

    /**
     * 构建账单分页查询条件
     *
     * @param query 账单查询
     * @return 查询条件包装 (billMonth 倒序)
     */
    default BaseLambdaQueryWrapper<CciActivityMonthBillDO> getLw(CciActivityMonthBillQuery query) {
        BaseLambdaQueryWrapper<CciActivityMonthBillDO> wrapper = new BaseLambdaQueryWrapper<>(CciActivityMonthBillDO.class);
        wrapper.like(cn.hutool.core.util.StrUtil.isNotBlank(query.getBillMonth()), CciActivityMonthBillDO::getBillMonth, query.getBillMonth());
        wrapper.eq(query.getState() != null, CciActivityMonthBillDO::getState, query.getState());
        wrapper.orderByDesc(CciActivityMonthBillDO::getBillMonth);
        wrapper.orderBy(query);
        return wrapper;
    }

    /**
     * 支付绑定增量累加 upsert (INSERT ... ON DUPLICATE KEY UPDATE, 撞 uk_month_activity 即转累加)
     *
     * <p>已结算行 (state=1) 不累加 (结算后迟到事件不改终值); 累加非幂等, 重复事件由
     * 关联绑定层首建守卫挡住, 竞态产生的少量重复由月度任务重算回填纠正</p>
     *
     * @param id 雪花ID (仅首建生效)
     * @param billMonth 结算周期 (yyyy-MM)
     * @param activityType 账单活动类型码
     * @param orderDelta 订单数增量
     * @param goodsDelta 商品数增量
     * @param userDelta 人数增量
     * @param revenueDeltaCent 项目月营收增量 (bigint 分口径)
     * @param salesDeltaCent 销售总业绩增量 (bigint 分口径, 个人业绩 + 直推业绩)
     * @return 影响行数 (1 = 首建, 2 = 命中累加)
     */
    @Insert("INSERT INTO cci_activity_month_bill "
            + "(id, bill_month, activity_type, settle_order_count, settle_goods_count, settle_user_count, project_revenue, total_sales_amount, state, del_flag, create_time, update_time) "
            + "VALUES (#{id}, #{billMonth}, #{activityType}, #{orderDelta}, #{goodsDelta}, #{userDelta}, #{revenueDeltaCent}, #{salesDeltaCent}, 0, 0, NOW(), NOW()) "
            + "ON DUPLICATE KEY UPDATE "
            + "settle_order_count = IF(state = 0, settle_order_count + VALUES(settle_order_count), settle_order_count), "
            + "settle_goods_count = IF(state = 0, settle_goods_count + VALUES(settle_goods_count), settle_goods_count), "
            + "settle_user_count = IF(state = 0, settle_user_count + VALUES(settle_user_count), settle_user_count), "
            + "project_revenue = IF(state = 0, project_revenue + VALUES(project_revenue), project_revenue), "
            + "total_sales_amount = IF(state = 0, IFNULL(total_sales_amount, 0) + VALUES(total_sales_amount), total_sales_amount)")
    int upsertAccumulate(@Param("id") Long id, @Param("billMonth") String billMonth,
                         @Param("activityType") Integer activityType, @Param("orderDelta") int orderDelta,
                         @Param("goodsDelta") int goodsDelta, @Param("userDelta") int userDelta,
                         @Param("revenueDeltaCent") Long revenueDeltaCent, @Param("salesDeltaCent") Long salesDeltaCent);
}
