package com.dwl.service.system.application.handler.envvariable;

import com.dwl.common.constant.system.MaskConstant;
import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.system.aggregate.EnvVariable;
import com.dwl.model.domain.system.repository.EnvVariableRepository;
import com.dwl.service.system.application.command.envvariable.EnvVariableUpdateCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 更新环境变量命令处理器
 * <p>
 * 流程：加载聚合根 -> 变量值非空且非掩码时更新 -> 描述与敏感标识按需更新 -> 仓储保存；
 * 变量键与环境归属不可修改
 *
 * @Author ByDWL
 */
@Schema(description = """
        更新环境变量命令处理器
        
        流程：加载聚合根 -> 变量值非空且非掩码时更新 -> 描述与敏感标识按需更新 -> 仓储保存；变量键与环境归属不可修改
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class UpdateEnvVariableCommandHandler {

    private final EnvVariableRepository envVariableRepository;

    /**
     * 处理更新环境变量命令
     *
     * @param command 更新环境变量命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(EnvVariableUpdateCommand command) {
        EnvVariable envVariable = envVariableRepository.findById(command.getId());
        if (Objects.isNull(envVariable)) {
            throw new BusinessException(ErrorCode.ENV_VARIABLE_NOT_FOUND);
        }

        // 1. 留空或回传掩码表示不修改变量值
        if (StringUtils.isNotNull(command.get(EnvVariable::getVarValue))
                && !MaskConstant.MASKED_VALUE.equals(command.get(EnvVariable::getVarValue))) {
            envVariable.updateValue(command.get(EnvVariable::getVarValue));
        }

        // 2. 描述与敏感标识按需更新
        if (Objects.nonNull(command.get(EnvVariable::getDescription))) {
            envVariable.updateDescription(command.get(EnvVariable::getDescription));
        }
        envVariable.changeSecret(command.get(EnvVariable::getIsSecret));

        envVariableRepository.save(envVariable);
        log.info("环境变量已更新：id={}，envId={}，varKey={}，secret={}",
                envVariable.getId(), envVariable.getEnvId(), envVariable.getVarKey(),
                envVariable.getIsSecret());
    }
}
