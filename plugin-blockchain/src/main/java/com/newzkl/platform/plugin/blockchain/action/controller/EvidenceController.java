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
import com.newzkl.platform.plugin.blockchain.model.res.CertificateStatusRes;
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
 * <p>存证记录查询 + 重试/核验等运营接口 + 证书办理与审核 (store/cert/ 前缀区分, 证书为门店侧接口)。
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
     * 手动重新上链
     */
    @PostMapping("/retry")
    public PlatformResult<Void> retry(@RequestParam Long id) {
        evidenceDomain.manualRetry(id);
        return PlatformResult.success();
    }

    /**
     * 链上核验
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
     * 最近上链成功记录
     */
    @PostMapping("/recentChained")
    public PlatformResult<List<BlockEvidenceDTO>> recentChained() {
        return PlatformResult.success(evidenceDomain.listRecentChained());
    }

    /**
     * 核验历史记录
     */
    @PostMapping("/verifyHistory")
    public PlatformResult<List<EvidenceVerifyLogDTO>> verifyHistory() {
        return PlatformResult.success(evidenceDomain.listRecentVerifyLogs());
    }

    /**
     * 按聚合编号查存证节点
     */
    @PostMapping("/groupEvidence")
    public PlatformResult<List<BlockEvidenceDTO>> groupEvidence(@RequestParam String bizGroupNo) {
        return PlatformResult.success(evidenceDomain.listByGroupNo(bizGroupNo, PurseEnum.User.SUPPLIER.getCode()));
    }

    // ===== 门店数字权益证书 (store/cert/ 前缀) =====

    /**
     * 解析证书类型入参
     */
    private CertificateType certType(Integer code) {
        CertificateType certType = CertificateType.getByCode(code);
        if (certType == null) {
            throw new BusinessException(BaseErrorCode.PARAM, "证书类型非法");
        }
        return certType;
    }

    /**
     * 证书办理进度状态 (三步依赖: 开通数字门店 → 数字门店持有权证书 → 数据资源持有权证书)
     *
     * @return 三个布尔状态, 前端按 false 项定位当前步骤
     */
    @PostMapping("/store/cert/status")
    public PlatformResult<CertificateStatusRes> certStatus() {
        return PlatformResult.success(certificateDomain.status());
    }

    /**
     * 办理证书
     */
    @PostMapping("/store/cert/submit")
    public PlatformResult<Void> certSubmit(@RequestParam Integer certType) {
        certificateDomain.submit(certType(certType));
        return PlatformResult.success();
    }

    /**
     * 我的证书列表
     */
    @PostMapping("/store/cert/myList")
    public PlatformResult<List<CertificateRes>> certMyList() {
        return PlatformResult.success(certificateDomain.myList());
    }

    /**
     * 证书分页
     */
    @PostMapping("/store/cert/pageQuery")
    public PlatformResult<IPage<CertificateDTO>> certPageQuery(@RequestBody CertificateQuery query) {
        return PlatformResult.success(certificateDomain.page(query));
    }

    /**
     * 审核通过
     */
    @PostMapping("/store/cert/pass")
    public PlatformResult<Void> certPass(@RequestParam Long id) {
        certificateDomain.pass(id);
        return PlatformResult.success();
    }

    /**
     * 审核驳回
     */
    @PostMapping("/store/cert/refuse")
    public PlatformResult<Void> certRefuse(@RequestParam Long id, @RequestParam String reason) {
        certificateDomain.refuse(id, reason);
        return PlatformResult.success();
    }
}
