package com.newzkl.platform.plugin.bi.model.dto;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import lombok.Data;

import java.io.Serializable;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.TreeSet;

/**
 * MMT 当前小中台经营查询范围
 */
@Data
public class MmtHomeScope implements Serializable {

    /** 当前小中台有效门店 */
    private Set<Long> storeIds = new LinkedHashSet<>();

    /** 当前小中台所属渠道商账号 */
    private Set<Long> channelIds = new LinkedHashSet<>();

    /**
     * 是否为空范围
     *
     * @return 无任何门店与渠道商归属时为 true
     */
    public boolean isEmpty() {
        boolean noStores = storeIds == null || storeIds.isEmpty();
        boolean noChannels = channelIds == null || channelIds.isEmpty();
        return noStores && noChannels;
    }

    /**
     * 范围签名，用于缓存键区分经营范围
     *
     * @return 稳定签名
     */
    public String signature() {
        String source = "stores=" + joinSorted(storeIds) + "&channels=" + joinSorted(channelIds);
        return DigestUtil.sha256Hex(source);
    }

    private String joinSorted(Set<Long> ids) {
        Set<Long> sorted = new TreeSet<>();
        if (ids != null) {
            ids.stream().filter(java.util.Objects::nonNull).forEach(sorted::add);
        }
        return StrUtil.join(",", sorted);
    }
}
