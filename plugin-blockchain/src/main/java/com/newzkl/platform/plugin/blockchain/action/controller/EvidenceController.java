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
import com.newzkl.platform.plugin.blockchain.model.dto.EvidenceVerifyDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.EvidenceVerifyLogDTO;
import com.newzkl.platform.plugin.blockchain.model.query.EvidenceQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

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

    /**
     * 手动重新上链 (上链失败 → 上链成功, 同步)
     *
     * <p>一次请求内完成 扣费(按 fee_cent) → 上链 → 回填 SUCCESS; 扣费与回填同事务,
     * 提交失败整体回滚冲销扣款; 余额不足/提交失败抛业务异常并留 FAIL,
     * 前端可引导充值或再次重试</p>
     *
     * @param id 存证记录 id
     * @return 空出参 (成功后前端刷新列表)
     */
    @PostMapping("/retry")
    public PlatformResult<Void> retry(@RequestParam Long id) {
        evidenceDomain.manualRetry(id);
        return PlatformResult.success();
    }

    /**
     * 链上核验 (已上链 → 已核验, 同步)
     *
     * <p>回查链上交易 hash 与本地回执比对, 一致推进已核验终态并返回核验结果;
     * 已核验记录重复核验 = 查询语义, 直接返回核验结果不回查链;
     * 链上未查到/hash 不一致抛业务异常并保持已上链</p>
     *
     * @param evidenceNo 存证编号
     * @return 核验结果 (核验结果卡片字段)
     */
    @PostMapping("/verify")
    public PlatformResult<EvidenceVerifyDTO> verify(@RequestParam String evidenceNo) {
        return PlatformResult.success(evidenceDomain.verify(evidenceNo));
    }

    /**
     * 最近上链成功记录 (当前登录人, 含已核验, 按上链时间倒序取前 10 条)
     *
     * @return 存证记录列表 (核验页快捷试例, 前端取存证编号)
     */
    @PostMapping("/recentChained")
    public PlatformResult<List<BlockEvidenceDTO>> recentChained() {
        return PlatformResult.success(evidenceDomain.listRecentChained());
    }

    /**
     * 核验历史记录 (当前登录人, 按核验时间倒序取前 10 条, 一条存证一条)
     *
     * @return 核验历史列表 (核验页历史记录快捷入口, 前端取存证编号)
     */
    @PostMapping("/verifyHistory")
    public PlatformResult<List<EvidenceVerifyLogDTO>> verifyHistory() {
        return PlatformResult.success(evidenceDomain.listRecentVerifyLogs());
    }
}
