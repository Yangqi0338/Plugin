package com.newzkl.platform.plugin.blockchain.model.enums;

/**
 * 存证状态
 *
 * <p>生命周期: WAIT(待上链) → SUCCESS(链上已存证, 待后置) → DONE(后置完成终态);
 * 上链重试超限置 FAIL, 后置重试超限置 POST_FAIL, 两者均为人工介入终态</p>
 *
 * @author noah
 */
public enum EvidenceStateEnum {

    /**
     * 待上链(发送侧已落记录, 等待定时任务提交)
     */
    WAIT("WAIT"),

    /**
     * 链上存证成功(已回填存证编号, 待节点后置处理; 伪存证阶段 chainTxHash 仍为 null)
     */
    SUCCESS("SUCCESS"),

    /**
     * 后置处理完成(存证全流程终态)
     */
    DONE("DONE"),

    /**
     * 存证失败(上链重试超阈值, 人工介入)
     */
    FAIL("FAIL"),

    /**
     * 后置处理失败(重试超阈值, 链上存证已生效, 仅后置未完成, 人工介入)
     */
    POST_FAIL("POST_FAIL");

    /**
     * 状态码(落库值)
     */
    private final String code;

    EvidenceStateEnum(String code) {
        this.code = code;
    }

    /**
     * 取状态码
     *
     * @return 状态码(落库值)
     */
    public String getCode() {
        return code;
    }
}
