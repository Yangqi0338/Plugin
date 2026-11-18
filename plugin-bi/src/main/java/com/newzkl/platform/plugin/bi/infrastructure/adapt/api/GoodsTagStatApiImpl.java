package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.goods.facade.GoodsTagFacade;
import com.newzkl.platform.base.biz.goods.facade.model.GoodsTagMaintainItem;
import com.newzkl.platform.base.biz.goods.facade.model.GoodsTagMaintainRpcCommand;
import com.newzkl.platform.base.biz.goods.facade.model.GoodsTagPersistedRpcQuery;
import com.newzkl.platform.base.biz.goods.facade.model.SpuTagCodeVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.plugin.bi.domain.adapt.api.GoodsTagStatApi;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@link GoodsTagStatApi} 出站实现
 */
@Component
public class GoodsTagStatApiImpl implements GoodsTagStatApi {

    @RpcReference
    private GoodsTagFacade goodsTagFacade;

    @Override
    public List<SpuTagCodeVO> persisted(List<String> tagCodes) {
        GoodsTagPersistedRpcQuery query = new GoodsTagPersistedRpcQuery();
        query.setTagCodes(tagCodes);
        return goodsTagFacade.persisted(query);
    }

    @Override
    public void maintain(List<GoodsTagMaintainItem> items) {
        GoodsTagMaintainRpcCommand command = new GoodsTagMaintainRpcCommand();
        command.setItems(items);
        goodsTagFacade.maintain(command);
    }
}
