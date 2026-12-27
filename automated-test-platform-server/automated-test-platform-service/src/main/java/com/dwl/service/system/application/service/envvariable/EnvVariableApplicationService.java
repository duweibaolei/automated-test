package com.dwl.service.system.application.service.envvariable;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.model.domain.system.aggregate.EnvVariable;
import com.dwl.service.system.application.command.envvariable.EnvVariableCreateCommand;
import com.dwl.service.system.application.command.envvariable.EnvVariableDeleteCommand;
import com.dwl.service.system.application.command.envvariable.EnvVariableUpdateCommand;
import com.dwl.service.system.application.handler.envvariable.CreateEnvVariableCommandHandler;
import com.dwl.service.system.application.handler.envvariable.DeleteEnvVariableCommandHandler;
import com.dwl.service.system.application.handler.envvariable.EnvVariablePageQueryHandler;
import com.dwl.service.system.application.handler.envvariable.UpdateEnvVariableCommandHandler;
import com.dwl.service.system.application.query.envvariable.EnvVariablePageQuery;
import com.dwl.service.system.application.vo.envvariable.EnvVariableVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 环境变量应用服务
 * <p>
 * 测试管理域环境变量的应用服务入口，Controller 唯一依赖的对象；
 * 写操作走 CommandHandler, 读操作走 QueryHandler, 自身不含业务规则
 *
 * @Author ByDWL
 */
@Schema(description = """
        环境变量应用服务
        
        测试管理域环境变量的应用服务入口，Controller 唯一依赖的对象；写操作走 CommandHandler, 读操作走 QueryHandler, 自身不含业务规则
        """)
@Slf4j
@Service
@RequiredArgsConstructor
public class EnvVariableApplicationService implements ApplicationService {

    /** 协作依赖：{@link CreateEnvVariableCommandHandler} */
    private final CreateEnvVariableCommandHandler createEnvVariableCommandHandler;
    /** 协作依赖：{@link UpdateEnvVariableCommandHandler} */
    private final UpdateEnvVariableCommandHandler updateEnvVariableCommandHandler;
    /** 协作依赖：{@link DeleteEnvVariableCommandHandler} */
    private final DeleteEnvVariableCommandHandler deleteEnvVariableCommandHandler;
    /** 协作依赖：{@link EnvVariablePageQueryHandler} */
    private final EnvVariablePageQueryHandler envVariablePageQueryHandler;

    /**
     * 创建环境变量
     *
     * @param command 创建环境变量命令
     * @return 新变量 ID
     */
    public Long create(EnvVariableCreateCommand command) {
        log.info("创建环境变量：envId={}，varKey={}，secret={}",
                command.get(EnvVariable::getEnvId), command.get(EnvVariable::getVarKey),
                command.get(EnvVariable::getIsSecret));
        return createEnvVariableCommandHandler.handle(command);
    }

    /**
     * 更新环境变量
     *
     * @param command 更新环境变量命令
     */
    public void update(EnvVariableUpdateCommand command) {
        log.info("更新环境变量：id={}，secret={}", command.getId(),
                command.get(EnvVariable::getIsSecret));
        updateEnvVariableCommandHandler.handle(command);
    }

    /**
     * 删除环境变量
     *
     * @param command 删除环境变量命令
     */
    public void delete(EnvVariableDeleteCommand command) {
        log.info("删除环境变量：id={}", command.getId());
        deleteEnvVariableCommandHandler.handle(command);
    }

    /**
     * 分页查询环境变量
     *
     * @param query 环境变量分页查询
     * @return 分页结果
     */
    public PageResult<EnvVariableVO> page(EnvVariablePageQuery query) {
        log.info("分页查询环境变量：envId={}，varKey={}", query.getEnvId(), query.getVarKey());
        return envVariablePageQueryHandler.handle(query);
    }
}
