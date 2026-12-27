package com.dwl.service.system.application.service.permission;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.model.domain.system.aggregate.Permission;
import com.dwl.service.system.application.command.permission.CreatePermissionCommand;
import com.dwl.service.system.application.command.permission.DeletePermissionCommand;
import com.dwl.service.system.application.command.permission.UpdatePermissionCommand;
import com.dwl.service.system.application.handler.permission.command.CreatePermissionCommandHandler;
import com.dwl.service.system.application.handler.permission.command.DeletePermissionCommandHandler;
import com.dwl.service.system.application.handler.permission.query.PermissionDetailQueryHandler;
import com.dwl.service.system.application.handler.permission.query.PermissionTreeQueryHandler;
import com.dwl.service.system.application.handler.permission.command.UpdatePermissionCommandHandler;
import com.dwl.service.system.application.query.permission.PermissionDetailQuery;
import com.dwl.service.system.application.query.permission.PermissionTreeQuery;
import com.dwl.service.system.application.vo.permission.PermissionVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 权限应用服务
 * <p>
 * 系统管理域的应用服务入口，Controller 唯一依赖的对象
 * 负责编排 CommandHandler 和 QueryHandler 完成用例，不包含业务规则
 * 写操作走 CommandHandler, 读操作走 QueryHandler, CQRS 隔离
 *
 * @Author ByDWL
 */
@Schema(description = """
        权限应用服务
        
        系统管理域的应用服务入口，Controller 唯一依赖的对象
        负责编排 CommandHandler 和 QueryHandler 完成用例，不包含业务规则
        写操作走 CommandHandler, 读操作走 QueryHandler, CQRS 隔离
        """)
@Slf4j
@Service
@RequiredArgsConstructor
public class PermissionApplicationService implements ApplicationService {

    /* ============================================================
     *  命令处理器（写操作）
     * ============================================================ */
    private final CreatePermissionCommandHandler createPermissionCommandHandler;
    /** 协作依赖：{@link UpdatePermissionCommandHandler} */
    private final UpdatePermissionCommandHandler updatePermissionCommandHandler;
    /** 协作依赖：{@link DeletePermissionCommandHandler} */
    private final DeletePermissionCommandHandler deletePermissionCommandHandler;

    /* ============================================================
     *  查询处理器（读操作）
     * ============================================================ */
    private final PermissionTreeQueryHandler permissionTreeQueryHandler;
    /** 协作依赖：{@link PermissionDetailQueryHandler} */
    private final PermissionDetailQueryHandler permissionDetailQueryHandler;

    /* ================================================================
     * 写操作
     * ================================================================ */

    /**
     * 创建权限
     *
     * @param command 创建权限命令
     * @return 新权限 ID
     */
    public Long create(CreatePermissionCommand command) {
        log.info("创建权限：permissionCode={}", command.get(Permission::getPermissionCode));
        return createPermissionCommandHandler.handle(command);
    }

    /**
     * 更新权限 (编码/名称/父节点/资源类型/排序/状态)
     *
     * @param command 更新权限命令
     */
    public void update(UpdatePermissionCommand command) {
        log.info("更新权限：permissionId={}", command.getPermissionId());
        updatePermissionCommandHandler.handle(command);
    }

    /**
     * 删除权限 (逻辑删除)
     *
     * @param command 删除权限命令
     */
    public void delete(DeletePermissionCommand command) {
        log.info("删除权限：permissionId={}", command.getPermissionId());
        deletePermissionCommandHandler.handle(command);
    }

    /* ================================================================
     * 读操作
     * ================================================================ */

    /**
     * 查询权限详情
     *
     * @param query 权限详情查询
     * @return 权限详情 VO
     */
    public PermissionVO getDetail(PermissionDetailQuery query) {
        return permissionDetailQueryHandler.handle(query);
    }

    /**
     * 查询权限树
     *
     * @param query 权限树查询
     * @return 权限树形列表
     */
    public List<PermissionVO> tree(PermissionTreeQuery query) {
        return permissionTreeQueryHandler.handle(query);
    }
}
