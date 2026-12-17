package com.newzkl.platform.plugin.audit.application.impl;

import com.newzkl.platform.base.biz.goods.model.goods.event.SpuSaleChangedByWorkTable;
import org.springframework.context.ApplicationEventPublisher;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SkuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuAttributeVO;
import com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery;
import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.constant.SupplierErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.plugin.audit.application.SpuWorkTableService;
import com.newzkl.platform.plugin.audit.domain.SpuWorkTableDomain;
import com.newzkl.platform.plugin.audit.model.dto.SkuAuditDTO;
import com.newzkl.platform.plugin.audit.model.dto.SpuAuditDTO;
import com.newzkl.platform.plugin.audit.model.dto.SpuWorkTableDTO;
import com.newzkl.platform.plugin.audit.model.event.SpuModifyAuditPassEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * SPU 工单审批应用服务实现
 *
 * @author KC
 */
@Slf4j
@Service("auditPluginSpuWorkTableService")
@RequiredArgsConstructor
public class SpuWorkTableServiceImpl implements SpuWorkTableService {

    private final SpuWorkTableDomain spuWorkTableDomain;
    private final SpuDomain spuDomain;
    private final StoreGoodsDomain storeGoodsDomain;
    private final ApplicationEventPublisher events;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pass(Long workTableId, Map<String, String> skuSalePrice) {
        SpuWorkTableDTO current = spuWorkTableDomain.workTable(workTableId);
        ThrowsException.isNull(current, BaseErrorCode.NODATA, "工单记录不存在");
        // 仅待审核单可通过, 防越态/重复执行
        ThrowsException.isTrue(current.getAuditState() != AuditEnum.State.AUDITING, SupplierErrorCode.AUDIT_STATE);
        // 按工单类型分派执行 SPU 主数据真实变更
        execute(current, skuSalePrice);
        // 变更成功后更新工单状态并落审核价快照
        spuWorkTableDomain.markPass(workTableId, skuSalePrice);
        // 复审覆盖 SKU 和销售规格的增删改，下架仍沿用原有涨价判断。
        if (current.getOperateTarget() == SpuEnum.OperateTarget.SKU_BASE
                || current.getOperateTarget() == SpuEnum.OperateTarget.SALE_ATTRIBUTE) {
            events.publishEvent(new SpuSaleChangedByWorkTable(current.getSpuEditInfo().getId()));
        }
        publishModifyEvent(workTableId, current);
    }

    /**
     * 主体信息修改工单发布修改审核通过事件 (上链存证节点 GOODS_MODIFY 数据来源)
     *
     * <p>仅 SPU_BASE 触发 (D5 口径: 只有信息修改上链, SKU/上下架/属性工单不上链);
     * 事务内注册提交后投递, 回滚不投递; 投递异常不阻断已提交审批</p>
     *
     * @param workTableId 工单主键 (即上链 bizNo, 每次修改唯一)
     * @param workTable   工单审批数据 (取 operateTarget 与 spuId)
     */
    private void publishModifyEvent(Long workTableId, SpuWorkTableDTO workTable) {
        if (SpuEnum.OperateTarget.SPU_BASE != workTable.getOperateTarget()) {
            return;
        }
        Long spuId = workTable.getSpuEditInfo() == null ? null : workTable.getSpuEditInfo().getId();
        if (spuId == null) {
            log.warn("主体信息修改工单缺商品归属, 跳过修改上链事件, workTableId : {}", workTableId);
            return;
        }
        SpuModifyAuditPassEvent event = new SpuModifyAuditPassEvent(workTableId, spuId, LocalDateTime.now());
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    sendModifyEvent(event);
                }
            });
            return;
        }
        sendModifyEvent(event);
    }

    /**
     * 投递商品信息修改审核通过事件
     */
    private void sendModifyEvent(SpuModifyAuditPassEvent event) {
        try {
            MQUtil.send(MQ.Tag.GOODS_SPU_MODIFY_AUDIT_PASS, event);
            log.info("商品信息修改审核通过事件已投递 tag={} workTableId={} spuId={}",
                    MQ.Tag.GOODS_SPU_MODIFY_AUDIT_PASS, event.getWorkTableId(), event.getSpuId());
        } catch (Exception e) {
            log.error("商品信息修改审核通过事件投递失败, workTableId : {}, spuId : {}",
                    event.getWorkTableId(), event.getSpuId(), e);
        }
    }

    @Override
    public void refuse(Long workTableId, String reason) {
        spuWorkTableDomain.refuse(workTableId, reason);
    }
	
	/**
     * 按 operateTarget + operateType 分派执行 SPU 主数据变更
     *
     * @param workTable 工单审批数据
     * @param skuSalePrice 审核录入的 SKU 销售价, 结构 {tempId: salePrice}, 可空
     */
    private void execute(SpuWorkTableDTO workTable, Map<String, String> skuSalePrice) {
        SpuEnum.OperateTarget target = workTable.getOperateTarget();
        SpuEnum.OperateType type = workTable.getOperateType();
        SpuAuditDTO cmd = workTable.getSpuEditInfo();
        Long spuId = cmd.getId();
        boolean affectSale = false;
        switch (target) {
            case SPU_BASE -> {
                // 仅改主体信息, 置空 sku/规格/状态；保留 sale/param attribute (JSON 列由 MyBatis 选择性更新)
                cmd.setSkuList(null);
                cmd.setState(null);
                spuDomain.spuUpdate(TransferUtils.transfer(cmd, SpuDTO.class));
            }
            case SPU_STATE -> {
                CommonEnum.YesOrNo enable = SpuEnum.State.SALE == cmd.getState()
                        ? CommonEnum.YesOrNo.YES : CommonEnum.YesOrNo.NO;
                spuDomain.spuUp(enable, Collections.singletonList(spuId));
            }
            case SKU_BASE -> {
                // 先按 tempId 回填审核价, 再转 SpuDTO, 否则回填打在转换前的副本上丢价;
                // SkuAuditDTO -> SkuDTO 同名平移, 市场价/供货价/建议零售价原样下发
                applySalePrice(cmd.getSkuList(), skuSalePrice);
                affectSale = isSalePriceUp(spuId, cmd.getSkuList());
                SpuDTO spuDTO = new SpuDTO();
                spuDTO.setId(spuId);
                spuDTO.setSkuList(TransferUtils.transfers(cmd.getSkuList(), SkuDTO.class));
                spuDomain.spuUpdate(spuDTO);
            }
            case PARAM_ATTRIBUTE -> {
                SpuDTO spuDTO = new SpuDTO();
                spuDTO.setId(spuId);
                spuDTO.setSpuParamAttributeList(cmd.getSpuParamAttributeList());
                spuDomain.spuUpdate(spuDTO);
            }
            case SALE_ATTRIBUTE -> {
                SpuDTO spuDTO = new SpuDTO();
                spuDTO.setId(spuId);
                spuDTO.setSpuSaleAttributeList(cmd.getSpuSaleAttributeList());
                List<SkuDTO> skuList = TransferUtils.transfers(cmd.getSkuList(), SkuDTO.class);
                if (SpuEnum.OperateType.ADD.equals(type)) {
                    // 审核价只覆盖 salePrice; 市场价/供货价/建议零售价随 SkuDTO 同名平移
                    applySalePrice(cmd.getSkuList(), skuSalePrice);
                    affectSale = isSalePriceUp(spuId, cmd.getSkuList());
                    // 前端只传新增组合, 补入存量 SKU, 避免 updateSkuList 把未回传的旧 SKU 当删除
                    skuList = mergeExistingSkuForAttrAdd(spuId, skuList, cmd.getSpuSaleAttributeList());
                }
                spuDTO.setSkuList(skuList);
                spuDomain.spuUpdate(spuDTO);
            }
            default -> throw new BusinessException(BaseErrorCode.PARAM, "未支持的工单类型: operateTarget=" + target);
        }
        // 主数据变更后刷新铺货快照; 价格/SKU 变更才下架 SPU 与铺货。
        // SPU_STATE 由 spuUp 内部联动, PARAM_ATTRIBUTE 不影响销售属性, SPU_BASE 不改铺货状态
        if (SpuEnum.OperateTarget.SPU_BASE == target
                || SpuEnum.OperateTarget.SKU_BASE == target
                || SpuEnum.OperateTarget.SALE_ATTRIBUTE == target) {
            storeGoodsDomain.refreshSnapshot(spuId);
        }
        if (affectSale) {
            downSpu(spuId);
        }
    }

    /**
     * 判断本次审核是否上调了采购价
     *
     * <p>仅比较有主键的存量 SKU; 新增 SKU 没有旧价, 不计入上调。
     * 任一 SKU 新 salePrice 高于旧值即视为影响销售。</p>
     *
     * @param spuId   SPU 主键
     * @param skuList 审核后的 SKU 列表
     * @return true=采购价上涨
     */
    private boolean isSalePriceUp(Long spuId, List<SkuAuditDTO> skuList) {
        if (CollUtil.isEmpty(skuList)) {
            return false;
        }
        List<SkuAuditDTO> pricedSkus = skuList.stream()
                .filter(sku -> sku != null && sku.getId() != null && sku.getId() != 0
                        && sku.getSalePrice() != null)
                .toList();
        if (pricedSkus.isEmpty()) {
            return false;
        }
        SkuQuery query = new SkuQuery();
        query.setSpuId(spuId);
        List<SkuVO> oldSkuList = spuDomain.skuVOList(query);
        if (CollUtil.isEmpty(oldSkuList)) {
            return false;
        }
        Map<Long, Money> oldSalePriceMap = oldSkuList.stream()
                .filter(sku -> sku.getId() != null && sku.getSalePrice() != null)
                .collect(Collectors.toMap(SkuVO::getId, SkuVO::getSalePrice, (left, right) -> left));
        return pricedSkus.stream().anyMatch(sku -> {
            Money oldSalePrice = oldSalePriceMap.get(sku.getId());
            return oldSalePrice != null && sku.getSalePrice().greaterThan(oldSalePrice);
        });
    }

    /**
     * 下架 SPU 并联动铺货
     *
     * <p>在售商品走 spuUp 置平台下架并触发状态事件/铺货联动; 已下架商品只兜底铺货下架,
     * 避免 spuUp 对非 SALE 状态抛错或重复发状态事件。</p>
     *
     * @param spuId SPU 主键
     */
    private void downSpu(Long spuId) {
        SpuDTO spu = spuDomain.detail(spuId);
        if (spu != null && SpuEnum.State.SALE == spu.getState()) {
            spuDomain.spuUp(CommonEnum.YesOrNo.NO, Collections.singletonList(spuId));
            return;
        }
        distribution(spuId);
    }

    /**
     * 触发上下架铺货事件
     *
     * @param spuId SPU 主键
     */
    private void distribution(Long spuId) {
        storeGoodsDomain.upDownEvent(SpuEnum.State.PLATFORM_DOWN, Collections.singletonList(spuId));
    }

    /**
     * 规格新增时补入存量 SKU
     *
     * <p>仅新增规格值(属性名集合不变)时合并; 新增规格组走覆盖重建, 旧 SKU 由覆盖逻辑清理。
     * 前端规格新增只传新组合, 不补存量会被 updateSkuList 误判为删除。</p>
     *
     * @param spuId          SPU 主键
     * @param newSkuList     新增 SKU 列表
     * @param newAttributes  新增后的完整销售属性
     * @return 合并后的 SKU 列表
     */
    private List<SkuDTO> mergeExistingSkuForAttrAdd(Long spuId, List<SkuDTO> newSkuList,
                                                    List<SpuAttributeVO> newAttributes) {
        if (CollUtil.isEmpty(newSkuList) || CollUtil.isEmpty(newAttributes)) {
            return newSkuList;
        }
        SpuDTO current = spuDomain.detail(spuId);
        if (current == null || CollUtil.isEmpty(current.getSpuSaleAttributeList())) {
            return newSkuList;
        }
        Set<String> oldNames = current.getSpuSaleAttributeList().stream()
                .map(SpuAttributeVO::getName)
                .collect(Collectors.toSet());
        Set<String> newNames = newAttributes.stream()
                .map(SpuAttributeVO::getName)
                .collect(Collectors.toSet());
        if (!oldNames.equals(newNames)) {
            return newSkuList;
        }
        SkuQuery query = new SkuQuery();
        query.setSpuId(spuId);
        List<SkuDTO> merged = new ArrayList<>(TransferUtils.transfers(spuDomain.skuVOList(query), SkuDTO.class));
        merged.addAll(newSkuList);
        return merged;
    }

    /**
     * 按 tempId 回填审核时确定的销售价
     *
     * @param skuList 待回填的 SKU 列表, 就地改
     * @param salePrice 审核录入的价格, 结构 {tempId: salePrice}
     */
    private void applySalePrice(List<SkuAuditDTO> skuList, Map<String, String> salePrice) {
        if (CollUtil.isEmpty(skuList) || CollUtil.isEmpty(salePrice)) {
            return;
        }
        for (SkuAuditDTO sku : skuList) {
            if (sku == null) {
                continue;
            }
            // 前端审核价 Map 的 key 优先 SKU 主键, 新增 SKU 无主键才退 tempId/规格名
            String price = null;
            if (sku.getId() != null && sku.getId() != 0) {
                price = MapUtil.getStr(salePrice, String.valueOf(sku.getId()));
            }
            if (price == null && StrUtil.isNotBlank(sku.getTempId())) {
                price = MapUtil.getStr(salePrice, sku.getTempId());
            }
            if (price == null && StrUtil.isNotBlank(sku.getName())) {
                price = MapUtil.getStr(salePrice, sku.getName());
            }
            if (price != null) {
                sku.setSalePrice(Money.of(price));
            }
        }
    }
}
