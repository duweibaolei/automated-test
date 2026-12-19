package com.dwl.ai.client.dto.casegen;

import com.dwl.ai.client.dto.knowledge.KnowledgeContextItem;
import com.dwl.ai.client.dto.memory.MemoryContextItem;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 用例生成请求
 * <p>
 * 对齐 AI 服务 app/models/case_generation/request.py
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        用例生成请求
        
        对齐 AI 服务 app/models/case_generation/request.py。
        """)
public class CaseGenerationRequest {

    /**
     * 页面 URL，AI 侧要求非空
     */
    @Schema(description = "页面 URL，AI 侧要求非空")
    private String pageUrl;

    /**
     * 页面描述，AI 侧要求非空
     */
    @Schema(description = "页面描述，AI 侧要求非空")
    private String pageDescription;

    /**
     * 测试需求描述
     */
    @Schema(description = "测试需求描述")
    private String requirement = "";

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
