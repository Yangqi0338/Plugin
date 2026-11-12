package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.newzkl.platform.base.biz.goods.application.goods.service.goods.GoodsQueryService;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 商品审核通过上链节点
 *
 * @author noah
 */
@Slf4j
@Component
public class SpuAuditNodeHandler extends AbstractEvidenceNodeHandler {
    /**
     * 商品查询服务
     */
    private final GoodsQueryService goodsQueryService;

    public SpuAuditNodeHandler(GoodsQueryService goodsQueryService) {
        super(BizType.GOODS_AUDIT, "spuId");
        this.goodsQueryService = goodsQueryService;
    }

    @Override
    protected List<BlockEvidenceDTO> assemble(String bizNo, JSONObject payload) {
        SpuVO spu = goodsQueryService.spuVO(Long.parseLong(bizNo));
        if (spu == null) {
            log.warn("业务单据查询为空, 不产生存证记录, event : {}, spuId : {}", event(), bizNo);
            return List.of();
        }
        String summary = StrUtil.format("商品「{}」(编码 {}) 审核通过", spu.getName(), spu.getCode());
        List<BlockEvidenceDTO> records = new ArrayList<>();
        for (PurseEnum.User role : bizType().getChainRoles()) {
            // 商品单据仅供应商归属, 其余角色 (枚举扩展新增时) 无归属跳过
            Long accountId = role == PurseEnum.User.SUPPLIER ? spu.getAccountId() : null;
            if (accountId == null) {
                log.info("角色归属缺失, 跳过该角色存证, event : {}, role : {}, spuId : {}", event(), role, bizNo);
                continue;
            }
            records.add(newRecord(role, accountId, summary));
        }
        return records;
    }
}
