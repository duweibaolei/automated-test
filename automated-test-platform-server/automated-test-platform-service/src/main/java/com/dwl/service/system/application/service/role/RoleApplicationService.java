package com.dwl.service.system.application.service.role;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.model.domain.system.aggregate.Role;
import com.dwl.service.system.application.command.role.CreateRoleCommand;
import com.dwl.service.system.application.command.role.DeleteRoleCommand;
import com.dwl.service.system.application.command.role.UpdateRoleCommand;
import com.dwl.service.system.application.handler.role.command.CreateRoleCommandHandler;
import com.dwl.service.system.application.handler.role.command.DeleteRoleCommandHandler;
import com.dwl.service.system.application.handler.role.query.RoleDetailQueryHandler;
import com.dwl.service.system.application.handler.role.query.RoleListQueryHandler;
import com.dwl.service.system.application.handler.role.command.UpdateRoleCommandHandler;
import com.dwl.service.system.application.query.role.RoleDetailQuery;
import com.dwl.service.system.application.vo.role.RoleVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 角色应用服务
 * <p>
 * 系统管理域的应用服务入口，Controller 唯一依赖的对象
 * 负责编排 CommandHandler 和 QueryHandler 完成用例，不包含业务规则
 * 写操作走 CommandHandler, 读操作走 QueryHandler, CQRS 隔离
 *
 * @Author ByDWL
 */
@Schema(description = """
        角色应用服务
        
        系统管理域的应用服务入口，Controller 唯一依赖的对象
        负责编排 CommandHandler 和 QueryHandler 完成用例，不包含业务规则
        写操作走 CommandHandler, 读操作走 QueryHandler, CQRS 隔离
        """)
@Slf4j
@Service
@RequiredArgsConstructor
public class RoleApplicationService implements ApplicationService {

    /* ============================================================
     *  命令处理器（写操作）
     * ============================================================ */
    private final CreateRoleCommandHandler createRoleCommandHandler;
    /** 协作依赖：{@link UpdateRoleCommandHandler} */
    private final UpdateRoleCommandHandler updateRoleCommandHandler;
    /** 协作依赖：{@link DeleteRoleCommandHandler} */
    private final DeleteRoleCommandHandler deleteRoleCommandHandler;

    /* ============================================================
     *  查询处理器（读操作）
     * ============================================================ */
    private final RoleListQueryHandler roleListQueryHandler;
    /** 协作依赖：{@link RoleDetailQueryHandler} */
    private final RoleDetailQueryHandler roleDetailQueryHandler;

    /* ================================================================
     * 写操作
     * ================================================================ */

    /**
     * 创建角色
     *
     * @param command 创建角色命令
     * @return 新角色 ID
     */
    public Long createRole(CreateRoleCommand command) {
        log.info("创建角色：roleCode={}", command.get(Role::getRoleCode));
        return createRoleCommandHandler.handle(command);
    }

    /**
     * 更新角色 (名称/描述/状态/权限)
     *
     * @param command 更新角色命令
     */
    public void updateRole(UpdateRoleCommand command) {
        log.info("更新角色：roleId={}", command.getRoleId());
        updateRoleCommandHandler.handle(command);
    }

    /**
     * 删除角色 (逻辑删除)
     *
     * @param command 删除角色命令
     */
    public void deleteRole(DeleteRoleCommand command) {
        log.info("删除角色：roleId={}", command.getRoleId());
        deleteRoleCommandHandler.handle(command);
    }

    /* ================================================================
     * 读操作
     * ================================================================ */

    /**
     * 查询角色列表
     *
     * @return 角色列表
     */
    public List<RoleVO> listRoles() {
        return roleListQueryHandler.handle();
    }

    /**
     * 查询角色详情 (含权限列表)
     *
     * @param query 角色详情查询
     * @return 角色详情 VO
     */
    public RoleVO getRoleDetail(RoleDetailQuery query) {
        return roleDetailQueryHandler.handle(query);
    }
}
