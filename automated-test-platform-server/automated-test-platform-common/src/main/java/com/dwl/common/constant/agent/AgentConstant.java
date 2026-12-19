package com.dwl.common.constant.agent;

import com.dwl.common.enums.agent.MemoryType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Set;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * Agent 编排常量
 * <p>
 * 统一维护编排运行 ID 前缀、终态集合与可沉淀记忆类型。
 *
 * @Author ByDWL
 */
@Schema(description = """
        Agent 编排常量
        
        统一维护编排运行 ID 前缀、终态集合与可沉淀记忆类型。
        """)
public final class AgentConstant {

    /**
     * 编排运行 ID 前缀
     */
    public static final String RUN_ID_PREFIX = "run_";
    /**
     * 编排运行终态集合
     */
    public static final Set<String> TERMINAL_RUN_STATUSES = Set.of("success", "partial", "failed");
    /**
     * 记忆类型：风险评估
     */
    public static final String MEMORY_TYPE_RISK_ASSESSMENT = "risk_assessment";
    /**
     * 记忆类型：根因分析
     */
    public static final String MEMORY_TYPE_ROOT_CAUSE = "root_cause";
    /**
     * 允许沉淀为记忆的记忆类型集合
     */
    public static final Set<String> ALLOWED_MEMORY_TYPES = Set.of(MEMORY_TYPE_RISK_ASSESSMENT,
            MEMORY_TYPE_ROOT_CAUSE, MemoryType.PATTERN.getCode(), MemoryType.PREFERENCE.getCode(),
            MemoryType.FEEDBACK.getCode());

    private AgentConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}
