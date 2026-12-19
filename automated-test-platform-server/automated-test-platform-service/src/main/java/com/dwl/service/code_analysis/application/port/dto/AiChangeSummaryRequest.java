package com.dwl.service.code_analysis.application.port.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * AI 变更摘要请求
 * <p>
 * 应用层到 AI 端口的入参，与 AI 服务 SummaryRequest 的语义保持一致
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = """
        AI 变更摘要请求
        
        应用层到 AI 端口的入参，与 AI 服务 SummaryRequest 的语义保持一致
        """)
public class AiChangeSummaryRequest {

    /**
     * 变更文件路径列表，AI 服务要求至少 1 项
     */
    private List<String> changedFiles;

    /**
     * 变更差异内容，来自 change_analysis.diff_patch 并按 prompt 上限截断；
     * 旧分析没有补丁时为空串
     */
    private String diffContent;
}
