package com.dwl.service.system.application.handler.environment;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.system.aggregate.Environment;
import com.dwl.model.domain.system.repository.EnvironmentRepository;
import com.dwl.service.system.application.command.environment.UpdateEnvironmentCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 更新环境命令处理器
 * <p>
 * 应用层写操作处理器，负责编排领域对象完成更新环境用例 (信息 + 编码 + 状态)
 * 流程：加载聚合根 -> 编码变更时校验唯一并调用 updateEnvCode() ->
 * 调用 update() -> enable()/disable() -> 仓储保存
 * 注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
 *
 * @Author ByDWL
 */
@Schema(description = """
        更新环境命令处理器
        
        应用层写操作处理器，负责编排领域对象完成更新环境用例 (信息 + 编码 + 状态)
        流程：加载聚合根 -> 编码变更时校验唯一并调用 updateEnvCode() ->
        调用 update() -> enable()/disable() -> 仓储保存
        注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class UpdateEnvironmentCommandHandler {

    private final EnvironmentRepository environmentRepository;

    /**
     * 处理更新环境命令
     *
     * @param command 更新环境命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(UpdateEnvironmentCommand command) {
        // 1. 加载聚合根
        Environment environment = environmentRepository.findById(command.getEnvId());
        if (Objects.isNull(environment)) {
            throw new BusinessException(ErrorCode.ENV_NOT_FOUND);
        }

        // 2. 环境编码变更时校验唯一并更新
        if (StringUtils.isNotNull(command.get(Environment::getEnvCode))
                && !command.get(Environment::getEnvCode).equals(environment.getEnvCode())) {
            if (environmentRepository.existsByEnvCode(command.get(Environment::getEnvCode))) {
                throw new BusinessException(ErrorCode.ENV_CODE_EXISTS);
            }
            environment.updateEnvCode(command.get(Environment::getEnvCode));
        }

        // 3. 调用聚合根方法更新信息
        environment.update(command.get(Environment::getEnvName), command.get(Environment::getBaseUrl),
                command.get(Environment::getDescription));

        // 4. 调用聚合根方法变更状态 (规则与幂等由聚合根保证)
        environment.changeStatus(command.get(Environment::getStatus));

        // 5. 仓储保存聚合根
        environmentRepository.save(environment);
        log.info("环境已更新：id={}，envCode={}，status={}",
                environment.getId(), environment.getEnvCode(), environment.getStatus());
    }
}
