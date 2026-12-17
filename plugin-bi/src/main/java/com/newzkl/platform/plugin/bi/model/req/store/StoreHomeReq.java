package com.newzkl.platform.plugin.bi.model.req.store;

import lombok.Data;

import java.io.Serializable;

/**
 * 门店端经营数据请求
 *
 * <p>storeId 缺省时按当前登录渠道商解析: 名下单店默认直取, 多店必传; 传入非名下门店按无权限处理返回空数据</p>
 */
@Data
public class StoreHomeReq implements Serializable {

    /**
     * 门店ID, 渠道商名下多店时必传
     */
    private Long storeId;
}
