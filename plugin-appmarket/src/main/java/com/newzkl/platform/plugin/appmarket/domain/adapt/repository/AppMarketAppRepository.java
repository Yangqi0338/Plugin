package com.newzkl.platform.plugin.appmarket.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketAppQuery;

import java.util.List;

/**
 * 应用市场应用仓储
 *
 * @author noah
 */
public interface AppMarketAppRepository {

    /**
     * 按主键查询应用
     *
     * @param id 应用ID
     * @return 应用, 不存在返回 null
     */
    AppMarketAppDTO get(Long id);

    /**
     * 按主键批量查询应用
     *
     * @param ids 应用ID集
     * @return 应用列表, 无则空列表
     */
    List<AppMarketAppDTO> listByIds(List<Long> ids);

    /**
     * 新增应用
     *
     * @param app 应用
     * @return 新记录主键
     */
    Long save(AppMarketAppDTO app);

    /**
     * 更新应用
     *
     * @param app 应用
     * @return 影响行数
     */
    int update(AppMarketAppDTO app);

    /**
     * 分页查询应用
     *
     * @param query 查询条件
     * @return 应用分页
     */
    Page<AppMarketAppDTO> page(AppMarketAppQuery query);

    /**
     * 判断指定应用类型下是否已有应用
     *
     * @param appType 应用类型
     * @return 存在返回 true
     */
    boolean existsByAppType(AppMarketEnum.AppType appType);

    /**
     * 查询指定时点生效的模板应用
     *
     * <p>启用且生效时间不晚于指定时点的店铺分佣模板, 供支付匹配按商品区间命中</p>
     *
     * @param at 判定时点
     * @return 模板应用列表, 无则空列表
     */
    List<AppMarketAppDTO> listEffectiveTemplates(java.time.LocalDateTime at);

    /**
     * 查询当前生效且启用的应用
     *
     * <p>状态启用且生效时间不晚于当前时间; 可选按应用类型与应用ID过滤, 供装修选品使用</p>
     *
     * @param appType 应用类型, 可空
     * @param appId 应用ID, 可空
     * @return 应用列表, 无则空列表
     */
    List<AppMarketAppDTO> listEffectiveApps(AppMarketEnum.AppType appType, Long appId);
}
