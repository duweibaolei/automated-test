package com.dwl.service.agent.application.vo;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.vo.BaseVO;
import com.dwl.model.domain.agent.aggregate.AgentMemory;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * Agent 记忆视图对象
 * <p>
 * 记忆列表的只读展示对象，主键按既有主键序列化规则输出为字符串
 *
 * @Author ByDWL
 */
@Data
@Builder
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = AgentMemory.class, includeSuperclass = false,
        exclude = {"contentChecksum", "embeddingModel", "dim", "embedding"})
@Schema(description = """
        Agent 记忆视图对象
        
        记忆列表的只读展示对象，主键按既有主键序列化规则输出为字符串
        """)
public class AgentMemoryVO extends BaseVO {
    @Serial
    private static final long serialVersionUID = 1L;
}
