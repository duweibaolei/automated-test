package com.dwl.service.test_management.application.dto;

import com.dwl.model.domain.test_management.aggregate.TestCase;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 生成用例落库结果
 *
 * @Author ByDWL
 */
@Data
@AllArgsConstructor
@Schema(description = "生成用例落库结果")
public class GeneratedCaseWriteResult implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 已落库用例
     *
     */
    private List<TestCase> created;

    /**
     * 因同名跳过的用例名称
     *
     */
    private List<String> skipped;

    /**
     * 命中人工维护用例、建议更新的用例名称
     *
     */
    private List<String> suggestions;
}
