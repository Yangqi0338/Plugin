package com.newzkl.platform.plugin.openapi.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.vo.SpuTagsVO;
import java.util.List;

/**
 * 开放平台商品标签读取
 */
public interface GoodsTagApi {
    /**
     * 解析已验签账号的有效身份
     * @param accountId 当前业务账号
     * @return 唯一可信身份，无法确定时为空
     */
    AccountEnum.Identity viewerIdentity(Long accountId);

    /**
     * 读取当前账号可见的标签
     * @param accountId 当前业务账号
     * @param spuIds 平台原始商品主键
     * @return 已授权标签
     */
    List<SpuTagsVO> current(Long accountId, List<Long> spuIds);
}
