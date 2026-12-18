package com.newzkl.platform.plugin.bi.domain.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.bi.model.dto.channel.DatasetEvidenceDTO;
import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;

/**
 * 数据集存证明细分页出站端口
 *
 * <p>数据记录行事实在 plugin-blockchain 存证表 (block_evidence), 由基础设施层直查其存证域分页;
 * 数据归属按存证域登录身份圈定 (渠道商登录只见本账号存证)</p>
 */
public interface DatasetEvidenceApi {

    /**
     * 分页查数据集存证明细 (按存证时间倒序)
     *
     * @param datasetType 数据集类型 (null 查全部 6 类数据集收录的业务类型)
     * @param storeId     门店 id (可空, 空不按门店过滤)
     * @param pageNum     页码 (从 1 开始)
     * @param pageSize    页大小
     * @return 存证明细分页
     */
    Page<DatasetEvidenceDTO> page(DatasetTypeEnum datasetType, Long storeId, long pageNum, long pageSize);

    /**
     * 当前区块高度 (上链成功记录 block_height 最大值)
     *
     * @return 最新区块高度, 无成功存证返回 null
     */
    Long latestBlockHeight();
}
