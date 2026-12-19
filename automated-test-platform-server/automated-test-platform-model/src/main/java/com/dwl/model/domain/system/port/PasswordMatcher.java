package com.dwl.model.domain.system.port;


import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 密码匹配器
 * <p>
 * 领域层密码校验端口，判断原始密码与已加密密码是否一致，
 * 具体加密算法由基础设施层实现，当前为 BCrypt，领域层不依赖任何加密框架。
 *
 * @Author ByDWL
 */
@Schema(description = """
        密码匹配器
        
        领域层密码校验端口，判断原始密码与已加密密码是否一致，
        具体加密算法由基础设施层实现，当前为 BCrypt，领域层不依赖任何加密框架。
        """)
@FunctionalInterface
public interface PasswordMatcher {

    /**
     * 校验密码是否匹配
     *
     * @param rawPassword     原始密码
     * @param encodedPassword 已加密密码
     * @return 匹配返回 true
     */
    boolean matches(String rawPassword, String encodedPassword);
}
