package com.dwl.service.system.application.handler.envvariable;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.system.aggregate.EnvVariable;
import com.dwl.model.domain.system.repository.EnvVariableRepository;
import com.dwl.service.system.application.command.envvariable.EnvVariableCreateCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 创建环境变量命令处理器
 * <p>
 * 流程：同环境变量键唯一校验 -> 复活已逻辑删除的同名变量或新建 -> 返回变量 ID；
 * 全局变量 (envId 为空) 与环境变量分别校验唯一性
 *
 * @Author ByDWL
 */
@Schema(description = """
        创建环境变量命令处理器
        
        流程：同环境变量键唯一校验 -> 复活已逻辑删除的同名变量或新建 -> 返回变量 ID；
        全局变量 (envId 为空) 与环境变量分别校验唯一性
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class CreateEnvVariableCommandHandler {

    private final EnvVariableRepository envVariableRepository;

    /**
     * 处理创建环境变量命令
     *
     * @param command 创建环境变量命令
     * @return 新变量 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long handle(EnvVariableCreateCommand command) {
        String varKey = command.get(EnvVariable::getVarKey).trim();

        // 1. 同环境内变量键唯一
        if (envVariableRepository.existsByEnvIdAndKey(command.get(EnvVariable::getEnvId), varKey)) {
            throw new BusinessException(ErrorCode.ENV_VARIABLE_KEY_EXISTS);
        }

        // 2. 聚合根工厂方法完成校验与去空格
        EnvVariable envVariable = EnvVariable.create(command.get(EnvVariable::getEnvId), varKey,
                command.get(EnvVariable::getVarValue), command.get(EnvVariable::getDescription),
                command.get(EnvVariable::getIsSecret));

        // 3. 唯一键 uk_env_key 不含 is_delete, 已逻辑删除的同名变量复活原行
        Long revivedId = envVariableRepository.reviveDeleted(command.get(EnvVariable::getEnvId), varKey,
                envVariable.getVarValue(), envVariable.getDescription(), envVariable.getIsSecret());
        if (Objects.nonNull(revivedId)) {
            log.info("环境变量已复活：id={}，envId={}，varKey={}，secret={}",
                    revivedId, envVariable.getEnvId(), envVariable.getVarKey(), envVariable.getIsSecret());
            return revivedId;
        }

        // 4. 仓储保存新变量
        envVariableRepository.save(envVariable);
        log.info("环境变量已创建：id={}，envId={}，varKey={}，secret={}",
                envVariable.getId(), envVariable.getEnvId(), envVariable.getVarKey(),
                envVariable.getIsSecret());
        return envVariable.getId();
    }
}
