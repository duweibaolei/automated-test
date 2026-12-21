package com.dwl.common.enums.system.resource;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 系统管理资源类型枚举
 * <p>
 * 统一维护系统管理动作路由、资源注册表与审计对象类型使用的资源编码。
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = """
        系统管理资源类型枚举
        
        统一维护系统管理动作路由、资源注册表与审计对象类型使用的资源编码。
        """)
public enum SystemResourceType implements CodedEnum {

    /**
     * 用户资源
     */
    USER("user", "用户资源"),
    /**
     * 角色资源
     */
    ROLE("role", "角色资源"),
    /**
     * 权限资源
     */
    PERMISSION("permission", "权限资源"),
    /**
     * 字典资源
     */
    DICT("dict", "字典资源"),
    /**
     * 环境资源
     */
    ENVIRONMENT("environment", "环境资源"),
    /**
     * 环境变量资源
     */
    ENV_VARIABLE("envVariable", "环境变量资源"),
    /**
     * Git 仓库资源
     */
    GIT_REPOSITORY("gitRepository", "Git 仓库资源"),
    /**
     * 审计日志资源
     */
    AUDIT_LOG("auditLog", "审计日志资源");

    /**
     * 资源编码
     */
    @Schema(description = "资源编码")
    private final String code;

    /**
     * 资源描述
     */
    @Schema(description = "资源描述")
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 资源编码
     * @return 匹配的枚举，未找到则为 null
     */
    public static SystemResourceType fromCode(String code) {
        return CodedEnum.fromCode(SystemResourceType.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 资源编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(SystemResourceType.class, code);
    }
}