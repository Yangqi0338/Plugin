package com.newzkl.platform.plugin.blockchain.action.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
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
 * <p>存证记录查询 + 重试/核验等运营接口。直连存证/状态查询 (/save, /detail) 暂缓,
 * 走 facade 的 RPC 链路保留待用</p>
 *
 * @author noah
 */
@RestController
@RequestMapping("/blockchain/evidence")
@RequiredArgsConstructor
public class EvidenceController {

    private final EvidenceDomain evidenceDomain;

    /**
     *  区块连上链列表查询
     */
    @PostMapping("/pageQuery")
    public PlatformResult<IPage<BlockEvidenceDTO>> pageQuery(@RequestBody EvidenceQuery query) {
        return PlatformResult.success(evidenceDomain.pageByQuery(query));
    }

    /**
     * 手动重新上链 (上链失败 → 上链成功, 同步; 扣次与回填同事务, 失败整体回滚留 FAIL)
     */
    @PostMapping("/retry")
    public PlatformResult<Void> retry(@RequestParam Long id) {
        evidenceDomain.manualRetry(id);
        return PlatformResult.success();
    }

    /**
     * 链上核验 (已上链 → 已核验, 同步; 回查链上 hash 与本地回执比对, 已核验重复核验 = 查询语义直出)
     */
    @PostMapping("/verify")
    public PlatformResult<EvidenceVerifyDTO> verify(@RequestParam Long id) {
        return PlatformResult.success(evidenceDomain.verify(id));
    }

    /**
     * 最近上链成功记录 (平台查全量, 非平台圈定登录人; 核验页快捷试例, 前端取存证编号)
     */
    @PostMapping("/recentChained")
    public PlatformResult<List<BlockEvidenceDTO>> recentChained() {
        return PlatformResult.success(evidenceDomain.listRecentChained());
    }

    /**
     * 核验历史记录 (平台查全量, 非平台圈定登录人, 一条存证一条; 前端取存证编号)
     */
    @PostMapping("/verifyHistory")
    public PlatformResult<List<EvidenceVerifyLogDTO>> verifyHistory() {
        return PlatformResult.success(evidenceDomain.listRecentVerifyLogs());
    }

    /**
     * 按聚合编号查存证节点 (全状态含待上链, 业务发生时间正序; 聚合详情页节点时间线,
     * 节点名前端按 bizType 字典映射, 核验走 /verify)
     *
     * <p>归属先固定供应商口径, 放开其他链账户角色时再补 accountType 入参</p>
     */
    @PostMapping("/groupEvidence")
    public PlatformResult<List<BlockEvidenceDTO>> groupEvidence(@RequestParam String bizGroupNo) {
        return PlatformResult.success(evidenceDomain.listByGroupNo(bizGroupNo, PurseEnum.User.SUPPLIER.getCode()));
    }
}
