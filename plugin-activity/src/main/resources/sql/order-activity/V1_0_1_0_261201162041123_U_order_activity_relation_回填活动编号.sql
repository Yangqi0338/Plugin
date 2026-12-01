-- 关联表回填活动编号 (slug46 订单活动数据归属插件化)
-- 背景: 订单表 activity_no 列删除, 活动编号迁本表 (OrderActivityDO 新字段 activity_no,
--       AutoTable 启动自动建列); 存量关联行补冗余编号, 增量由支付事件绑定现查活动时落表。
-- 执行顺序: ① 应用启动 (AutoTable 自动加列) → ② Base 仓
--           order/V1_0_1_0_261201162041123_A_order_订单表移除活动扩展列.sql 回填 ext 列并对账
--           → ③ 本脚本回填 activity_no → ④ Base 删列语句执行。
-- 幂等: 按活动ID关联 cci_activity 取编号, 仅补空值, 可重复执行。
-- 回滚: UPDATE 清空 activity_no 即可 (冗余列, 无业务依赖)。

UPDATE `order_activity_relation` r
JOIN `cci_activity` a ON r.`activity_id` = a.`id`
SET r.`activity_no` = a.`activity_no`
WHERE r.`activity_no` IS NULL;
