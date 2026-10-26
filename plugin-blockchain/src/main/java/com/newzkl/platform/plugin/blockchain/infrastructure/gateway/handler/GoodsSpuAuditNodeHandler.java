package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.goods.application.goods.service.goods.GoodsQueryService;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 商品审核通过上链节点
 *
 * <p>按 spuId 查商品单据组装摘要</p>
 *
 * @author noah
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GoodsSpuAuditNodeHandler extends AbstractEvidenceNodeHandler {

    /**
     * 存证业务类型
     */
    private static final EvidenceBizType BIZ_TYPE = EvidenceBizType.GOODS_AUDIT;

    /**
     * 商品查询服务
     */
    private final GoodsQueryService goodsQueryService;

    @Override
    public String event() {
        return BIZ_TYPE.getEvent();
    }

    @Override
    protected String bizNoField() {
        return "spuId";
    }

    @Override
    protected Optional<BlockEvidenceDTO> assemble(String bizNo) {
        try {
            SpuVO spu = goodsQueryService.spuVO(Long.parseLong(bizNo));
            if (spu == null) {
                log.warn("商品单据查询为空, 不产生存证记录, spuId : {}", bizNo);
                return Optional.empty();
            }
            BlockEvidenceDTO record = new BlockEvidenceDTO();
            record.setBizType(BIZ_TYPE);
            record.setSummary(StrUtil.format("商品「{}」(编码 {}) 审核通过", spu.getName(), spu.getCode()));
            record.setAccountType(PurseEnum.User.SUPPLIER.getCode());
            record.setAccountId(spu.getAccountId());
            return Optional.of(record);
        } catch (Exception e) {
            log.warn("商品单据查询失败, 跳过本次存证不阻断发送, spuId : {}", bizNo, e);
            return Optional.empty();
        }
    }
}
