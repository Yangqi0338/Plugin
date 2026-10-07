package com.newzkl.platform.plugin.blockchain.infrastructure.client.ckc;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.plugin.blockchain.infrastructure.client.EvidenceClient;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 中国知链(CKC)存证客户端
 *
 * <p>{@code blockchain.evidence.chain.provider=ckc} 时激活, 替代伪存证实现;
 * 按业务类型路由平台接口: 证书类 {@code CERTIFICATE_ISSUE} 走 {@code /api/cert/create},
 * 其余走 {@code /api/order_hash/create}, 返回 {@code chain_id} 落 block_evidence.chain_tx_hash。
 * 提交失败抛异常, 由定时任务 {@code markFail} 重试链路兜底, 本类零重试逻辑;
 * 预查按业务类型路由查询接口, 查询失败不阻断提交(介质侧唯一编号幂等兜底)</p>
 *
 * @author noah
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "blockchain.evidence.chain", name = "provider", havingValue = "ckc")
public class CkcChainClient implements EvidenceClient {

    /**
     * 客户端标识
     */
    private static final String CLIENT_ID = "ckc";

    private final CkcChainApi ckcChainApi;

    @Override
    public String clientId() {
        return CLIENT_ID;
    }

    /**
     * 提交内容摘要至 CKC 平台上链 (按业务类型路由接口)
     *
     * <p>order_hash 通道业务字段与平台 API 对齐(snake_case): order_no=evidenceNo 审计锚点,
     * hash=内容摘要, meta=扩展信息 JSON(可空); meta 不放事件原文, 只放追溯定位字段
     * (平台建议敏感场景只交摘要)</p>
     */
    @Override
    public String submit(EvidenceBizType bizType, String evidenceNo, String contentHash, String meta) {
        if (bizType == EvidenceBizType.CERTIFICATE_ISSUE) {
            return submitCert(evidenceNo, contentHash);
        }
        return submitOrderHash(evidenceNo, contentHash, meta);
    }

    /**
     * 按存证编号预查链上交易 hash (按业务类型路由查询接口)
     *
     * <p>查询异常或非 200 响应均按"链上不存在"处理返回 empty, 不阻断提交路径;
     * 重复上链由介质侧唯一编号幂等兜底。证书类查询键为 cert_id(取 evidenceNo),
     * 字段名以联调文档为准</p>
     */
    @Override
    public Optional<String> queryChainTxHash(EvidenceBizType bizType, String evidenceNo) {
        Map<String, String> bizParams = new LinkedHashMap<>();
        if (bizType == EvidenceBizType.CERTIFICATE_ISSUE) {
            bizParams.put("cert_id", evidenceNo);
        } else {
            bizParams.put("order_no", evidenceNo);
        }
        CKCResponse<CKCChainData> response = bizType == EvidenceBizType.CERTIFICATE_ISSUE
                ? ckcChainApi.queryCert(bizParams)
                : ckcChainApi.queryOrderHash(bizParams);
        if (response == null || response.getCode() == null || response.getCode() != 200) {
            String msg = response == null ? "null response" : "code=" + response.getCode() + ", msg=" + response.getMsg();
            log.warn("CKC 预查未命中或失败, 按链上不存在继续提交, evidenceNo : {}, {}", evidenceNo, msg);
            return Optional.empty();
        }
        return Optional.ofNullable(response.getData() == null ? null : response.getData().getChainId());
    }

    /**
     * 通用摘要上链 (/api/order_hash/create)
     *
     * @param evidenceNo  存证编号 (链侧唯一编号)
     * @param contentHash 内容摘要 hash
     * @param meta        扩展信息 JSON (可空)
     * @return 链上交易 hash
     */
    private String submitOrderHash(String evidenceNo, String contentHash, String meta) {
        Map<String, String> bizParams = new LinkedHashMap<>();
        bizParams.put("order_no", evidenceNo);
        bizParams.put("hash", contentHash);
        if (StrUtil.isNotEmpty(meta)) {
            bizParams.put("meta", meta);
        }
        CKCResponse<CKCChainData> response = ckcChainApi.createOrderHash(bizParams);
        return checkSubmit(response, evidenceNo);
    }

    /**
     * 证书类上链 (/api/cert/create)
     *
     * <p>公开文档字段为参考, title 暂取业务类型描述, cert_id 暂取 evidenceNo;
     * user_id/scene 等归属字段待证书业务负载契约定稿与联调后补充</p>
     *
     * @param evidenceNo  存证编号 (暂作 cert_id 链侧幂等键)
     * @param contentHash 内容摘要 hash
     * @return 链上交易 hash
     */
    private String submitCert(String evidenceNo, String contentHash) {
        Map<String, String> bizParams = new LinkedHashMap<>();
        bizParams.put("cert_id", evidenceNo);
        bizParams.put("title", EvidenceBizType.CERTIFICATE_ISSUE.getDesc());
        bizParams.put("hash", contentHash);
        CKCResponse<CKCChainData> response = ckcChainApi.createCert(bizParams);
        return checkSubmit(response, evidenceNo);
    }

    /**
     * 校验提交响应并取链上记录编号
     *
     * @param response   平台响应
     * @param evidenceNo 存证编号 (日志定位)
     * @return 链上交易 hash
     */
    private String checkSubmit(CKCResponse<CKCChainData> response, String evidenceNo) {
        if (response == null || response.getCode() == null || response.getCode() != 200) {
            String msg = response == null ? "null response" : "code=" + response.getCode() + ", msg=" + response.getMsg();
            log.error("CKC 上链失败, evidenceNo : {}, {}", evidenceNo, msg);
            throw new IllegalStateException("CKC 上链失败: " + msg);
        }
        String chainId = response.getData() == null ? null : response.getData().getChainId();
        log.info("CKC 上链成功, evidenceNo : {}, chainId : {}", evidenceNo, chainId);
        return chainId;
    }
}
