CREATE TABLE `block_evidence_verify_log` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `evidence_id` bigint NULL COMMENT '存证记录id (block_evidence.id)',
  `evidence_no` varchar(64) NOT NULL COMMENT '存证编号 (一条存证一行, 重复核验刷新核验时间)',
  `biz_type` tinyint NULL COMMENT '存证业务类型码 (1 商品审核通过/2 订单支付成功/3 物流发货/4 供应商注册/5 渠道商注册/7 渠道商分润结算/8 证书签发)',
  `account_id` bigint NULL COMMENT '客户id (链账户口径, 登录人数据圈定)',
  `account_type` tinyint NULL COMMENT '客户类型 (链账户口径 0会员 1供应商 2渠道商 3快快通渠道商)',
  `verify_time` datetime NULL COMMENT '最近核验时间',
  PRIMARY KEY (`id`),
  INDEX `auto_idx_block_evidence_verify_log_account_id`(`account_id`) COMMENT '客户id',
  UNIQUE INDEX `uk_block_evidence_verify_log_evidence_no`(`evidence_no`) COMMENT '存证编号唯一'
) COMMENT = '存证核验历史记录';
