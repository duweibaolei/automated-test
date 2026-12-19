package com.dwl.service.system.application.handler.environment;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.system.aggregate.Environment;
import com.dwl.model.domain.system.repository.EnvironmentRepository;
import com.dwl.service.system.application.command.environment.DeleteEnvironmentCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 删除环境命令处理器
 * <p>
 * 应用层写操作处理器，负责编排领域对象完成删除环境用例
 * 流程：加载聚合根 -> 聚合根逻辑删除 -> 仓储保存
 * 注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
 *
 * @Author ByDWL
 */
@Schema(description = """
        删除环境命令处理器
        
        应用层写操作处理器，负责编排领域对象完成删除环境用例
        流程：加载聚合根 -> 聚合根逻辑删除 -> 仓储保存
        注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class DeleteEnvironmentCommandHandler {

    private final EnvironmentRepository environmentRepository;

    /**
     * 处理删除环境命令 (逻辑删除)
     *
     * @param command 删除环境命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(DeleteEnvironmentCommand command) {
        // 1. 加载聚合根
        Environment environment = environmentRepository.findById(command.getEnvId());
        if (Objects.isNull(environment)) {
            throw new BusinessException(ErrorCode.ENV_NOT_FOUND);
        }

        // 2. 调用聚合根方法逻辑删除
        environment.delete();

        // 3. 仓储保存
        environmentRepository.save(environment);
        log.info("环境已删除：id={}，envCode={}", environment.getId(), environment.getEnvCode());
    }
}
