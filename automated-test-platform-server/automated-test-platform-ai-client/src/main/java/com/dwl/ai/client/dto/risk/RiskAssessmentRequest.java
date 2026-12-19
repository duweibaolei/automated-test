package com.dwl.ai.client.dto.risk;

import com.dwl.ai.client.dto.knowledge.KnowledgeContextItem;
import com.dwl.ai.client.dto.memory.MemoryContextItem;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 风险评估请求
 * <p>
 * 对齐 AI 服务 app/models/risk/request.py，字段以 camelCase 输出，AI 侧通过别名同时接受
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        风险评估请求
        
        对齐 AI 服务 app/models/risk/request.py，字段以 camelCase 输出，AI 侧通过别名同时接受
        """)
public class RiskAssessmentRequest {

    /**
     * 变更文件路径列表，AI 侧要求至少 1 项
     */
    @Schema(description = "变更文件路径列表，AI 侧要求至少 1 项")
    private List<String> changedFiles;

    /**
     * 变更描述
     */
    @Schema(description = "变更描述")
    private String changeDescription = "";

    /**
     * 知识库检索上下文，为空表示不注入
     */
    @Schema(description = "知识库检索上下文，为空表示不注入")
    private List<KnowledgeContextItem> knowledgeContext = new ArrayList<>();

    /**
     * 历史记忆上下文，为空表示不注入
     */
    @Schema(description = "历史记忆上下文，为空表示不注入")
    private List<MemoryContextItem> memoryContext = new ArrayList<>();
}
