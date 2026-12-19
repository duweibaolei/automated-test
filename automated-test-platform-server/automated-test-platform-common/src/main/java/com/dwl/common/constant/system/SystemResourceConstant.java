package com.dwl.common.constant.system;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 系统管理资源名称常量
 * <p>
 * 统一维护动作路由、资源注册表与审计对象类型使用的资源编码。
 *
 * @Author ByDWL
 */
public final class SystemResourceConstant {

    /**
     * 用户资源
     */
    public static final String USER = "user";
    /**
     * 角色资源
     */
    public static final String ROLE = "role";
    /**
     * 权限资源
     */
    public static final String PERMISSION = "permission";
    /**
     * 字典资源
     */
    public static final String DICT = "dict";
    /**
     * 环境资源
     */
    public static final String ENVIRONMENT = "environment";
    /**
     * 环境变量资源
     */
    public static final String ENV_VARIABLE = "envVariable";
    /**
     * Git 仓库资源
     */
    public static final String GIT_REPOSITORY = "gitRepository";
    /**
     * 审计日志资源
     */
    public static final String AUDIT_LOG = "auditLog";

    private SystemResourceConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}
