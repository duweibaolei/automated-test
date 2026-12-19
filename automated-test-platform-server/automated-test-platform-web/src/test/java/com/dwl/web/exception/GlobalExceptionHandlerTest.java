package com.dwl.web.exception;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.result.R;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 全局异常处理器测试
 * <p>
 * 校验资源越权异常返回 403 与统一响应体结构。
 *
 * @Author ByDWL
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("资源越权异常返回 403")
    void shouldReturnForbiddenForAccessDenied() {
        R<Void> response = handler.handleAccessDeniedException(
                new AccessDeniedException("缺少资源操作权限：case:read"));

        assertThat(response.getCode()).isEqualTo(ErrorCode.FORBIDDEN.getCode());
        assertThat(response.getMessage()).contains("case:read");
        assertThat(response.getTimestamp()).isPositive();
    }

    @Test
    @DisplayName("注解式鉴权拒绝返回中文 403 文案")
    void shouldReturnChineseMessageForAuthorizationDenied() {
        R<Void> response = handler.handleAuthorizationDeniedException(
                new AuthorizationDeniedException("Access Denied"));

        assertThat(response.getCode()).isEqualTo(ErrorCode.FORBIDDEN.getCode());
        assertThat(response.getMessage()).isEqualTo("无权访问该资源");
        assertThat(response.getTimestamp()).isPositive();
    }

    @Test
    @DisplayName("领域状态冲突返回 409 数据冲突")
    void shouldReturnConflictForIllegalState() {
        R<Void> response = handler.handleIllegalStateException(
                new IllegalStateException("只有 DRAFT 状态的报告才能发布，当前状态：published"));

        assertThat(response.getCode()).isEqualTo(ErrorCode.CONFLICT.getCode());
        assertThat(response.getMessage()).contains("只有 DRAFT 状态的报告才能发布");
        assertThat(response.getTimestamp()).isPositive();
    }
}
