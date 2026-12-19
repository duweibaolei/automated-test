package com.dwl.service.test_management.application.port.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI 生成的单步动作
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "AI 生成的单步动作")
public class AiGeneratedStep implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 动作，如 navigate/verify/click
     *
     */
    private String action;

    /**
     * 动作目标
     *
     */
    private String target;

    /**
     * 动作值
     *
     */
    private String value;
}
