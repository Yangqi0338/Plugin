package com.newzkl.platform.plugin.blockchain.infrastructure.client.ckc;

import cn.hutool.crypto.SecureUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code CKCSignUtil} 行为测试
 *
 * <p>签名规则(平台文档): 过滤空值 → 参数名字典序 → k=v& 拼接 → 末尾拼 secret → 32 位小写 MD5</p>
 *
 * @author noah
 */
@DisplayName("CKC 签名: 过滤空值 + 字典序 + MD5 小写")
class CKCSignUtilTest {

    /**
     * 固定时间戳/随机串的签名结果
     */
    private Map<String, String> signed(Map<String, String> bizParams) {
        return CKCSignUtil.signAll(bizParams, "app-1", "sec-1", "1759419600", "nonce1234567890ab");
    }

    @Test
    @DisplayName("公共参数注入 + 签名按字典序拼接取 MD5 小写")
    void signAll_injectsCommonParamsAndSigns() {
        Map<String, String> bizParams = new LinkedHashMap<>();
        bizParams.put("order_no", "9527");
        bizParams.put("hash", "abc");

        Map<String, String> all = signed(bizParams);

        assertEquals("app-1", all.get("appid"));
        assertEquals("1759419600", all.get("timestamp"));
        assertEquals("nonce1234567890ab", all.get("nonce"));
        // 字典序: appid, hash, nonce, order_no, timestamp
        String expectedQuery = "appid=app-1&hash=abc&nonce=nonce1234567890ab&order_no=9527&timestamp=1759419600";
        String expectedSign = SecureUtil.md5(expectedQuery + "sec-1").toLowerCase();
        assertEquals(expectedSign, all.get("sign"));
        assertEquals(32, all.get("sign").length());
        assertTrue(all.get("sign").equals(all.get("sign").toLowerCase()));
    }

    @Test
    @DisplayName("空值业务参数参与签名前被过滤")
    void signAll_filtersEmptyValues() {
        Map<String, String> bizParams = new LinkedHashMap<>();
        bizParams.put("order_no", "9527");
        bizParams.put("meta", "");

        Map<String, String> all = signed(bizParams);

        assertNull(all.get("meta"));
        String expectedQuery = "appid=app-1&nonce=nonce1234567890ab&order_no=9527&timestamp=1759419600";
        assertEquals(SecureUtil.md5(expectedQuery + "sec-1").toLowerCase(), all.get("sign"));
    }

    @Test
    @DisplayName("bizNo 为 null 时不产生 order_no 参与签名且不出现在参数中")
    void signAll_skipsNullBusinessValues() {
        Map<String, String> bizParams = new LinkedHashMap<>();
        bizParams.put("order_no", null);
        bizParams.put("hash", "abc");

        Map<String, String> all = signed(bizParams);

        assertFalse(all.containsKey("order_no"));
        String expectedQuery = "appid=app-1&hash=abc&nonce=nonce1234567890ab&timestamp=1759419600";
        assertEquals(SecureUtil.md5(expectedQuery + "sec-1").toLowerCase(), all.get("sign"));
    }
}
