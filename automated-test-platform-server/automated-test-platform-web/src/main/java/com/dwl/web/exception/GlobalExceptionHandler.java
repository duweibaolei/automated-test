package com.dwl.web.exception;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.result.R;
import com.dwl.grpc.client.exception.EngineCallFailedException;
import com.dwl.grpc.client.exception.EngineNotImplementedException;
import com.dwl.grpc.client.exception.EngineUnavailableException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.util.stream.Collectors;

/**
 * 全局异常处理器
 * <p>
 * 统一拦截并处理控制器层抛出的各类异常，将其转换为标准化的 R 响应体
 *
 * @Author ByDWL
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {


    /**
     * 处理业务异常
     *
     * @param e 业务异常
     * @return 统一响应体
     */
    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.OK)
    public R<Void> handleBusinessException(BusinessException e) {
        log.warn("业务异常：code={}，message={}", e.getCode(), e.getMessage(), e);
        // 保留异常自带的详细消息，便于调用方区分 AI 不可用/超时/返回体异常等降级原因
        return R.fail(e.getErrorCode(), e.getMessage());
    }

    /**
     * 处理请求参数校验异常（@Valid/@RequestBody）
     *
     * @param e 参数校验异常
     * @return 统一响应体
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public R<Void> handleMethodArgumentNotValidException(MethodArgumentNotValidException e) {
        // 提取所有字段错误信息
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage).collect(Collectors.joining("; "));
        log.warn("参数校验失败：{}", message);
        return R.fail(ErrorCode.BAD_REQUEST, message);
    }

    /**
     * 处理领域参数非法异常（如环境编码不在枚举内）
     *
     * @param e 参数非法异常
     * @return 统一响应体
     */
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public R<Void> handleIllegalArgumentException(IllegalArgumentException e) {
        log.warn("领域参数校验失败：{}", e.getMessage());
        return R.fail(ErrorCode.BAD_REQUEST, e.getMessage());
    }

    /**
     * 处理领域状态冲突异常
     * <p>
     * 聚合状态不满足前置条件时抛出，映射为 409 数据冲突，避免落入兜底 500
     *
     * @param e 状态异常
     * @return 统一响应体
     */
    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public R<Void> handleIllegalStateException(IllegalStateException e) {
        log.warn("领域状态冲突：{}", e.getMessage());
        return R.fail(ErrorCode.CONFLICT, e.getMessage());
    }

    /**
     * 处理约束违反异常（@Validated/路径参数、查询参数校验）
     *
     * @param e 约束违反异常
     * @return 统一响应体
     */
    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public R<Void> handleConstraintViolationException(ConstraintViolationException e) {
        // 提取所有约束违反信息
        String message = e.getConstraintViolations().stream()
                .map(ConstraintViolation::getMessage).collect(Collectors.joining("; "));
        log.warn("约束违反：{}", message);
        return R.fail(ErrorCode.BAD_REQUEST, message);
    }

    /**
     * 处理表单/查询参数绑定校验异常
     *
     * @param e 参数绑定异常
     * @return 统一响应体
     */
    @ExceptionHandler(BindException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public R<Void> handleBindException(BindException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage).collect(Collectors.joining("; "));
        log.warn("参数绑定校验失败：{}", message);
        return R.fail(ErrorCode.BAD_REQUEST, message);
    }

    /**
     * 处理控制器方法参数校验异常（@Validated 作用于方法参数）
     *
     * @param e 方法参数校验异常
     * @return 统一响应体
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public R<Void> handleHandlerMethodValidationException(HandlerMethodValidationException e) {
        String message = e.getValueResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream())
                .map(MessageSourceResolvable::getDefaultMessage)
                .collect(Collectors.joining("; "));
        log.warn("方法参数校验失败：{}", message);
        return R.fail(ErrorCode.BAD_REQUEST, message);
    }

    /**
     * 处理请求体不可读异常（JSON解析错误等）
     *
     * @param e 请求体不可读异常
     * @return 统一响应体
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public R<Void> handleHttpMessageNotReadableException(HttpMessageNotReadableException e) {
        log.warn("请求体解析失败：{}", e.getMessage());
        return R.fail(ErrorCode.BAD_REQUEST, "请求体格式错误");
    }

    /**
     * 处理引擎不可用异常
     * <p>
     * 调用超时映射为 5003，其余不可用 (连接失败等) 映射为 5001，避免落到兜底 500
     *
     * @param e 引擎不可用异常
     * @return 统一响应体
     */
    @ExceptionHandler(EngineUnavailableException.class)
    @ResponseStatus(HttpStatus.OK)
    public R<Void> handleEngineUnavailableException(EngineUnavailableException e) {
        if (e.isTimeout()) {
            log.error("引擎调用超时：{}", e.getMessage(), e);
            return R.fail(ErrorCode.AI_SERVICE_TIMEOUT, "C 计算引擎调用超时");
        }
        log.error("引擎不可用：{}", e.getMessage(), e);
        return R.fail(ErrorCode.ENGINE_UNAVAILABLE, "C 计算引擎不可用");
    }

    /**
     * 处理引擎业务失败与能力未实现异常
     * <p>
     * 两者都归入引擎段错误码 5001，保留引擎返回的具体原因便于排查
     *
     * @param e 引擎调用异常
     * @return 统一响应体
     */
    @ExceptionHandler({EngineCallFailedException.class, EngineNotImplementedException.class})
    @ResponseStatus(HttpStatus.OK)
    public R<Void> handleEngineCallException(RuntimeException e) {
        log.error("引擎调用失败：{}", e.getMessage(), e);
        return R.fail(ErrorCode.ENGINE_UNAVAILABLE, e.getMessage());
    }

    /**
     * 处理方法级鉴权拒绝异常
     * <p>
     * 注解式 {@code @PreAuthorize} 拒绝时 Spring Security 只给出英文的 Access Denied，
     * 这里统一转换为中文文案，响应体仍为 R.fail(ErrorCode.FORBIDDEN, ...)。
     *
     * @param e 鉴权拒绝异常
     * @return 统一响应体
     */
    @ExceptionHandler(AuthorizationDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public R<Void> handleAuthorizationDeniedException(AuthorizationDeniedException e) {
        log.warn("方法级鉴权拒绝：{}", e.getMessage());
        return R.fail(ErrorCode.FORBIDDEN, "无权访问该资源");
    }

    /**
     * 处理资源操作越权异常
     * <p>
     * 动作提供器在资源权限校验失败时抛出，返回 403 而非落入兜底 500；
     * 该类异常由业务代码携带中文详细原因，保留原消息。
     *
     * @param e 越权异常
     * @return 统一响应体
     */
    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public R<Void> handleAccessDeniedException(AccessDeniedException e) {
        log.warn("资源操作越权：{}", e.getMessage());
        return R.fail(ErrorCode.FORBIDDEN, e.getMessage());
    }

    /**
     * 兜底异常处理（捕获所有未处理的异常）
     *
     * @param e 未知异常
     * @return 统一响应体
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public R<Void> handleException(Exception e) {
        log.error("未处理异常", e);
        return R.fail(ErrorCode.INTERNAL_ERROR);
    }

}
