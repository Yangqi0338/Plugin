package com.newzkl.platform.plugin.blockchain.action.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.facade.EvidenceFacade;
import com.newzkl.platform.plugin.blockchain.facade.model.EvidenceRequest;
import com.newzkl.platform.plugin.blockchain.facade.model.EvidenceResult;
import com.newzkl.platform.plugin.blockchain.facade.model.EvidenceRpcQuery;
import com.newzkl.platform.plugin.blockchain.facade.model.EvidenceStatusVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.query.EvidenceQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 知链存证控制器
 *
 * <p>存证 + 基础查询, 走大接口模式。证书/核验流水后续阶段补</p>
 *
 * @author noah
 */
@RestController
@RequestMapping("/blockchain/evidence")
@RequiredArgsConstructor
public class EvidenceController {

    @RpcReference
    private EvidenceFacade evidenceFacade;

    private final EvidenceDomain evidenceDomain;

    /**
     * 存证
     *
     * @param request 存证请求
     * @return 存证结果 (含存证编号)
     */
    @PostMapping("/save")
    public PlatformResult<EvidenceResult> save(@RequestBody EvidenceRequest request) {
        return PlatformResult.success(evidenceFacade.evidence(request));
    }

    /**
     * 按存证编号查询存证状态
     *
     * @param query 查询条件 (取 evidenceNo)
     * @return 存证状态视图
     */
    @PostMapping("/detail")
    public PlatformResult<EvidenceStatusVO> detail(@RequestBody EvidenceQuery query) {
        return PlatformResult.success(evidenceFacade.query(EvidenceRpcQuery.of(query.getEvidenceNo())));
    }

    /**
     * 存证记录分页查询
     *
     * @param query 查询条件
     * @return 存证记录分页
     */
    @PostMapping("/jsonPageQuery")
    public PlatformResult<IPage<BlockEvidenceDTO>> jsonPageQuery(@RequestBody EvidenceQuery query) {
        return PlatformResult.success(evidenceDomain.pageByQuery(query));
    }
}
