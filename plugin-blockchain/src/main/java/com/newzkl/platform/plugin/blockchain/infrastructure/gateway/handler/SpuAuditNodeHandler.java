package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.newzkl.platform.base.biz.goods.application.goods.service.goods.GoodsQueryService;
import com.newzkl.platform.base.biz.goods.application.goods.service.spu.SpuCategoryService;
import com.newzkl.platform.base.biz.goods.model.biz.vo.CategoryLayerVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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
    /**
     * 类目查询服务 (快照类目名翻译)
     */
    private final SpuCategoryService spuCategoryService;

    public SpuAuditNodeHandler(GoodsQueryService goodsQueryService, SpuCategoryService spuCategoryService) {
        super(BizType.GOODS_AUDIT, "spuId");
        this.goodsQueryService = goodsQueryService;
        this.spuCategoryService = spuCategoryService;
    }

    @Override
    protected List<BlockEvidenceDTO> assemble(String bizNo, JSONObject payload) {
        SpuVO spu = goodsQueryService.spuVO(Long.parseLong(bizNo));
        if (spu == null) {
            log.warn("业务单据查询为空, 不产生存证记录, event : {}, spuId : {}", bizType().getEvent(),bizNo);
            return List.of();
        }
        String summary = StrUtil.format("商品「{}」(编码 {}) 审核通过", spu.getName(), spu.getCode());
        String subject = buildSubject(spu);
        // 业务发生时间: 负载 occurredAt 优先, 缺失回查单据审核通过时间
        LocalDateTime bizTime = payload.getLocalDateTime("occurredAt", null) != null
                ? payload.getLocalDateTime("occurredAt", null) : spu.getAuditPassTime();
        List<BlockEvidenceDTO> records = new ArrayList<>();
        for (PurseEnum.User role : bizType().getChainRoles()) {
            // 商品单据仅供应商归属, 其余角色 (枚举扩展新增时) 无归属跳过
            Long accountId = role == PurseEnum.User.SUPPLIER ? spu.getAccountId() : null;
            if (accountId == null) {
                log.info("角色归属缺失, 跳过该角色存证, event : {}, role : {}, spuId : {}", bizType().getEvent(),role, bizNo);
                continue;
            }
            BlockEvidenceDTO record = newRecord(role, accountId, summary);
            record.setBizGroupNo(bizNo);
            record.setSubject(subject);
            record.setBizTime(bizTime);
            records.add(record);
        }
        return records;
    }

    /**
     * 构建展示主体快照 (商品卡片信息, 组装时点定格)
     *
     * @param spu 商品
     * @return 快照 JSON: name/spuId/img/title/code/tags/categoryName/state/salePrice/skuSpecs, 空字段不落; name 缺失返回 null
     */
    private String buildSubject(SpuVO spu) {
        if (StrUtil.isBlank(spu.getName())) {
            return null;
        }
        JSONObject subject = new JSONObject();
        subject.set("name", spu.getName());
        subject.set("spuId", spu.getId());
        subject.set("img", spu.getImg());
        subject.set("title", spu.getTitle());
        subject.set("code", spu.getCode());
        List<String> tagCodes = spu.getTags() == null ? List.of()
                : spu.getTags().stream().map(DisplayTagVO::code).filter(StrUtil::isNotBlank).toList();
        if (!tagCodes.isEmpty()) {
            subject.set("tags", tagCodes);
        }
        Map<Long, CategoryLayerVO> categoryMap = SubjectCategorySupport.loadMap(spuCategoryService);
        GoodsSubjectSupport.enrich(subject, spu, categoryMap);
        return subject.toString();
    }
}
