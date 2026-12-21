package com.dwl.common.enums.system.permission;

import com.dwl.common.constant.system.PermissionConstant;
import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 权限编码枚举
 * <p>
 * 统一维护测试与系统管理各权限点的编码及业务含义，方法级鉴权表达式仍由权限常量提供编译期常量。
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = """
        权限编码枚举
        
        统一维护测试与系统管理各权限点的编码及业务含义，方法级鉴权表达式仍由权限常量提供编译期常量。
        """)
public enum PermissionCode implements CodedEnum {

    /**
     * 测试用例读取权限
     */
    CASE_READ(PermissionConstant.CASE_READ, "测试用例读取权限"),
    /**
     * 测试用例写入权限
     */
    CASE_WRITE(PermissionConstant.CASE_WRITE, "测试用例写入权限"),
    /**
     * 测试任务读取权限
     */
    TASK_READ(PermissionConstant.TASK_READ, "测试任务读取权限"),
    /**
     * 测试任务写入权限
     */
    TASK_WRITE(PermissionConstant.TASK_WRITE, "测试任务写入权限"),
    /**
     * 质量报告读取权限
     */
    REPORT_READ(PermissionConstant.REPORT_READ, "质量报告读取权限"),
    /**
     * 质量报告写入权限
     */
    REPORT_WRITE(PermissionConstant.REPORT_WRITE, "质量报告写入权限"),
    /**
     * 变更分析读取权限
     */
    ANALYSIS_READ(PermissionConstant.ANALYSIS_READ, "变更分析读取权限"),
    /**
     * 变更分析写入权限
     */
    ANALYSIS_WRITE(PermissionConstant.ANALYSIS_WRITE, "变更分析写入权限"),
    /**
     * Agent 读取权限
     */
    AGENT_READ(PermissionConstant.AGENT_READ, "Agent 读取权限"),
    /**
     * Agent 写入权限
     */
    AGENT_WRITE(PermissionConstant.AGENT_WRITE, "Agent 写入权限"),
    /**
     * 会话读取权限
     */
    CONVERSATION_READ(PermissionConstant.CONVERSATION_READ, "会话读取权限"),
    /**
     * 会话详情权限
     */
    CONVERSATION_DETAIL(PermissionConstant.CONVERSATION_DETAIL, "会话详情权限"),
    /**
     * Agent 记忆读取权限
     */
    MEMORY_READ(PermissionConstant.MEMORY_READ, "Agent 记忆读取权限"),
    /**
     * 知识库读取权限
     */
    KNOWLEDGE_READ(PermissionConstant.KNOWLEDGE_READ, "知识库读取权限"),
    /**
     * 知识库写入权限
     */
    KNOWLEDGE_WRITE(PermissionConstant.KNOWLEDGE_WRITE, "知识库写入权限"),
    /**
     * 知识检索权限
     */
    KNOWLEDGE_SEARCH(PermissionConstant.KNOWLEDGE_SEARCH, "知识检索权限"),
    /**
     * 用户读取权限
     */
    SYSTEM_USER_READ(PermissionConstant.SYSTEM_USER_READ, "用户读取权限"),
    /**
     * 用户写入权限
     */
    SYSTEM_USER_WRITE(PermissionConstant.SYSTEM_USER_WRITE, "用户写入权限"),
    /**
     * 角色读取权限
     */
    SYSTEM_ROLE_READ(PermissionConstant.SYSTEM_ROLE_READ, "角色读取权限"),
    /**
     * 角色写入权限
     */
    SYSTEM_ROLE_WRITE(PermissionConstant.SYSTEM_ROLE_WRITE, "角色写入权限"),
    /**
     * 权限读取权限
     */
    SYSTEM_PERMISSION_READ(PermissionConstant.SYSTEM_PERMISSION_READ, "权限读取权限"),
    /**
     * 权限写入权限
     */
    SYSTEM_PERMISSION_WRITE(PermissionConstant.SYSTEM_PERMISSION_WRITE, "权限写入权限"),
    /**
     * 字典读取权限
     */
    SYSTEM_DICT_READ(PermissionConstant.SYSTEM_DICT_READ, "字典读取权限"),
    /**
     * 字典写入权限
     */
    SYSTEM_DICT_WRITE(PermissionConstant.SYSTEM_DICT_WRITE, "字典写入权限"),
    /**
     * 环境读取权限
     */
    SYSTEM_ENV_READ(PermissionConstant.SYSTEM_ENV_READ, "环境读取权限"),
    /**
     * 环境写入权限
     */
    SYSTEM_ENV_WRITE(PermissionConstant.SYSTEM_ENV_WRITE, "环境写入权限"),
    /**
     * Git 仓库读取权限
     */
    SYSTEM_REPO_READ(PermissionConstant.SYSTEM_REPO_READ, "Git 仓库读取权限"),
    /**
     * Git 仓库写入权限
     */
    SYSTEM_REPO_WRITE(PermissionConstant.SYSTEM_REPO_WRITE, "Git 仓库写入权限"),
    /**
     * 审计日志读取权限
     */
    SYSTEM_AUDIT_READ(PermissionConstant.SYSTEM_AUDIT_READ, "审计日志读取权限");

    /**
     * 权限编码
     */
    @Schema(description = "权限编码")
    private final String code;

    /**
     * 权限描述
     */
    @Schema(description = "权限描述")
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 权限编码
     * @return 匹配的枚举，未找到则为 null
     */
    public static PermissionCode fromCode(String code) {
        return CodedEnum.fromCode(PermissionCode.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 权限编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(PermissionCode.class, code);
    }
}