package com.newzkl.platform.plugin.blockchain.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import lombok.Getter;

/**
 * 存证状态
 *
 * <p>生命周期: WAIT(待上链) → SUCCESS(链上已存证且业务表冗余已写, 终态);
 * 处理失败 → 重试计数, 超限置 FAIL(人工介入终态), 未超限保持 WAIT 下轮重试;
 * 多实例并发由分布式锁(bizType:bizNo)防护, 处理中 JVM 中断的记录停在 WAIT
 * 由下轮任务经链上预查短路重做</p>
 *
 * @author noah
 */
@Getter
public enum EvidenceStateEnum {

    /**
     * 待上链(发送侧已落记录, 等待定时任务提交)
     */
    WAIT(1),

    /**
     * 链上存证成功且节点后置(业务表冗余)已同事务落库, 存证全流程终态
     */
    SUCCESS(2),

    /**
     * 存证失败(重试超阈值, 人工介入终态)
     */
    FAIL(3);

    /**
     * 状态码(落库值)
     *
     * @ext @EnumValue 指定落库存数值码, 而非枚举名
     * -- GETTER --
     *  取状态码
     *
     * @return 状态码(落库值)

     */
    @EnumValue
    private final Integer code;

    EvidenceStateEnum(Integer code) {
        this.code = code;
    }
}
