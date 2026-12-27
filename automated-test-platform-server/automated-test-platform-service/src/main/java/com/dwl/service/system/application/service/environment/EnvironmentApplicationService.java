package com.dwl.service.system.application.service.environment;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.model.domain.system.aggregate.Environment;
import com.dwl.service.system.application.command.environment.CreateEnvironmentCommand;
import com.dwl.service.system.application.command.environment.DeleteEnvironmentCommand;
import com.dwl.service.system.application.command.environment.UpdateEnvironmentCommand;
import com.dwl.service.system.application.handler.environment.command.CreateEnvironmentCommandHandler;
import com.dwl.service.system.application.handler.environment.command.DeleteEnvironmentCommandHandler;
import com.dwl.service.system.application.handler.environment.query.EnvironmentDetailQueryHandler;
import com.dwl.service.system.application.handler.environment.query.EnvironmentPageQueryHandler;
import com.dwl.service.system.application.handler.environment.command.UpdateEnvironmentCommandHandler;
import com.dwl.service.system.application.query.environment.EnvironmentDetailQuery;
import com.dwl.service.system.application.query.environment.EnvironmentPageQuery;
import com.dwl.service.system.application.vo.environment.EnvironmentVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 环境应用服务
 * <p>
 * 系统管理域的应用服务入口，Controller 唯一依赖的对象
 * 负责编排 CommandHandler 和 QueryHandler 完成用例，不包含业务规则
 * 写操作走 CommandHandler, 读操作走 QueryHandler, CQRS 隔离
 *
 * @Author ByDWL
 */
@Schema(description = """
        环境应用服务
        
        系统管理域的应用服务入口，Controller 唯一依赖的对象
        负责编排 CommandHandler 和 QueryHandler 完成用例，不包含业务规则
        写操作走 CommandHandler, 读操作走 QueryHandler, CQRS 隔离
        """)
@Slf4j
@Service
@RequiredArgsConstructor
public class EnvironmentApplicationService implements ApplicationService {

    /* ============================================================
     *  命令处理器（写操作）
     * ============================================================ */
    private final CreateEnvironmentCommandHandler createEnvironmentCommandHandler;
    /** 协作依赖：{@link UpdateEnvironmentCommandHandler} */
    private final UpdateEnvironmentCommandHandler updateEnvironmentCommandHandler;
    /** 协作依赖：{@link DeleteEnvironmentCommandHandler} */
    private final DeleteEnvironmentCommandHandler deleteEnvironmentCommandHandler;

    /* ============================================================
     *  查询处理器（读操作）
     * ============================================================ */
    private final EnvironmentPageQueryHandler environmentPageQueryHandler;
    /** 协作依赖：{@link EnvironmentDetailQueryHandler} */
    private final EnvironmentDetailQueryHandler environmentDetailQueryHandler;

    /* ================================================================
     * 写操作
     * ================================================================ */

    /**
     * 创建环境
     *
     * @param command 创建环境命令
     * @return 新环境 ID
     */
    public Long create(CreateEnvironmentCommand command) {
        log.info("创建环境：envCode={}", command.get(Environment::getEnvCode));
        return createEnvironmentCommandHandler.handle(command);
    }

    /**
     * 更新环境 (编码/名称/基础 URL/描述/状态)
     *
     * @param command 更新环境命令
     */
    public void update(UpdateEnvironmentCommand command) {
        log.info("更新环境：envId={}", command.getEnvId());
        updateEnvironmentCommandHandler.handle(command);
    }

    /**
     * 删除环境 (逻辑删除)
     *
     * @param command 删除环境命令
     */
    public void delete(DeleteEnvironmentCommand command) {
        log.info("删除环境：envId={}", command.getEnvId());
        deleteEnvironmentCommandHandler.handle(command);
    }

    /* ================================================================
     * 读操作
     * ================================================================ */

    /**
     * 查询环境详情
     *
     * @param query 环境详情查询
     * @return 环境详情 VO
     */
    public EnvironmentVO getDetail(EnvironmentDetailQuery query) {
        log.info("查询环境详情：envId={}", query.getEnvId());
        return environmentDetailQueryHandler.handle(query);
    }

    /**
     * 分页查询环境
     *
     * @param query 环境分页查询
     * @return 分页环境列表
     */
    public PageResult<EnvironmentVO> page(EnvironmentPageQuery query) {
        log.info("分页查询环境：envCode={}，envName={}，status={}",
                query.getEnvCode(), query.getEnvName(), query.getStatus());
        return environmentPageQueryHandler.handle(query);
    }
}
