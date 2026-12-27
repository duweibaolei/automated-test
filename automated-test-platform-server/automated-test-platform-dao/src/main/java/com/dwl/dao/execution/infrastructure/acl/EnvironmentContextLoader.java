package com.dwl.dao.execution.infrastructure.acl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.EnableStatus;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.common.crypto.EnvVariableCipher;
import com.dwl.dao.system.mapper.environment.EnvironmentMapper;
import com.dwl.dao.system.mapper.envvariable.EnvVariableMapper;
import com.dwl.model.domain.execution.port.context.EnvironmentContext;
import com.dwl.model.domain.system.aggregate.EnvVariable;
import com.dwl.model.domain.system.aggregate.Environment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static com.dwl.common.constant.execution.ExecutionConstant.BASE_URL_KEY;

/**
 * 执行环境上下文加载器
 * <p>
 * 读取系统域环境与变量并解密敏感值，组装执行管控域所需的环境读模型
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EnvironmentContextLoader {

    /** 协作依赖：{@link EnvironmentMapper} */
    private final EnvironmentMapper environmentMapper;
    /** 协作依赖：{@link EnvVariableMapper} */
    private final EnvVariableMapper envVariableMapper;
    /** 协作依赖：{@link EnvVariableCipher} */
    private final EnvVariableCipher envVariableCipher;

    /**
     * 查询环境上下文
     *
     * @param envId 环境 ID
     * @return 环境上下文
     */
    public Optional<EnvironmentContext> loadEnvironment(Long envId) {
        if (Objects.isNull(envId)) {
            return Optional.empty();
        }
        Environment environment = environmentMapper.selectById(envId);
        if (Objects.isNull(environment)) {
            return Optional.empty();
        }
        // 全局变量先合并，环境级变量后覆盖
        List<EnvVariable> rows = envVariableMapper.selectList(new LambdaQueryWrapper<EnvVariable>()
                .and(wrapper -> wrapper.eq(EnvVariable::getEnvId, envId)
                        .or().isNull(EnvVariable::getEnvId))
                .orderByAsc(EnvVariable::getId));
        Map<String, String> variables = new HashMap<>();
        if (StringUtils.isNotNull(environment.getBaseUrl())) {
            variables.put(BASE_URL_KEY, environment.getBaseUrl());
        }
        rows.stream()
                .filter(row -> Objects.isNull(row.getEnvId()))
                .forEach(row -> variables.put(row.getVarKey(), envVariableCipher.decrypt(row.getVarValue())));
        rows.stream()
                .filter(row -> Objects.nonNull(row.getEnvId()))
                .forEach(row -> variables.put(row.getVarKey(), envVariableCipher.decrypt(row.getVarValue())));
        List<String> secretKeys = rows.stream()
                .filter(row -> Boolean.TRUE.equals(row.getIsSecret()))
                .map(EnvVariable::getVarKey)
                .distinct()
                .toList();
        return Optional.of(new EnvironmentContext(
                environment.getId(), environment.getEnvCode(), environment.getEnvName(),
                environment.getBaseUrl(), environment.getStatus(), variables, secretKeys));
    }

    /**
     * 查询默认启用环境 ID
     *
     * @return 默认启用环境 ID，没有启用环境时返回空
     */
    public Optional<Long> loadDefaultEnabledEnvironmentId() {
        List<Environment> environments = environmentMapper.selectList(new LambdaQueryWrapper<Environment>()
                .eq(Environment::getStatus, EnableStatus.ENABLED.getValue())
                .orderByAsc(Environment::getId)
                .last("LIMIT 1"));
        if (Objects.isNull(environments) || environments.isEmpty()) {
            return Optional.empty();
        }
        return Optional.ofNullable(environments.getFirst().getId());
    }
}