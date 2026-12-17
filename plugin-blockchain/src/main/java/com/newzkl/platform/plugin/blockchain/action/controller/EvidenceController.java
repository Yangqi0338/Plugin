package com.newzkl.platform.plugin.blockchain.action.controller;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.blockchain.domain.CertificateDomain;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.CertificateDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.EvidenceVerifyDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.EvidenceVerifyLogDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.CertificateType;
import com.newzkl.platform.plugin.blockchain.model.query.CertificateQuery;
import com.newzkl.platform.plugin.blockchain.model.query.EvidenceQuery;
import com.newzkl.platform.plugin.blockchain.model.res.CertificateRes;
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
 * <p>存证记录查询 + 重试/核验等运营接口 + 证书办理与审核 (cert/ 前缀区分)。
 *
 * @author noah
 */
@RestController
@RequestMapping("/blockchain/evidence")
@RequiredArgsConstructor
public class EvidenceController {

    private final EvidenceDomain evidenceDomain;

    private final CertificateDomain certificateDomain;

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
     *
     * <p>双口径入参, id 与编号至少传一: 传 id 按记录主键查, 未传 id 按编号查
     * (存证编号/证书编号单字段自适应); 登录 + 归属校验, 仅可核验自己链账户的记录</p>
     */
    @PostMapping("/verify")
    public PlatformResult<EvidenceVerifyDTO> verify(@RequestParam(required = false) Long id,
                                                    @RequestParam(required = false) String no) {
        if (id == null && StrUtil.isBlank(no)) {
            throw new BusinessException(BaseErrorCode.PARAM, "id 与编号至少传一");
        }
        return PlatformResult.success(id == null ? evidenceDomain.verifyByNo(no) : evidenceDomain.verify(id));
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

    // ===== 数字权益证书 (cert/ 前缀) =====

    /**
     * 解析证书类型入参 (码值非法直接拒绝)
     */
    private CertificateType certType(Integer code) {
        CertificateType certType = CertificateType.getByCode(code);
        if (certType == null) {
            throw new BusinessException(BaseErrorCode.PARAM, "证书类型非法");
        }
        return certType;
    }

    /**
     * 办理证书 (免填表, 上链信息取门店开通信息快照; 同类型审核中/已签发拒绝重复办理)
     */
    @PostMapping("/cert/submit")
    public PlatformResult<Void> certSubmit(@RequestParam Integer certType) {
        certificateDomain.submit(certType(certType));
        return PlatformResult.success();
    }

    /**
     * 我的证书列表 (按登录渠道商, 两种证书类型各一条共两条; 展示状态后端算好 displayState)
     */
    @PostMapping("/cert/myList")
    public PlatformResult<List<CertificateRes>> certMyList() {
        return PlatformResult.success(certificateDomain.myList());
    }

    /**
     * 证书分页 (管理后台; 非平台侧圈定登录人数据)
     */
    @PostMapping("/cert/pageQuery")
    public PlatformResult<IPage<CertificateDTO>> certPageQuery(@RequestBody CertificateQuery query) {
        return PlatformResult.success(certificateDomain.page(query));
    }

    /**
     * 审核通过 (同事务投递 certificate:issued 事件触发证书类型上链)
     */
    @PostMapping("/cert/pass")
    public PlatformResult<Void> certPass(@RequestParam Long id) {
        certificateDomain.pass(id);
        return PlatformResult.success();
    }

    /**
     * 审核驳回 (记驳回原因, 渠道商可重新办理)
     */
    @PostMapping("/cert/refuse")
    public PlatformResult<Void> certRefuse(@RequestParam Long id, @RequestParam String reason) {
        certificateDomain.refuse(id, reason);
        return PlatformResult.success();
    }
}
