/**
 * 预警类站内信入口（WARNING，预留）
 *
 * <p>预警 = 阈值类状态，例如采购金余额不足、商品席位将用尽。检测逻辑需要写代码（每种预警的取数口径不同），
 * 阈值走配置。计划结构：
 * <ul>
 *     <li>{@code WarningDetector} SPI：{@code code()} 标识预警种类，{@code detect(accountId, identity)} 经对应 facade
 *     取数（如 finance 采购金余额、席位用量）并与阈值比较，返回是否触发及摘要</li>
 *     <li>触发方式：XXL-Job 周期扫描，或订阅业务变化事件（余额变动、席位扣减）后对单账号复检，后者更及时</li>
 *     <li>去重：按 (预警种类, accountId, identity) 维护「触发 → 恢复」状态，冷却期内不重复发送，恢复后再次触发才发</li>
 *     <li>落库复用 {@code NotificationDomain}：类别 {@code WARNING}，范围 {@code ACCOUNT}</li>
 * </ul>
 * 本期不实现</p>
 *
 * @author KC
 */
package com.newzkl.platform.plugin.notification.application.warning;
