package com.newzkl.platform.plugin.hdh;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.plugin.hdh.model.HdhCallbackResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 会订货回调响应契约测试
 *
 * @author KC
 */
@DisplayName("会订货回调响应")
class HdhCallbackResponseTest {

    @Test
    @DisplayName("成功响应为 success=1")
    void successResponseIsOne() throws Exception {
        String json = new ObjectMapper().writeValueAsString(HdhCallbackResponse.success());
        assertEquals("{\"success\":1}", json);
    }

    @Test
    @DisplayName("失败响应为 success=0")
    void failResponseIsZero() throws Exception {
        String json = new ObjectMapper().writeValueAsString(HdhCallbackResponse.fail());
        assertEquals("{\"success\":0}", json);
    }
}
