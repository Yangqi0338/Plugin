package com.newzkl.platform.plugin.activity.infrastructure.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.store.facade.model.ChannelSelectedSpuRpcQuery;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.plugin.activity.domain.adapt.api.CciStoreGoodsApi;
import com.newzkl.platform.plugin.activity.model.dto.CciChannelGoodsDTO;
import com.newzkl.platform.plugin.activity.model.query.CciChannelGoodsQuery;
import org.springframework.stereotype.Component;

/**
 * {@link CciStoreGoodsApi} 的 RPC 适配器
 *
 * <p>自 biz-market StoreGoodsApiImpl 拆分迁入, 调用口径不变</p>
 *
 * @author noah
 */
@Component("cciStoreGoodsApi")
public class CciStoreGoodsApiImpl implements CciStoreGoodsApi {

    @RpcReference
    private StoreGoodsFacade storeGoodsFacade;

    @Override
    public Page<CciChannelGoodsDTO> pageChannelSelectedSpu(CciChannelGoodsQuery query) {
        ChannelSelectedSpuRpcQuery rpcQuery = TransferUtils.transfer(query, ChannelSelectedSpuRpcQuery::new);
        Page<StoreGoodsDetailRpcVO> page = storeGoodsFacade.pageChannelSelectedSpu(rpcQuery);
        return TransferUtils.transferPage(page, CciChannelGoodsDTO.class);
    }

    @Override
    public Page<StoreGoodsDetailRpcVO> pageChannelSpuDetail(CciChannelGoodsQuery query) {
        ChannelSelectedSpuRpcQuery rpcQuery = TransferUtils.transfer(query, ChannelSelectedSpuRpcQuery::new);
        return storeGoodsFacade.pageChannelSelectedSpu(rpcQuery);
    }
}
