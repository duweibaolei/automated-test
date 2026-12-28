package com.dwl.service.execution.application.support;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.EnableStatus;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.execution.port.context.EnvironmentContext;
import com.dwl.model.domain.execution.port.result.ExecutionVariable;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;
import static com.dwl.common.constant.execution.ExecutionConstant.CASE_ENV_BASE_URL_MISSING_MESSAGE_PREFIX;
import static com.dwl.common.constant.execution.ExecutionConstant.CASE_ENV_DISABLED_MESSAGE_PREFIX;
import static com.dwl.common.constant.execution.ExecutionConstant.CASE_ENV_MISSING_MESSAGE_PREFIX;

/**
 * 执行环境与变量转换支持
 * <p>
 * 统一环境可用性校验与环境变量到节点执行变量的转换，供任务派发与单步调试等执行入口复用。
 *
 * @Author ByDWL
 */
public final class ExecutionEnvironmentSupport {

    /**
     * 私有构造函数，防止实例化
     */
    private ExecutionEnvironmentSupport() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 校验环境可用性
     *
     * @param caseId      用例 ID
     * @param environment 环境上下文
     */
    public static void validateEnvironment(Long caseId, EnvironmentContext environment) {
        if (Objects.isNull(environment)) {
            throw new BusinessException(ErrorCode.TASK_ENV_NOT_CONFIGURED,
                    CASE_ENV_MISSING_MESSAGE_PREFIX + caseId);
        }
        if (!EnableStatus.isEnabled(environment.status())) {
            throw new BusinessException(ErrorCode.TASK_ENV_DISABLED,
                    CASE_ENV_DISABLED_MESSAGE_PREFIX + caseId);
        }
        if (!StringUtils.isNotNull(environment.baseUrl())) {
            throw new BusinessException(ErrorCode.TASK_ENV_NOT_CONFIGURED,
                    CASE_ENV_BASE_URL_MISSING_MESSAGE_PREFIX + caseId);
        }
    }

    /**
     * 环境变量转执行变量
     *
     * @param environment 环境上下文
     * @return 按变量键排序的执行变量
     */
    public static List<ExecutionVariable> toVariables(EnvironmentContext environment) {
        if (Objects.isNull(environment.variables()) || environment.variables().isEmpty()) {
            return List.of();
        }
        Set<String> secretKeys = Objects.isNull(environment.secretKeys())
                ? Set.of() : Set.copyOf(environment.secretKeys());
        return environment.variables().entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.nullsLast(String::compareTo)))
                .map(entry -> new ExecutionVariable(entry.getKey(), entry.getValue(),
                        secretKeys.contains(entry.getKey())))
                .toList();
    }
}