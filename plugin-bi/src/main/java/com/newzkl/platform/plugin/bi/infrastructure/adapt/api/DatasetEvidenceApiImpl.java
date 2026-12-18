package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.State;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.query.EvidenceQuery;
import com.newzkl.platform.plugin.bi.domain.adapt.api.DatasetEvidenceApi;
import com.newzkl.platform.plugin.bi.model.dto.channel.DatasetEvidenceDTO;
import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 数据集存证明细分页出站端口实现
 *
 * <p>直查 plugin-blockchain 存证域分页 (EvidenceDomain.pageByQuery):
 * 只取上链成功记录, 数据集类型反查 bizType 圈定范围, 门店维度透传;
 * 账号隔离由存证域按登录身份换算链账户口径完成, 本实现不重复判权</p>
 */
@Component
@RequiredArgsConstructor
public class DatasetEvidenceApiImpl implements DatasetEvidenceApi {

    /**
     * 存证域服务 (blockchain 分页查询入口)
     */
    private final EvidenceDomain evidenceDomain;

    @Override
    public Page<DatasetEvidenceDTO> page(DatasetTypeEnum datasetType, Long storeId, long pageNum, long pageSize) {
        EvidenceQuery query = new EvidenceQuery();
        query.setPageNo((int) pageNum);
        query.setPageSize((int) pageSize);
        List<BizType> bizTypes = DatasetTypeEnum.bizTypesOf(datasetType);
        // datasetType 缺省查全部 6 类收录类型; 空集合不拼条件会把未收录类型也带出, 显式圈定
        query.setBizTypeList(CollUtil.isEmpty(bizTypes) ? allIncludedBizTypes() : bizTypes);
        query.setEvidenceState(State.SUCCESS);
        query.setStoreId(storeId);
        IPage<BlockEvidenceDTO> source = evidenceDomain.pageByQuery(query);
        Page<DatasetEvidenceDTO> page = new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        page.setRecords(transfer(source.getRecords()));
        return page;
    }

    @Override
    public Long latestBlockHeight() {
        return evidenceDomain.latestBlockHeight();
    }

    /**
     * 全部收录业务类型兜底 (6 类数据集收录的 bizType 并集)
     *
     * @return 业务类型列表
     */
    private List<BizType> allIncludedBizTypes() {
        return List.of(BizType.MEMBER_REGISTER, BizType.MEMBER_UPDATE,
                BizType.GOODS_AUDIT, BizType.GOODS_MODIFY, BizType.GOODS_DISTRIBUTION,
                BizType.ORDER_PAY, BizType.ORDER_RECEIVE,
                BizType.LOGISTICS_DELIVERY, BizType.LOGISTICS_SIGNED, BizType.ORDER_SETTLE,
                BizType.BEHAVIOR_DATASET);
    }

    /**
     * 存证 DTO 转 BI 防腐 DTO (只搬运明细行展示要素)
     *
     * @param records 存证记录列表
     * @return 存证明细 DTO 列表
     */
    private List<DatasetEvidenceDTO> transfer(List<BlockEvidenceDTO> records) {
        if (CollUtil.isEmpty(records)) {
            return List.of();
        }
        return records.stream().map(record -> {
            DatasetEvidenceDTO dto = new DatasetEvidenceDTO();
            dto.setId(record.getId());
            dto.setBizType(record.getBizType());
            dto.setBizTypeDesc(record.getBizTypeDesc());
            dto.setBizNo(record.getBizNo());
            dto.setBizGroupNo(record.getBizGroupNo());
            dto.setSubject(record.getSubject());
            dto.setBizTime(record.getBizTime());
            dto.setEvidenceTime(record.getEvidenceTime());
            dto.setEvidenceNo(record.getEvidenceNo());
            dto.setSummary(record.getSummary());
            dto.setStoreId(record.getStoreId());
            return dto;
        }).toList();
    }
}
