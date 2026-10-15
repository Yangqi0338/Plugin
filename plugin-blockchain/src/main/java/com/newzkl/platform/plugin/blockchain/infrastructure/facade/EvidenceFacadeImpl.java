package com.newzkl.platform.plugin.blockchain.infrastructure.facade;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.blockchain.facade.EvidenceFacade;
import com.newzkl.platform.plugin.blockchain.facade.model.EvidenceRequest;
import com.newzkl.platform.plugin.blockchain.facade.model.EvidenceResult;
import com.newzkl.platform.plugin.blockchain.facade.model.EvidenceRpcQuery;
import com.newzkl.platform.plugin.blockchain.facade.model.EvidenceStatusVO;
import com.newzkl.platform.plugin.blockchain.facade.model.EvidenceVerifyRpcQuery;
import com.newzkl.platform.plugin.blockchain.infrastructure.client.EvidenceClient;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.plugin.blockchain.infrastructure.dao.BlockEvidenceDAO;
import com.newzkl.platform.plugin.blockchain.infrastructure.entity.BlockEvidenceDO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 知链存证对外契约实现 (provider)
 *
 * <p>对内容算 SHA-256 摘要, 经 {@link EvidenceClient} 提交存证介质(伪存证/真链),
 * 存证编号由雪花算法生成后落库, 与 domain 链路落同一列同规则</p>
 *
 * @author noah
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EvidenceFacadeImpl implements EvidenceFacade {

    /**
     * 存证编号前缀
     */
    private static final String EVIDENCE_NO_PREFIX = "CKC";

    private final EvidenceClient evidenceClient;
    private final BlockEvidenceDAO blockEvidenceDAO;

    @Override
    public EvidenceResult evidence(EvidenceRequest request) {
        EvidenceBizType bizType = parseBizType(request.getBizType());
        String contentHash = SecureUtil.sha256(StrUtil.nullToEmpty(request.getContent()));
        String chainTxHash = evidenceClient.submit(bizType, request.getBizNo(), contentHash, request.getSummary());
        String evidenceNo = generateEvidenceNo();
        BlockEvidenceDO entity = new BlockEvidenceDO();
        entity.setClientId(evidenceClient.clientId());
        entity.setBizType(bizType);
        entity.setBizNo(request.getBizNo());
        entity.setTenantId(request.getClientId());
        entity.setUserId(request.getUserId());
        entity.setContentHash(contentHash);
        entity.setSummary(request.getSummary());
        entity.setEvidenceNo(evidenceNo);
        entity.setChainTxHash(chainTxHash);
        entity.setEvidenceTime(LocalDateTime.now());
        blockEvidenceDAO.insert(entity);

        log.info("存证成功, bizType: {}, bizNo: {}, evidenceNo: {}", request.getBizType(), request.getBizNo(), evidenceNo);
        EvidenceResult result = new EvidenceResult();
        result.setEvidenceNo(evidenceNo);
        result.setContentHash(contentHash);
        result.setChainTxHash(chainTxHash);
        result.setSuccess(Boolean.TRUE);
        return result;
    }

    @Override
    public EvidenceStatusVO query(EvidenceRpcQuery query) {
        String evidenceNo = query.getEvidenceNo();
        BlockEvidenceDO entity = findByEvidenceNo(evidenceNo);
        if (entity == null) {
            return null;
        }
        EvidenceStatusVO vo = TransferUtils.transfer(entity, EvidenceStatusVO.class);
        return vo;
    }

    @Override
    public boolean verifyHash(EvidenceVerifyRpcQuery query) {
        String evidenceNo = query.getEvidenceNo();
        String contentHash = query.getContentHash();
        BlockEvidenceDO entity = findByEvidenceNo(evidenceNo);
        return entity != null && StrUtil.equals(entity.getContentHash(), contentHash);
    }

    /**
     * 解析请求中的存证业务类型
     *
     * @param bizType 业务类型枚举名
     * @return 对应枚举
     * @throws IllegalArgumentException 空白或未知枚举名时抛出 (外部契约非法, fail-fast)
     */
    private EvidenceBizType parseBizType(String bizType) {
        try {
            return EvidenceBizType.valueOf(StrUtil.trim(bizType));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("未知的存证业务类型 : " + bizType
                    + ", 合法取值见 EvidenceBizType 枚举名");
        }
    }

    /**
     * 按存证编号查存证记录
     *
     * @param evidenceNo 存证编号
     * @return 存证记录 (不存在返回 null)
     */
    private BlockEvidenceDO findByEvidenceNo(String evidenceNo) {
        return blockEvidenceDAO.selectOne(new LambdaQueryWrapper<BlockEvidenceDO>()
                .eq(BlockEvidenceDO::getEvidenceNo, evidenceNo)
                .last("limit 1"));
    }

    /**
     * 生成存证编号 {@code CKC-{yyyyMMdd}-{雪花ID36进制}}
     *
     * <p>日期段人可读; 序号段为雪花 ID 的 36 进制串(双射变换, 唯一性无损, 可反解回数字),
     * 较十进制 19 位缩至约 12 位, 与 domain 链路落同一列同规则</p>
     *
     * @return 存证编号
     */
    private String generateEvidenceNo() {
        return StrUtil.format("{}-{}-{}", EVIDENCE_NO_PREFIX,
                DateUtil.format(LocalDateTime.now(), "yyyyMMdd"),
                Long.toString(SnowflakeGenerator.getSnowflakeId(), Character.MAX_RADIX));
    }
}
