package com.newzkl.platform.plugin.audit.action.cmd;

import com.newzkl.platform.base.biz.account.model.vo.CompanyInfoVO;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code SupplierAuditSubmitCommand} 入参校验测试
 *
 * <p>纯 JUnit 5 + Bean Validation, 不启动 Spring 容器。校验器口径与
 * {@code @Validated @RequestBody} 入口一致, 用于锁定「企业资质必填」契约。</p>
 *
 * @author KC
 */
@DisplayName("供应商审核提交命令校验")
class SupplierAuditSubmitCommandValidationTest {

    private static ValidatorFactory validatorFactory;

    private static Validator validator;

    /**
     * 构造默认校验器
     */
    @BeforeAll
    static void setUp() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    /**
     * 释放校验器
     */
    @AfterAll
    static void tearDown() {
        validatorFactory.close();
    }

    /**
     * 企业资质为空时应命中 @NotNull
     */
    @Test
    @DisplayName("companyInfo 为空: 校验不通过")
    void companyInfoNull() {
        Set<ConstraintViolation<SupplierAuditSubmitCommand>> violations =
                validator.validate(new SupplierAuditSubmitCommand(null));

        assertEquals(1, violations.size());
        assertEquals("企业资质信息不能为空", violations.iterator().next().getMessage());
    }

    /**
     * 携带企业资质时不应有校验错误
     */
    @Test
    @DisplayName("companyInfo 非空: 校验通过")
    void companyInfoPresent() {
        CompanyInfoVO companyInfo = new CompanyInfoVO();
        companyInfo.setCompanyName("杭州测试科技有限公司");

        Set<ConstraintViolation<SupplierAuditSubmitCommand>> violations =
                validator.validate(new SupplierAuditSubmitCommand(companyInfo));

        assertTrue(violations.isEmpty());
    }
}
