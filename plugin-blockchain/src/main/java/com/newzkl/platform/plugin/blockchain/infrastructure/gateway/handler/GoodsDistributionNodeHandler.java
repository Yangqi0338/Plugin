package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.newzkl.platform.base.biz.goods.application.goods.service.goods.GoodsQueryService;
import com.newzkl.platform.base.biz.goods.application.goods.service.spu.SpuCategoryService;
import com.newzkl.platform.base.biz.goods.model.biz.vo.CategoryLayerVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.biz.store.application.service.StoreGoodsService;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 渠道商选品上链节点 (上链数据=商品当前主数据, 即供应商最后审核通过/修改后的数据)
 *
 * @author noah
 */
@Slf4j
@Component
public class GoodsDistributionNodeHandler extends AbstractEvidenceNodeHandler {

    /**
     * 铺货查询服务 (按铺货行主键反查归属渠道商/SPU/铺货时间)
     */
    private final StoreGoodsService storeGoodsService;

    /**
     * 商品查询服务 (组装商品主数据快照, 口径对齐 SpuAuditNodeHandler)
     */
    private final GoodsQueryService goodsQueryService;
    /**
     * 类目查询服务 (快照类目名翻译)
     */
    private final SpuCategoryService spuCategoryService;

    public GoodsDistributionNodeHandler(StoreGoodsService storeGoodsService, GoodsQueryService goodsQueryService,
                                        SpuCategoryService spuCategoryService) {
        super(BizType.GOODS_DISTRIBUTION, "distributionId");
        this.storeGoodsService = storeGoodsService;
        this.goodsQueryService = goodsQueryService;
        this.spuCategoryService = spuCategoryService;
    }

    @Override
    protected List<BlockEvidenceDTO> assemble(String bizNo, JSONObject payload) {
        StoreGoodsDTO storeGoods = storeGoodsService.storeGoodsById(Long.parseLong(bizNo));
        if (storeGoods == null || StoreGoodsEnum.Type.SPU != storeGoods.getDataType()) {
            // 商品级行才产生存证: SKU 行/行缺失跳过, 一铺货只出一条商品级存证
            log.info("铺货行非商品级或缺失, 不产生存证记录, event : {}, distributionId : {}, dataType : {}",
                    bizType().getEvent(), bizNo, storeGoods == null ? null : storeGoods.getDataType());
            return List.of();
        }
        SpuVO spu = goodsQueryService.spuVO(storeGoods.getSpuId());
        if (spu == null) {
            log.warn("商品主数据查询为空, 不产生存证记录, event : {}, distributionId : {}, spuId : {}",
                    bizType().getEvent(), bizNo, storeGoods.getSpuId());
            return List.of();
        }
        String summary = StrUtil.format("渠道商选品商品「{}」(编码 {})", spu.getName(), spu.getCode());
        String subject = buildSubject(spu);
        // 业务发生时间: 负载 occurredAt (选品落库时刻) 优先, 缺失回查铺货行创建时间
        LocalDateTime bizTime = payload.getLocalDateTime("occurredAt", null) != null
                ? payload.getLocalDateTime("occurredAt", null) : storeGoods.getCreateTime();
        List<BlockEvidenceDTO> records = new ArrayList<>();
        for (PurseEnum.User role : bizType().getChainRoles()) {
            // 选品单据仅渠道商归属, 其余角色 (枚举扩展新增时) 无归属跳过
            Long accountId = role == PurseEnum.User.CHANNEL ? storeGoods.getChannelId() : null;
            if (accountId == null) {
                log.info("角色归属缺失, 跳过该角色存证, event : {}, role : {}, distributionId : {}",
                        bizType().getEvent(), role, bizNo);
                continue;
            }
            BlockEvidenceDTO record = newRecord(role, accountId, summary);
            record.setBizGroupNo(bizNo);
            // 选品归属门店, 上链成功事件透传 BI 做门店级统计
            record.setStoreId(storeGoods.getStoreId());
            record.setSubject(subject);
            record.setBizTime(bizTime);
            records.add(record);
        }
        return records;
    }

    /**
     * 构建展示主体快照 (商品卡片信息, 组装时点定格, 口径对齐 SpuAuditNodeHandler)
     *
     * @param spu 商品主数据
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
