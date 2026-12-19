package com.dwl.service.agent.application.query;

import com.dwl.common.query.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * Agent 记忆分页查询
 * <p>
 * 记忆列表只读查询条件：来源类型、记忆类型与模式键关键字
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Schema(description = """
        Agent 记忆分页查询
        
        记忆列表只读查询条件：来源类型、记忆类型与模式键关键字
        """)
public class AgentMemoryPageQuery extends PageQuery {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 来源类型：risk_analysis/summary/root_cause/case_generation/manual_mark
     */
    @Schema(description = "来源类型：risk_analysis/summary/root_cause/case_generation/manual_mark",
            example = "risk_analysis")
    private String sourceType;

    /**
     * 记忆类型：pattern/preference/feedback
     */
    @Schema(description = "记忆类型：pattern/preference/feedback",
            example = "pattern")
    private String memoryType;

    /**
     * 模式键关键字
     */
    @Schema(description = "模式键关键字",
            example = "src/main/java")
    private String keyword;
}
