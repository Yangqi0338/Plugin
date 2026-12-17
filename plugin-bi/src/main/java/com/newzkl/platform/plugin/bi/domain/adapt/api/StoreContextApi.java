package com.newzkl.platform.plugin.bi.domain.adapt.api;

import com.newzkl.platform.plugin.bi.model.dto.StoreBrief;

import java.util.List;

/**
 * 门店上下文出站端口 (outbound port)
 *
 * <p>数字门店端登录主体为渠道商账号(client=channel), 本端口负责解析名下门店与平台门店总量;
 * 消费侧只见本端口, 由基础设施层经门店域实现</p>
 */
public interface StoreContextApi {

    /**
     * 查询渠道商名下门店列表
     *
     * <p>供门店级接口做单店默认直取/多店必传/归属校验(fail-closed)</p>
     *
     * @param accountId 渠道商账号ID
     * @return 门店列表, 无门店返回空列表
     */
    List<StoreBrief> listByChannel(Long accountId);

    /**
     * 查询平台门店总数(数字门店开通数, 当前值直查)
     *
     * @return 门店总数
     */
    long countAll();

    /**
     * 解析门店归属渠道商账号
     *
     * <p>C 端流量埋点只携带 storeId 上报, 门店流量宽表主体隔离(user_id)需要归属渠道商账号;
     * 门店不存在返回 null, 调用方按归属缺失跳过写入</p>
     *
     * @param storeId 门店ID
     * @return 归属渠道商账号ID, 门店不存在返回 null
     */
    Long channelId(Long storeId);
}
