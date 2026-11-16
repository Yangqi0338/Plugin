package com.newzkl.platform.plugin.bi.model.res.admin;

import lombok.Data;

import java.io.Serializable;

/**
 * 学习中心今日访问概况
 *
 * <p>口径 = 登录用户学习内容详情页访问; PV 为今日访问次数累加, UV 为今日访问人数(账号去重),
 * 游客访问不投递事件不计入</p>
 */
@Data
public class LearningVisitOverviewRes implements Serializable {

    /** 今日访问次数(PV)
     * @ext 今日数据走实时宽表, 明日归档后由日宽表承载
     */
    private Long pv;

    /** 今日访问人数(UV)
     * @ext 按账号×内容×统计日去重后计数
     */
    private Long uv;
}
