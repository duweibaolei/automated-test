package com.dwl.common.seed;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 初始化管理员密码测试
 * 校验 V8__initialization_data.sql 中 sys_user 种子数据的 BCrypt 密文
 * 与文档声明的初始密码 admin123 一致
 *
 * @author ByDWL
 */
class InitialAdminPasswordTest {

    /**
     * 与 V8__initialization_data.sql 中 sys_user.password 保持一致的种子密文
     */
    private static final String SEEDED_PASSWORD_HASH =
            "$2a$10$zOKn4Xt11p3JQQ8.P9v9kOVX3wxo1klki7eEE469qgXCo11XioPd.";

    @Test
    @DisplayName("初始管理员密文与 admin123 匹配")
    void seededPasswordShouldMatchAdmin123() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        assertTrue(encoder.matches("admin123", SEEDED_PASSWORD_HASH));
        assertFalse(encoder.matches("admin", SEEDED_PASSWORD_HASH));
    }
}
