package com.dwl.service.test_management.application.port.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * AI 生成的单条用例草稿
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "AI 生成的单条用例草稿")
public class AiGeneratedCaseDraft {

    /**
     * 用例名称
     *
     */
    private String name;

    /**
     * 步骤列表
     *
     */
    private List<AiGeneratedStep> steps;

    /**
     * 断言列表
     *
     */
    private List<String> assertions;
}
