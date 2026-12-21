package com.dwl.common.constant.agent;

import com.dwl.common.enums.agent.MemoryType;
import com.dwl.common.enums.agent.run.AgentRunStatus;

import java.math.BigDecimal;
import java.util.Set;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * Agent 编排常量
 * <p>
 * 统一维护编排运行 ID 规则、终态集合、回写重试与记忆置信度、文本长度等固定值。
 *
 * @Author ByDWL
 */
public final class AgentConstant {

    /**
     * 编排运行 ID 前缀
     */
    public static final String RUN_ID_PREFIX = "run_";
    /**
     * 编排运行 ID 正则：run_ + 32 位小写十六进制
     */
    public static final String RUN_ID_REGEX = "^" + RUN_ID_PREFIX + "[0-9a-f]{32}$";
    /**
     * 终态回写最大尝试次数（含首次），冲突后整体重试
     */
    public static final int RUN_WRITE_BACK_MAX_ATTEMPTS = 2;
    /**
     * 模式值最大长度
     */
    public static final int RUN_MAX_PATTERN_VALUE_LENGTH = 2000;
    /**
     * 编排运行终态集合
     */
    public static final Set<String> TERMINAL_RUN_STATUSES = Set.of(AgentRunStatus.SUCCESS.getCode(),
            AgentRunStatus.PARTIAL.getCode(), AgentRunStatus.FAILED.getCode());
    /**
     * 允许沉淀为记忆的记忆类型集合
     */
    public static final Set<String> ALLOWED_MEMORY_TYPES = Set.of(MemoryType.RISK_ASSESSMENT.getCode(),
            MemoryType.ROOT_CAUSE.getCode(), MemoryType.PATTERN.getCode(), MemoryType.PREFERENCE.getCode(),
            MemoryType.FEEDBACK.getCode());
    /**
     * 初始置信度：中性先验，不假设单次结论可直接采纳
     */
    public static final BigDecimal MEMORY_INITIAL_CONFIDENCE = new BigDecimal("0.50");
    /**
     * 每次同键复现的置信度增量
     */
    public static final BigDecimal MEMORY_CONFIDENCE_STEP = new BigDecimal("0.10");
    /**
     * 置信度上限：保留结论被后续推翻的余地
     */
    public static final BigDecimal MEMORY_MAX_CONFIDENCE = new BigDecimal("0.95");
    /**
     * 记忆向量化请求文本最大长度（字符）
     */
    public static final int MEMORY_MAX_TEXT_LENGTH = 2000;

    private AgentConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}