package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.newzkl.platform.base.biz.account.application.service.UserQueryService;
import com.newzkl.platform.base.biz.account.model.vo.MemberVO;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 用户行为数据上链节点 (行为数据集, 免费存证)
 *
 * <p>C 端行为事件 (商品浏览/短视频有效播放等) 经行为上报链路投递, 负载自包含
 * memberId/behaviorType/objectId; 归属渠道商由会员档案反查 (channelId);
 * bizNo=eventId (发送侧按 行为类型+会员+对象+时间 生成, 重发幂等)</p>
 *
 * @author noah
 */
@Slf4j
@Component
public class BehaviorDatasetNodeHandler extends AbstractEvidenceNodeHandler {

    /**
     * 会员查询服务 (归属渠道商反查)
     */
    private final UserQueryService userQueryService;

    public BehaviorDatasetNodeHandler(UserQueryService userQueryService) {
        super(BizType.BEHAVIOR_DATASET, "eventId");
        this.userQueryService = userQueryService;
    }

    @Override
    protected List<BlockEvidenceDTO> assemble(String bizNo, JSONObject payload) {
        Long memberId = payload.getLong("memberId");
        if (memberId == null) {
            log.warn("行为存证负载缺会员标识, 跳过, event : {}", bizType().getEvent());
            return List.of();
        }
        MemberVO member = userQueryService.memberVO(memberId);
        if (member == null || member.getChannelId() == null) {
            log.warn("会员查询为空或无渠道归属, 不产生存证记录, event : {}, memberId : {}", bizType().getEvent(), memberId);
            return List.of();
        }
        String behaviorType = payload.getStr("behaviorType", "");
        String summary = StrUtil.format("用户行为「{}」", behaviorType);
        LocalDateTime bizTime = payload.getLocalDateTime("occurredAt", LocalDateTime.now());
        List<BlockEvidenceDTO> records = new ArrayList<>();
        for (PurseEnum.User role : bizType().getChainRoles()) {
            // 行为数据归属渠道商 (会员所属渠道), 其余角色跳过
            if (role != PurseEnum.User.CHANNEL) {
                continue;
            }
            BlockEvidenceDTO record = newRecord(role, member.getChannelId(), summary);
            record.setBizGroupNo(String.valueOf(memberId));
            record.setSubject(buildSubject(memberId, payload));
            record.setBizTime(bizTime);
            records.add(record);
        }
        return records;
    }

    /**
     * 构建展示主体快照 (行为事件字段, 负载自包含)
     *
     * @param memberId 行为会员
     * @param payload  事件负载
     * @return 快照 JSON: memberId/behaviorType/objectType/objectId/behaviorTime/watchDuration/sessionId, 空字段不落
     */
    private String buildSubject(Long memberId, JSONObject payload) {
        JSONObject subject = new JSONObject();
        subject.set("memberId", memberId);
        subject.set("behaviorType", payload.getStr("behaviorType"));
        subject.set("objectType", payload.getStr("objectType"));
        subject.set("objectId", payload.getStr("objectId"));
        subject.set("behaviorTime", payload.getLocalDateTime("occurredAt", null) == null
                ? null : payload.getLocalDateTime("occurredAt", null).toString());
        subject.set("watchDuration", payload.getInt("watchDuration"));
        subject.set("sessionId", payload.getStr("sessionId"));
        return subject.toString();
    }
}
