package com.dwl.service.execution.application.handler.node.command.config;

import com.dwl.model.domain.execution.aggregate.ExecScalingConfig;
import com.dwl.model.domain.execution.repository.ExecScalingConfigRepository;
import com.dwl.service.execution.application.command.node.config.UpdateExecScalingConfigCommand;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 更新节点弹性伸缩配置命令处理器
 * <p>
 * 配置不存在时按默认值初始化，非法实例数由实体校验抛 400
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UpdateExecScalingConfigCommandHandler {

    /** 协作依赖：{@link ExecScalingConfigRepository} */
    private final ExecScalingConfigRepository execScalingConfigRepository;

    /**
     * 处理更新伸缩配置命令
     *
     * @param command 更新伸缩配置命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(UpdateExecScalingConfigCommand command) {
        ExecScalingConfig config = execScalingConfigRepository.find();
        if (Objects.isNull(config)) {
            config = ExecScalingConfig.defaults();
        }
        config.update(command.getMinInstances(), command.getMaxInstances());
        execScalingConfigRepository.save(config);
        log.info("执行节点弹性伸缩配置已更新：min={}，max={}",
                config.getMinInstances(), config.getMaxInstances());
    }
}
