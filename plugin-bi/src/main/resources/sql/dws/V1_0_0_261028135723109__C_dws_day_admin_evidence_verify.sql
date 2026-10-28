CREATE TABLE `dws_day_admin_evidence_verify` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `biz_date` date NOT NULL COMMENT '业务日期',
  `verify_channel` int NULL COMMENT '核验渠道码(1消费者扫码 2供应商核验 3API接口调用 4监管/审计通道)',
  `verify_result` int NULL COMMENT '核验结果码(1通过 2异常拦截)',
  `verify_count` int NULL COMMENT '核验次数',
  `client` varchar(64) NULL COMMENT '统计所属端[admin平台端,partner服务商端,channel渠道商端,supplier供应商端,mmt_channel脉脉通渠道商端,user用户端]',
  `user_id` bigint NULL COMMENT '用户ID(如果统计到用户粒度)',
  `event_type` varchar(64) NULL COMMENT '事件类型(枚举)',
  `event_time` datetime NULL COMMENT '事件时间',
  `fact_id` bigint NULL COMMENT '事实单据主键(明细追溯)(取该事件对应的一笔业务事实主键(订单/售后单/结算单/工单/SPU/账号等),
渠道分润取来源结算单据标识, 供货售出取订单主键、供货退款取售后单主键;
早期消息缺失字段时为 null, 告警但继续写入, 不影响聚合口径;
与 eventId(幂等键)语义不同)',
  `event_id` varchar(255) NULL COMMENT '事件ID(幂等键)(唯一索引)',
  PRIMARY KEY (`id`),
  INDEX `auto_idx_biz_date`(`biz_date`),
  INDEX `auto_idx_user_id`(`user_id`) COMMENT '用户ID(如果统计到用户粒度)',
  UNIQUE INDEX `auto_idx_event_id`(`event_id`) COMMENT '事件ID(幂等键)'
) COMMENT = '核验查询统计日宽表';
