package com.dwl.web.config;

import com.dwl.common.audit.AuditActionAware;
import com.dwl.common.audit.AuditTargetId;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.common.dynamic.DynamicFields;
import com.dwl.common.enums.system.AuditResult;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.system.aggregate.AuditLog;
import com.dwl.security.util.SecurityUtil;
import com.dwl.service.system.application.command.audit.RecordAuditLogCommand;
import com.dwl.service.system.application.service.audit.AuditLogApplicationService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.beans.Introspector;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;

import java.util.Map;
import java.util.Objects;

import static com.dwl.common.constant.system.SecurityConstant.FORWARDED_FOR_HEADER;

/**
 * 操作审计切面
 * <p>
 * 拦截标注了 {@link com.dwl.common.audit.AuditLog} 的 Controller 方法，记录操作人、模块、动作、对象、
 * 请求方法/路径、来源 IP、结果与耗时；只记录元信息，不记录请求体、响应体、
 * 密码与令牌；审计写入失败只告警，不影响业务结果
 *
 * @Author ByDWL
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class AuditLogAspect {

    /**
     * 目标 ID 反射候选方法
     */
    private static final String[] TARGET_ID_GETTERS = {"getUsername", "getName", "getId", "getCaseId"};

    private final AuditLogApplicationService auditLogApplicationService;

    /**
     * 环绕通知：记录操作审计日志
     *
     * @param joinPoint 连接点
     * @param auditLog  审计注解
     * @return 业务方法返回值
     * @throws Throwable 业务方法抛出的异常原样抛出
     */
    @Around("@annotation(auditLog)")
    public Object around(ProceedingJoinPoint joinPoint, com.dwl.common.audit.AuditLog auditLog) throws Throwable {
        long startNanos = System.nanoTime();
        try {
            Object result = joinPoint.proceed();
            record(joinPoint, auditLog, resolveAction(joinPoint, auditLog), AuditResult.SUCCESS.getCode(), null, startNanos);
            return result;
        } catch (Throwable ex) {
            String errorMessage = ex.getClass().getName()
                    + (StringUtils.isNotNull(ex.getMessage()) ? ": " + ex.getMessage() : "");
            record(joinPoint, auditLog, resolveAction(joinPoint, auditLog), AuditResult.FAILURE.getCode(), errorMessage, startNanos);
            throw ex;
        }
    }

    /**
     * 记录审计日志，失败不影响业务
     *
     * @param joinPoint    连接点
     * @param auditLog     审计注解
     * @param result       结果
     * @param errorMessage 失败原因
     * @param startNanos   开始时间（纳秒）
     */
    private void record(ProceedingJoinPoint joinPoint, com.dwl.common.audit.AuditLog auditLog, String action,
                        String result, String errorMessage, long startNanos) {
        try {
            HttpServletRequest request = currentRequest();
            int durationMs = (int) ((System.nanoTime() - startNanos) / 1_000_000L);
            String targetId = resolveTargetId(joinPoint);
            String targetType = resolveTargetType(joinPoint, auditLog.targetType());

            // 登录成功前安全上下文尚未建立，用对象标识兜底操作人，避免审计行操作人为空
            String operatorName = SecurityUtil.getCurrentUsername();
            if (StringUtils.isNullOrEmpty(operatorName)) {
                operatorName = targetId;
            }

            String finalOperatorName = operatorName;
            RecordAuditLogCommand command = BeanCopyUtils.copy(new AuditLog(), RecordAuditLogCommand.class, (source, target) -> {
                target.set(AuditLog::getOperatorId, SecurityUtil.getCurrentUserId());
                target.set(AuditLog::getOperatorName, finalOperatorName);
                target.set(AuditLog::getModule, auditLog.module());
                target.set(AuditLog::getAction, action);
                target.set(AuditLog::getTargetType, targetType);
                target.set(AuditLog::getTargetId, targetId);
                target.set(AuditLog::getRequestMethod, Objects.isNull(request) ? null : request.getMethod());
                target.set(AuditLog::getRequestPath, Objects.isNull(request) ? null : request.getRequestURI());
                target.set(AuditLog::getSourceIp, resolveSourceIp(request));
                target.set(AuditLog::getResult, result);
                target.set(AuditLog::getErrorMessage, errorMessage);
                target.set(AuditLog::getDurationMs, durationMs);
            });

            auditLogApplicationService.record(command);
        } catch (Exception ex) {
            // 审计失败只告警，不能影响业务结果
            log.warn("审计日志记录失败：module={}，action={}",
                    auditLog.module(), action, ex);
        }
    }

    /**
     * 解析统一流转动作的审计编码
     *
     * @param joinPoint 连接点
     * @param auditLog  审计注解
     * @return 带操作后缀的审计动作编码
     */
    private String resolveAction(ProceedingJoinPoint joinPoint, com.dwl.common.audit.AuditLog auditLog) {
        if (!(joinPoint.getSignature() instanceof MethodSignature signature)) {
            return auditLog.action();
        }
        Parameter[] parameters = signature.getMethod().getParameters();
        Object[] args = joinPoint.getArgs();
        StringBuilder action = new StringBuilder(auditLog.action());
        for (int i = 0; i < parameters.length && i < args.length; i++) {
            if (parameters[i].isAnnotationPresent(com.dwl.common.audit.AuditActionParam.class)
                    && Objects.nonNull(args[i])) {
                String operation = args[i] instanceof AuditActionAware aware
                        ? aware.auditAction() : String.valueOf(args[i]);
                if (StringUtils.isNotNull(operation)) {
                    if (!action.isEmpty()) {
                        action.append('_');
                    }
                    action.append(operation);
                }
            }
        }
        return action.toString();
    }

    /**
     * 获取当前请求
     *
     * @return 请求对象，非 Web 线程返回 null
     */
    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return attributes.getRequest();
        }
        return null;
    }

    /**
     * 解析来源 IP: 优先 X-Forwarded-For 首段，其次 remoteAddr
     *
     * @param request 请求对象
     * @return 来源 IP，无法解析返回 null
     */
    private String resolveSourceIp(HttpServletRequest request) {
        if (Objects.isNull(request)) {
            return null;
        }
        String forwardedFor = request.getHeader(FORWARDED_FOR_HEADER);
        if (StringUtils.isNotNull(forwardedFor)) {
            String first = forwardedFor.split(",")[0].trim();
            if (StringUtils.isNotNull(first)) {
                return first;
            }
        }
        return request.getRemoteAddr();
    }

    /**
     * 从 @AuditTargetId 参数解析操作对象 ID
     *
     * @param joinPoint 连接点
     * @return 操作对象 ID，无法解析返回 null
     */
    private String resolveTargetId(ProceedingJoinPoint joinPoint) {
        if (!(joinPoint.getSignature() instanceof MethodSignature signature)) {
            return null;
        }
        Method method = signature.getMethod();
        Parameter[] parameters = method.getParameters();
        Object[] args = joinPoint.getArgs();
        for (int i = 0; i < parameters.length && i < args.length; i++) {
            if (!parameters[i].isAnnotationPresent(AuditTargetId.class) || Objects.isNull(args[i])) {
                continue;
            }
            String targetId = extractTargetId(args[i]);
            if (StringUtils.isNotNull(targetId)) {
                return targetId;
            }
        }
        return null;
    }

    /**
     * 从参数值提取对象 ID
     *
     * @param arg 参数值
     * @return 对象 ID，无法提取返回 null
     */
    /**
     * 解析统一动作请求覆盖的审计对象类型
     *
     * @param joinPoint   连接点
     * @param defaultType 审计注解声明的默认对象类型
     * @return 实际对象类型
     */
    private String resolveTargetType(ProceedingJoinPoint joinPoint, String defaultType) {
        if (Objects.nonNull(joinPoint.getArgs())) {
            for (Object arg : joinPoint.getArgs()) {
                if (arg instanceof AuditActionAware aware
                        && StringUtils.isNotNull(aware.auditTargetType())) {
                    return aware.auditTargetType();
                }
            }
        }
        return defaultType;
    }

    /**
     * 从参数值提取对象 ID
     *
     * @param arg 参数值
     * @return 对象 ID，无法提取返回 null
     */
    private String extractTargetId(Object arg) {
        if (arg instanceof AuditActionAware aware) {
            return aware.auditTargetId();
        }
        if (arg instanceof Number || arg instanceof CharSequence) {
            return String.valueOf(arg);
        }
        if (arg instanceof DynamicFieldSupport) {
            Map<String, Object> values = DynamicFields.toMap(arg);
            for (String getter : TARGET_ID_GETTERS) {
                String fieldName = Introspector.decapitalize(getter.substring("get".length()));
                Object value = values.get(fieldName);
                if (Objects.nonNull(value) && StringUtils.isNotNull(String.valueOf(value))) {
                    return String.valueOf(value);
                }
            }
        }
        for (String getter : TARGET_ID_GETTERS) {
            try {
                Method method = arg.getClass().getMethod(getter);
                Object value = method.invoke(arg);
                if (Objects.nonNull(value) && StringUtils.isNotNull(String.valueOf(value))) {
                    return String.valueOf(value);
                }
            } catch (Exception ignored) {
                // 尝试下一个候选方法
            }
        }
        return null;
    }
}
