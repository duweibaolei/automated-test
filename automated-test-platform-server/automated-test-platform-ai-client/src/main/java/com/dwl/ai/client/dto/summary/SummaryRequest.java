package com.dwl.ai.client.dto.summary;

import com.dwl.ai.client.dto.knowledge.KnowledgeContextItem;
import com.dwl.ai.client.dto.memory.MemoryContextItem;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 变更摘要请求
 * <p>
 * 对齐 AI 服务 app/models/summary/request.py
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        变更摘要请求
        
        对齐 AI 服务 app/models/summary/request.py
        """)
public class SummaryRequest {

    /**
     * 变更文件路径列表，AI 侧要求至少 1 项
     */
    @Schema(description = "变更文件路径列表，AI 侧要求至少 1 项")
    private List<String> changedFiles;

    /**
     * 变更差异内容
     */
    @Schema(description = "变更差异内容")
    private String diffContent = "";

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
