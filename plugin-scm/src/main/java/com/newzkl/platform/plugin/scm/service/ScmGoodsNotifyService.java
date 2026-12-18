package com.newzkl.platform.plugin.scm.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.service.ThirdPartyGoodsDomain;
import com.newzkl.platform.base.biz.goods.domain.spi.ThirdPartyGoodsRecordProcessor;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.base.common.ddd.facade.ThirdPartyGoodsResult;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PalletGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.plugin.openapi.platform.model.SpuPageReq;
import com.newzkl.platform.plugin.scm.gateway.PlatformGateway;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum.LE_TAI;

/**
 * SCM 商品通知处理服务
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ScmGoodsNotifyService {

    private final SpuRepository spuRepository;
    private final ThirdPartyGoodsRecordProcessor goodsProcessor;
    private final ThirdPartyGoodsDomain goodsDomain;
    private final PlatformGateway platformGateway;

    /**
     * 三类事件没有统一版本号，按原始 SPU ID 串行重读当前货盘，不直接应用通知中的历史状态。
     *
     * @param outSpuId P 侧原始商品 ID
     * @param body P 侧通知报文
     * @return 未选品或处理完成时返回 true
     */
    @DistributedLock(key = "'scm:goods:notify:' + #outSpuId", leaseTime = -1)
    public boolean handleOne(String outSpuId, String body) {
        Long localSpuId = spuRepository.spuId(SpuEnum.ChannelType.OUT, outSpuId, LE_TAI);
        if (localSpuId == null) {
            return true;
        }
        ThirdPartyGoodsResult result;
        try {
            result = goodsProcessor.sync(LE_TAI, outSpuId, body);
        } catch (BusinessException exception) {
            if (exception.equalsCode(SpuErrorCode.THIRD_PARTY_DATA_UNAVAILABLE)) {
                return confirmedUnavailable(outSpuId) && down(outSpuId, localSpuId);
            }
            if (exception.equalsCode(SpuErrorCode.THIRD_PARTY_GOODS_DELETED)
                    || exception.equalsCode(SpuErrorCode.THIRD_PARTY_GOODS_OFF_SHELF)) {
                return down(outSpuId, localSpuId);
            }
            throw exception;
        }
        if (result == null || !outSpuId.equals(result.getOutSpuId())) {
            return false;
        }
        SpuDTO refreshed = spuRepository.detail(localSpuId);
        return refreshed != null && (refreshed.getOutState() != PalletGoodsEnum.OutState.OFF_SHELF
                || down(outSpuId, localSpuId));
    }

    // 详情为空也可能是超时或快照不完整。只有同一授权范围的精确查询成功且确实无记录，才能判定不可售。
    private boolean confirmedUnavailable(String outSpuId) {
        SpuPageReq request = new SpuPageReq();
        request.setSpuIdList(List.of(Long.valueOf(outSpuId)));
        Page<ApiSpuDetailVO> page = platformGateway.getSupplierSpuPage(request);
        if (page == null || page.getRecords() == null || !page.getRecords().isEmpty() || page.getTotal() != 0) {
            log.warn("[ScmGoodsNotify] 无法确认商品不可售，等待重试 outSpuId={}", outSpuId);
            return false;
        }
        return true;
    }

    private boolean down(String outSpuId, Long localSpuId) {
        Long downId = goodsDomain.syncSpuOutState(outSpuId, PalletGoodsEnum.OutState.OFF_SHELF, LE_TAI);
        return localSpuId.equals(downId);
    }
}
