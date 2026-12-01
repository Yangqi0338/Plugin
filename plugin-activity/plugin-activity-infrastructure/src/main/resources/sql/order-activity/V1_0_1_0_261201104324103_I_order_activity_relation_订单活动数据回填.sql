-- 订单活动关联表存量数据回填 (任务 45 plans/03 Task 5)
-- 背景: 原订单表上的活动快照列 (settle_node/refund_limit_list/cci_pay_amount) 迁出至 order_activity_relation,
--       订单表只留 order_category + activity_id 两扩展字段; 本脚本把存量活动订单的快照数据搬入关联表。
-- 执行顺序: ① 本脚本回填 → ② 跑下方【对账】语句核对 → ③ 对账一致后才可执行
--           Base 仓 order/V1_0_1_0_261201104324103_A_order_订单表移除活动列.sql 删列。
--           回填窗口内活动流量口径: 启动冒烟后应立即执行本脚本并完成对账, 再开放/验证活动流量;
--           窗口内存量单的节点分佣事件会被跳过 (关联缺失→迟发), 回填后恢复正常。
-- 幂等: INSERT IGNORE + 按源订单 id 集合对账, 可重复执行; 发布后新活动订单 (应用侧同事务已写关联行)
--       与本脚本冲突时自动跳过, 不影响存量缺口补齐。
-- 回滚: 关联表为增量新表, 回填后如需回滚直接清空本表即可 (TRUNCATE TABLE `order_activity_relation`);
--       删列脚本执行前旧列数据仍在, 删列后回滚需从备份恢复 (见删列脚本头部说明)。
-- id 说明: 主键复用 order_id (一行一订单, 天然唯一且可追溯); 应用侧后续插入走雪花 ID
--          (时间位单调递增, 与存量订单 ID 冲突概率可忽略)。

-- ① 回填 (仅活动订单: activity_id 非空; 已存在的关联行跳过)
INSERT IGNORE INTO `order_activity_relation` (`id`, `order_id`, `activity_id`, `settle_node`, `refund_limit_list`, `cci_pay_amount`, `del_flag`)
SELECT `id`, `id`, `activity_id`, `settle_node`, `refund_limit_list`, IFNULL(`cci_pay_amount`, 0), 0
FROM `order`
WHERE `activity_id` IS NOT NULL;

-- ② 顺带回填订单类型标记 (AutoTable 建列后存量活动单该列为 NULL, 补齐为 ACTIVITY)
UPDATE `order` SET `order_category` = 1 WHERE `activity_id` IS NOT NULL AND `order_category` IS NULL;

-- ③ 对账: backfill_count 应等于 source_count (按源活动订单 id 集合比对, 新写入行不计入差异);
--    不等则停下排查, 禁止继续删列
SELECT
    (SELECT COUNT(*) FROM `order` WHERE `activity_id` IS NOT NULL)                              AS source_count,
    (SELECT COUNT(*) FROM `order_activity_relation` r
      JOIN `order` o ON r.`order_id` = o.`id`
     WHERE o.`activity_id` IS NOT NULL)                                                         AS backfill_count;
