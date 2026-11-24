ALTER TABLE
  `dynamic` MODIFY COLUMN `event_type` bigint NOT NULL COMMENT '动态类型(1xx 上链场景, 2xx 核验场景, 3xx AI 场景预留)[101商品上链-商品名,102商品上链-SPU,103商品上链-单日,111订单支付凭证,112订单支付存证,120物流发货,121物流签收,122确认收货,123订单结算,124全链路完成,130区块高度,201凭证核验,202商品核验,203订单核验,210批量核验,301AI生图-供应商营销图,302AI生图-场景图,303AI生图-SPU主图优化,304AI生视频-供应商推广视频,305AI生视频-SPU讲解视频,306AI生视频-带货视频批次,307AI标题-SPU标题方案,308AI标题-单日,309AI任务汇总-单日]',
  MODIFY COLUMN `display_no` varchar(64) NULL COMMENT '展示码(存源串原文, 查询侧按类型规则打码渲染, 统计类型无展示码可空)',
ADD
  COLUMN `duration_seconds` int NULL COMMENT '视频时长(秒)(仅 AI 带货视频批次使用, 其他类型为空)' AFTER `metric_value`;
