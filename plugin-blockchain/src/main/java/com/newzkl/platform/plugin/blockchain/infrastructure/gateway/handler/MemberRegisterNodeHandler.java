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
 * 门店新增会员上链节点 (会员数据集, 免费存证)
 *
 * <p>事件负载自包含 memberId/eventId, 组装时回查会员档案取归属渠道商与展示快照;
 * bizNo=eventId (发送侧生成, 重发幂等)</p>
 *
 * @author noah
 */
@Slf4j
@Component
public class MemberRegisterNodeHandler extends AbstractEvidenceNodeHandler {

    /**
     * 会员查询服务 (跨域经 application 层, 与商品节点查 GoodsQueryService 同构)
     */
    private final UserQueryService userQueryService;

    public MemberRegisterNodeHandler(UserQueryService userQueryService) {
        super(BizType.MEMBER_REGISTER, "eventId");
        this.userQueryService = userQueryService;
    }

    @Override
    protected List<BlockEvidenceDTO> assemble(String bizNo, JSONObject payload) {
        Long memberId = payload.getLong("memberId");
        if (memberId == null) {
            log.warn("会员存证负载缺会员标识, 跳过, event : {}", bizType().getEvent());
            return List.of();
        }
        MemberVO member = userQueryService.memberVO(memberId);
        if (member == null) {
            log.warn("会员查询为空, 不产生存证记录, event : {}, memberId : {}", bizType().getEvent(), memberId);
            return List.of();
        }
        String summary = StrUtil.format("门店新增会员「{}」", StrUtil.blankToDefault(member.getName(), String.valueOf(memberId)));
        LocalDateTime bizTime = payload.getLocalDateTime("occurredAt", LocalDateTime.now());
        List<BlockEvidenceDTO> records = new ArrayList<>();
        for (PurseEnum.User role : bizType().getChainRoles()) {
            // 会员数据归属渠道商, channelId 缺失 (会员无渠道归属) 跳过该角色
            if (role != PurseEnum.User.CHANNEL || member.getChannelId() == null) {
                continue;
            }
            BlockEvidenceDTO record = newRecord(role, member.getChannelId(), summary);
            record.setBizGroupNo(String.valueOf(memberId));
            record.setSubject(buildSubject(member));
            record.setBizTime(bizTime);
            records.add(record);
        }
        return records;
    }

    /**
     * 构建展示主体快照 (会员档案字段, 组装时点定格)
     *
     * @param member 会员
     * @return 快照 JSON: memberId/name/nickname/head/memberNo/gender/birthday/residence/channelId, 空字段不落
     */
    private String buildSubject(MemberVO member) {
        JSONObject subject = new JSONObject();
        subject.set("memberId", member.getId());
        subject.set("name", member.getName());
        subject.set("nickname", member.getNickname());
        subject.set("head", member.getHead());
        subject.set("memberNo", member.getMemberNo());
        subject.set("gender", member.getGender() == null ? null : member.getGender().name());
        subject.set("birthday", member.getBirthday() == null ? null : member.getBirthday().toString());
        subject.set("residence", member.getResidence());
        subject.set("channelId", member.getChannelId());
        return subject.toString();
    }
}
