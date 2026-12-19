package com.dwl.service.system.application.handler.environment;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.system.aggregate.Environment;
import com.dwl.model.domain.system.repository.EnvironmentRepository;
import com.dwl.service.system.application.command.environment.CreateEnvironmentCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 创建环境命令处理器
 * <p>
 * 应用层写操作处理器，负责编排领域对象完成创建环境用例
 * 流程：校验环境编码唯一 -> 聚合根工厂方法 -> 仓储保存
 * 注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
 *
 * @Author ByDWL
 */
@Schema(description = """
        创建环境命令处理器
        
        应用层写操作处理器，负责编排领域对象完成创建环境用例
        流程：校验环境编码唯一 -> 聚合根工厂方法 -> 仓储保存
        注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class CreateEnvironmentCommandHandler {

    private final EnvironmentRepository environmentRepository;

    /**
     * 处理创建环境命令
     *
     * @param command 创建环境命令
     * @return 新环境 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long handle(CreateEnvironmentCommand command) {
        // 1. 校验环境编码唯一
        if (environmentRepository.existsByEnvCode(command.get(Environment::getEnvCode))) {
            throw new BusinessException(ErrorCode.ENV_CODE_EXISTS);
        }

        // 2. 工厂方法创建聚合根 (含环境编码合法性校验)
        Environment environment = Environment.create(command.get(Environment::getEnvCode),
                command.get(Environment::getEnvName), command.get(Environment::getBaseUrl),
                command.get(Environment::getDescription));

        // 3. 仓储保存
        environmentRepository.save(environment);
        log.info("环境已创建：id={}，envCode={}", environment.getId(), environment.getEnvCode());
        return environment.getId();
    }
}
