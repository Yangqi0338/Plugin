package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.DeliverVO;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 物流签收上链节点
 *
 * <p>定时任务扫物流已签收发货单投递的事件触发, 一包裹一条存证 (bizNo = 运单号)。
 * 归属信息按负载 outOrderNo 回查交易单取得</p>
 *
 * @author noah
 */
@Slf4j
@Component
public class LogisticsSignedNodeHandler extends AbstractEvidenceNodeHandler {
    /**
     * 订单查询服务
     */
    private final QueryService orderQueryService;

    public LogisticsSignedNodeHandler(QueryService orderQueryService) {
        super(BizType.LOGISTICS_SIGNED, "expressNo");
        this.orderQueryService = orderQueryService;
    }

    @Override
    protected List<BlockEvidenceDTO> assemble(String bizNo, JSONObject payload) {
        String outOrderNo = payload.getStr("outOrderNo");
        if (StrUtil.isBlank(outOrderNo)) {
            log.warn("负载缺 outOrderNo, 不产生存证记录, event : {}, expressNo : {}", bizType().getEvent(),bizNo);
            return List.of();
        }
        OrderQuery query = new OrderQuery();
        query.setOutOrderNo(outOrderNo);
        Page<OrderRes> page = orderQueryService.orderAggVOList(query);
        OrderRes order = page == null || CollUtil.isEmpty(page.getRecords()) ? null : page.getRecords().get(0);
        if (order == null) {
            log.warn("业务单据查询为空, 不产生存证记录, event : {}, outOrderNo : {}", bizType().getEvent(),outOrderNo);
            return List.of();
        }
        String summary = StrUtil.format("交易单 {} 包裹 {} 已签收", order.getOrderNo(), bizNo);
        String subject = buildSubject(order, bizNo);
        // 业务发生时间: 负载 signedAt (签收时点), 缺失不落 (物流签收时间不在交易单上)
        LocalDateTime bizTime = payload.getLocalDateTime("signedAt", null);
        List<BlockEvidenceDTO> records = new ArrayList<>();
        for (PurseEnum.User role : bizType().getChainRoles()) {
            Long accountId = accountIdOf(order, role);
            if (accountId == null) {
                log.info("角色归属缺失, 跳过该角色存证, event : {}, role : {}, expressNo : {}", bizType().getEvent(),role, bizNo);
                continue;
            }
            BlockEvidenceDTO record = newRecord(role, accountId, summary);
            record.setBizGroupNo(order.getOrderNo());
            // 门店维度进存证, 上链成功事件透传 BI 做门店级统计
            record.setStoreId(order.getStoreId());
            record.setSubject(subject);
            record.setBizTime(bizTime);
            records.add(record);
        }
        return records;
    }

    /**
     * 构建展示主体快照 (履约结构化字段, 组装时点定格, 供前端自解析)
     *
     * @param order     交易单
     * @param expressNo 运单号 (bizNo 同源)
     * @return 快照 JSON: orderNo/expressNo/supplierId/expressCompanyName; 订单号缺失返回 null
     */
    private String buildSubject(OrderRes order, String expressNo) {
        if (StrUtil.isBlank(order.getOrderNo())) {
            return null;
        }
        JSONObject subject = new JSONObject();
        subject.set("orderNo", order.getOrderNo());
        subject.set("orderTime", order.getOrderTime() == null ? null : order.getOrderTime().toString());
        if (StrUtil.isNotBlank(expressNo)) {
            subject.set("expressNo", expressNo);
        }
        if (order.getSupplierId() != null) {
            subject.set("supplierId", order.getSupplierId());
        }
        DeliverVO deliver = DeliverSubjectSupport.findDeliver(order, expressNo);
        if (deliver != null) {
            subject.set("expressCompanyName", deliver.getExpressCompanyName());
        }
        return subject.toString();
    }

    /**
     * 角色归属定位: 供应商/渠道商/客户按交易单各归属字段 (缺归属返回 null 由 assemble 跳过)
     */
    private Long accountIdOf(OrderRes order, PurseEnum.User role) {
        return switch (role) {
            case SUPPLIER -> order.getSupplierId();
            case CHANNEL, MMT_CHANNEL -> order.getChannelId();
            case MEMBER -> order.getMemberId();
        };
    }
}
