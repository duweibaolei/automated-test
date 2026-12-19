package com.dwl.common.constant.system;

import io.swagger.v3.oas.annotations.media.Schema;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 权限常量
 * <p>
 * 统一维护权限编码与方法级鉴权表达式，避免注解和编程式校验分别维护同一权限点。
 *
 * @Author ByDWL
 */
@Schema(description = """
        权限常量
        
        统一维护权限编码与方法级鉴权表达式，避免注解和编程式校验分别维护同一权限点。
        """)
public final class PermissionConstant {

    /**
     * 测试用例读取权限
     */
    public static final String CASE_READ = "test:case:read";
    /**
     * 测试用例写入权限
     */
    public static final String CASE_WRITE = "test:case:write";
    /**
     * 测试任务读取权限
     */
    public static final String TASK_READ = "test:task:read";
    /**
     * 测试任务写入权限
     */
    public static final String TASK_WRITE = "test:task:write";
    /**
     * 质量报告读取权限
     */
    public static final String REPORT_READ = "test:report:read";
    /**
     * 质量报告写入权限
     */
    public static final String REPORT_WRITE = "test:report:write";
    /**
     * 变更分析读取权限
     */
    public static final String ANALYSIS_READ = "test:analysis:read";
    /**
     * 变更分析写入权限
     */
    public static final String ANALYSIS_WRITE = "test:analysis:write";
    /**
     * Agent 读取权限
     */
    public static final String AGENT_READ = "test:agent:read";
    /**
     * Agent 写入权限
     */
    public static final String AGENT_WRITE = "test:agent:write";
    /**
     * 会话读取权限
     */
    public static final String CONVERSATION_READ = "test:conversation:read";
    /**
     * 会话详情权限
     */
    public static final String CONVERSATION_DETAIL = "test:conversation:detail";
    /**
     * Agent 记忆读取权限
     */
    public static final String MEMORY_READ = "test:memory:read";
    /**
     * 知识库读取权限
     */
    public static final String KNOWLEDGE_READ = "test:knowledge:read";
    /**
     * 知识库写入权限
     */
    public static final String KNOWLEDGE_WRITE = "test:knowledge:write";
    /**
     * 知识检索权限
     */
    public static final String KNOWLEDGE_SEARCH = "test:knowledge:search";
    /**
     * 用户读取权限
     */
    public static final String SYSTEM_USER_READ = "system:user:read";
    /**
     * 用户写入权限
     */
    public static final String SYSTEM_USER_WRITE = "system:user:write";
    /**
     * 角色读取权限
     */
    public static final String SYSTEM_ROLE_READ = "system:role:read";
    /**
     * 角色写入权限
     */
    public static final String SYSTEM_ROLE_WRITE = "system:role:write";
    /**
     * 权限读取权限
     */
    public static final String SYSTEM_PERMISSION_READ = "system:permission:read";
    /**
     * 权限写入权限
     */
    public static final String SYSTEM_PERMISSION_WRITE = "system:permission:write";
    /**
     * 字典读取权限
     */
    public static final String SYSTEM_DICT_READ = "system:dict:read";
    /**
     * 字典写入权限
     */
    public static final String SYSTEM_DICT_WRITE = "system:dict:write";
    /**
     * 环境读取权限
     */
    public static final String SYSTEM_ENV_READ = "system:env:read";
    /**
     * 环境写入权限
     */
    public static final String SYSTEM_ENV_WRITE = "system:env:write";
    /**
     * Git 仓库读取权限
     */
    public static final String SYSTEM_REPO_READ = "system:repo:read";
    /**
     * Git 仓库写入权限
     */
    public static final String SYSTEM_REPO_WRITE = "system:repo:write";
    /**
     * 审计日志读取权限
     */
    public static final String SYSTEM_AUDIT_READ = "system:audit:read";

    /**
     * 鉴权表达式前缀
     */
    private static final String AUTHORITY_PREFIX = "hasAuthority('";
    /**
     * 鉴权表达式后缀
     */
    private static final String AUTHORITY_SUFFIX = "')";

    /**
     * 测试用例读取鉴权表达式
     */
    public static final String HAS_CASE_READ = AUTHORITY_PREFIX + CASE_READ + AUTHORITY_SUFFIX;
    /**
     * 测试用例写入鉴权表达式
     */
    public static final String HAS_CASE_WRITE = AUTHORITY_PREFIX + CASE_WRITE + AUTHORITY_SUFFIX;
    /**
     * 测试任务读取鉴权表达式
     */
    public static final String HAS_TASK_READ = AUTHORITY_PREFIX + TASK_READ + AUTHORITY_SUFFIX;
    /**
     * 测试任务写入鉴权表达式
     */
    public static final String HAS_TASK_WRITE = AUTHORITY_PREFIX + TASK_WRITE + AUTHORITY_SUFFIX;
    /**
     * 质量报告读取鉴权表达式
     */
    public static final String HAS_REPORT_READ = AUTHORITY_PREFIX + REPORT_READ + AUTHORITY_SUFFIX;
    /**
     * 质量报告写入鉴权表达式
     */
    public static final String HAS_REPORT_WRITE = AUTHORITY_PREFIX + REPORT_WRITE + AUTHORITY_SUFFIX;
    /**
     * 变更分析读取鉴权表达式
     */
    public static final String HAS_ANALYSIS_READ = AUTHORITY_PREFIX + ANALYSIS_READ + AUTHORITY_SUFFIX;
    /**
     * 变更分析写入鉴权表达式
     */
    public static final String HAS_ANALYSIS_WRITE = AUTHORITY_PREFIX + ANALYSIS_WRITE + AUTHORITY_SUFFIX;
    /**
     * Agent 读取鉴权表达式
     */
    public static final String HAS_AGENT_READ = AUTHORITY_PREFIX + AGENT_READ + AUTHORITY_SUFFIX;
    /**
     * Agent 写入鉴权表达式
     */
    public static final String HAS_AGENT_WRITE = AUTHORITY_PREFIX + AGENT_WRITE + AUTHORITY_SUFFIX;
    /**
     * 会话读取鉴权表达式
     */
    public static final String HAS_CONVERSATION_READ = AUTHORITY_PREFIX + CONVERSATION_READ + AUTHORITY_SUFFIX;
    /**
     * 会话详情鉴权表达式
     */
    public static final String HAS_CONVERSATION_DETAIL = AUTHORITY_PREFIX + CONVERSATION_DETAIL + AUTHORITY_SUFFIX;
    /**
     * Agent 记忆读取鉴权表达式
     */
    public static final String HAS_MEMORY_READ = AUTHORITY_PREFIX + MEMORY_READ + AUTHORITY_SUFFIX;
    /**
     * 知识库读取鉴权表达式
     */
    public static final String HAS_KNOWLEDGE_READ = AUTHORITY_PREFIX + KNOWLEDGE_READ + AUTHORITY_SUFFIX;
    /**
     * 知识库写入鉴权表达式
     */
    public static final String HAS_KNOWLEDGE_WRITE = AUTHORITY_PREFIX + KNOWLEDGE_WRITE + AUTHORITY_SUFFIX;
    /**
     * 知识检索鉴权表达式
     */
    public static final String HAS_KNOWLEDGE_SEARCH = AUTHORITY_PREFIX + KNOWLEDGE_SEARCH + AUTHORITY_SUFFIX;

    private PermissionConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}
