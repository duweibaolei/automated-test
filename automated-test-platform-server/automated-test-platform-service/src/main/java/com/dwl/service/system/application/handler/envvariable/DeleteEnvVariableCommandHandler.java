package com.dwl.service.system.application.handler.envvariable;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.system.repository.EnvVariableRepository;
import com.dwl.service.system.application.command.envvariable.EnvVariableDeleteCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 删除环境变量命令处理器
 * <p>
 * 流程：加载聚合根校验存在 -> 仓储删除
 *
 * @Author ByDWL
 */
@Schema(description = """
        删除环境变量命令处理器
        
        流程：加载聚合根校验存在 -> 仓储删除
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class DeleteEnvVariableCommandHandler {

    private final EnvVariableRepository envVariableRepository;

    /**
     * 处理删除环境变量命令
     *
     * @param command 删除环境变量命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(EnvVariableDeleteCommand command) {
        if (Objects.isNull(envVariableRepository.findById(command.getId()))) {
            throw new BusinessException(ErrorCode.ENV_VARIABLE_NOT_FOUND);
        }
        envVariableRepository.deleteById(command.getId());
        log.info("环境变量已删除：id={}", command.getId());
    }
}
