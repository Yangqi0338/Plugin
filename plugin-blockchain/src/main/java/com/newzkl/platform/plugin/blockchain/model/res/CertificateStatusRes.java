package com.newzkl.platform.plugin.blockchain.model.res;

import lombok.Data;

import java.io.Serializable;

/**
 * 门店开通与证书持有状态出参
 *
 * <p>供前端三步引导判断 (未开通数字门店 → 数字门店授权 → 数据资源授权), 每步一个布尔位</p>
 *
 * @author noah
 */
@Data
public class CertificateStatusRes implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 是否已开通数字门店
     */
    private Boolean storeOpened;

    /**
     * 是否已持有数字门店持有权证书 (上链成功)
     */
    private Boolean storeOwnershipCert;

    /**
     * 是否已持有数据资源持有权证书 (上链成功)
     */
    private Boolean dataResourceCert;
}
