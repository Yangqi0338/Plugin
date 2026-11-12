package com.newzkl.platform.plugin.audit.model.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.core.mybatis.handler.JsonColumnObjectMapper;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpuAuditVideoContractTest {

    @Test
    void preservesLegacySingleVideoInStoredAuditContent() throws Exception {
        ObjectMapper mapper = new JsonColumnObjectMapper();
        String historical = "{\"video\":\"old.mp4\"}";

        assertEquals(java.util.List.of("old.mp4"), mapper.readValue(historical, SpuAuditDTO.class).getVideo());
        assertEquals(java.util.List.of("old.mp4"), mapper.readValue(historical, SpuVO.class).getVideo());
    }

    @Test
    void preservesVideoListWhenApplyingAuditContent() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        SpuAuditDTO audit = mapper.readValue("{\"video\":[\"original.mp4\",\"marketing.mp4\"]}", SpuAuditDTO.class);

        SpuDTO content = TransferUtils.transfer(audit, SpuDTO.class);

        assertTrue(mapper.valueToTree(content).get("video").isArray());
        assertEquals("original.mp4", mapper.valueToTree(content).get("video").get(0).asText());
        assertEquals("marketing.mp4", mapper.valueToTree(content).get("video").get(1).asText());
    }
}
