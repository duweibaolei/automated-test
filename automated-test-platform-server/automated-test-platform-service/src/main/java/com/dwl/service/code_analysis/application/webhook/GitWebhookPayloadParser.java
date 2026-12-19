package com.dwl.service.code_analysis.application.webhook;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.StringUtils;
import com.dwl.service.code_analysis.application.dto.GitWebhookDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.COMMIT_TIME_PATTERN;

/**
 * Git Webhook 载荷解析器
 * <p>
 * 负责请求体反序列化、必填字段校验与提交时间解析，不含编排与持久化逻辑
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        Git Webhook 载荷解析器
        
        负责请求体反序列化、必填字段校验与提交时间解析，不含编排与持久化逻辑
        """)
public class GitWebhookPayloadParser {

    /**
     * 提交时间备用格式
     *
     */
    private static final DateTimeFormatter COMMIT_TIME_FORMATTER =
            DateTimeFormatter.ofPattern(COMMIT_TIME_PATTERN);

    private final ObjectMapper objectMapper;

    /**
     * 解析请求体
     *
     * @param rawBody 原始请求体
     * @return Webhook 请求体
     */
    public GitWebhookDTO parse(String rawBody) {
        try {
            return objectMapper.readValue(rawBody, GitWebhookDTO.class);
        } catch (JacksonException ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Webhook 请求体解析失败");
        }
    }

    /**
     * 校验请求体必填字段
     *
     * @param payload Webhook 请求体
     */
    public void validateRequiredFields(GitWebhookDTO payload) {
        if (!StringUtils.isNotNull(payload.getCommitHash())
                || !StringUtils.isNotNull(payload.getBranch())
                || !StringUtils.isNotNull(payload.getAuthorName())
                || !StringUtils.isNotNull(payload.getCommitMessage())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Webhook 请求体缺少必填字段");
        }
    }

    /**
     * 解析提交时间
     *
     * @param value 提交时间字符串
     * @return 提交时间，为空时取当前时间
     */
    public LocalDateTime parseCommitTime(String value) {
        if (!StringUtils.isNotNull(value)) {
            return LocalDateTime.now();
        }
        try {
            return LocalDateTime.parse(value);
        } catch (DateTimeParseException ignored) {
            // 继续尝试其它格式
        }
        try {
            return OffsetDateTime.parse(value).toLocalDateTime();
        } catch (DateTimeParseException ignored) {
            // 继续尝试其它格式
        }
        try {
            return LocalDateTime.parse(value, COMMIT_TIME_FORMATTER);
        } catch (DateTimeParseException ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "提交时间格式不合法");
        }
    }
}
