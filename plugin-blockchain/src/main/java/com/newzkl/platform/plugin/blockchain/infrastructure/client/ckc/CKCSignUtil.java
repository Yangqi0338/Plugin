package com.newzkl.platform.plugin.blockchain.infrastructure.client.ckc;

import cn.hutool.crypto.SecureUtil;

import java.util.Map;
import java.util.TreeMap;

/**
 * CKC 平台签名工具
 *
 * <p>平台签名规则(见 https://ckc.ccskzj.cn/api-docs.html): 过滤空值参数 → 按参数名
 * 字典序排序 → 拼接 {@code key=value} 字符串(按序以 & 连接) → 末尾追加 secret →
 * 计算 32 位小写 MD5</p>
 *
 * @author noah
 */
public final class CKCSignUtil {

    private CKCSignUtil() {
    }

    /**
     * 组装含公共参数与签名的完整请求参数
     *
     * <p>sign 本身不参与签名; 入参 businessMap 不做防御性拷贝之外的修改</p>
     *
     * @param bizParams 业务参数(key 为平台 API 字段名, 可为 null 值)
     * @param appId     平台分配的应用 ID
     * @param appSecret 平台分配的密钥
     * @param timestamp 10 位 Unix 时间戳(秒)
     * @param nonce     16 位随机字符串
     * @return 完整参数(业务参数 + appid/timestamp/nonce/sign), TreeMap 保证字典序
     */
    public static Map<String, String> signAll(Map<String, String> bizParams, String appId,
                                              String appSecret, String timestamp, String nonce) {
        Map<String, String> all = new TreeMap<>();
        if (bizParams != null) {
            all.putAll(bizParams);
        }
        all.put("appid", appId);
        all.put("timestamp", timestamp);
        all.put("nonce", nonce);
        // 空值参数既不参与签名, 也不随请求发出
        all.values().removeIf(value -> value == null || value.isEmpty());
        StringBuilder query = new StringBuilder();
        for (Map.Entry<String, String> entry : all.entrySet()) {
            String value = entry.getValue();
            if (value == null || value.isEmpty()) {
                continue;
            }
            if (!query.isEmpty()) {
                query.append('&');
            }
            query.append(entry.getKey()).append('=').append(value);
        }
        all.put("sign", SecureUtil.md5(query + appSecret).toLowerCase());
        return all;
    }
}
