package com.dwl.ai.client.dto.memory;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 记忆文本向量化请求
 * <p>
 * 对齐 AI 服务 app/models/memory/request.py；只提交文本，
 * 记忆落库与去重由 Java 负责。
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        记忆文本向量化请求
        
        对齐 AI 服务 app/models/memory/request.py；只提交文本，记忆落库与去重由 Java 负责
        """)
public class MemoryEmbedRequest {

    /**
     * 待向量化文本列表
     */
    @Schema(description = "待向量化文本列表")
    private List<String> texts;
}
