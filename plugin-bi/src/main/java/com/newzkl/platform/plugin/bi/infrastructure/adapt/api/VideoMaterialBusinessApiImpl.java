package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.facade.MaterialFacade;
import com.newzkl.platform.base.biz.content.facade.model.MaterialBusinessItemRpcVO;
import com.newzkl.platform.base.biz.content.facade.model.MaterialBusinessPageRpcQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.plugin.bi.domain.adapt.api.VideoMaterialBusinessApi;
import org.springframework.stereotype.Component;

/**
 * 视频素材业务数据出站适配器
 */
@Component
public class VideoMaterialBusinessApiImpl implements VideoMaterialBusinessApi {

    @RpcReference
    private MaterialFacade materialFacade;

    @Override
    public Page<MaterialBusinessItemRpcVO> businessPage(MaterialBusinessPageRpcQuery query) {
        return materialFacade.businessPage(query);
    }
}
