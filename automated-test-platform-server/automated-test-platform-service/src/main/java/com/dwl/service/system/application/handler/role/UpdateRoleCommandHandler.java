package com.dwl.service.system.application.handler.role;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.system.aggregate.Role;
import com.dwl.model.domain.system.repository.RoleRepository;
import com.dwl.service.system.application.command.role.UpdateRoleCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 更新角色命令处理器
 * <p>
 * 应用层写操作处理器，负责编排领域对象完成更新角色用例 (信息 + 状态 + 权限)
 * 流程：加载聚合根 -> 调用聚合根 updateInfo()/enable()/disable()/assignPermissions() -> 仓储保存
 * 注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
 *
 * @Author ByDWL
 */
@Schema(description = """
        更新角色命令处理器
        
        应用层写操作处理器，负责编排领域对象完成更新角色用例 (信息 + 状态 + 权限)
        流程：加载聚合根 -> 调用聚合根 updateInfo()/enable()/disable()/assignPermissions() -> 仓储保存
        注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class UpdateRoleCommandHandler {

    private final RoleRepository roleRepository;

    /**
     * 处理更新角色命令
     *
     * @param command 更新角色命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(UpdateRoleCommand command) {
        // 1. 加载聚合根
        Role role = roleRepository.findById(command.getRoleId());
        if (Objects.isNull(role)) {
            throw new BusinessException(ErrorCode.ROLE_NOT_FOUND);
        }

        // 2. 调用聚合根方法更新信息 (业务规则：仅更新非空字段)
        role.updateInfo(command.get(Role::getRoleName), command.get(Role::getDescription));

        // 3. 调用聚合根方法变更状态 (规则与幂等由聚合根保证)
        role.changeStatus(command.get(Role::getStatus));

        // 4. 整体覆盖权限关联 (业务规则：先清空再分配，幂等)
        if (Objects.nonNull(command.getPermissionIds())) {
            role.assignPermissions(command.getPermissionIds());
        }

        // 5. 仓储保存聚合根
        roleRepository.save(role);
        log.info("角色已更新：id={}，roleCode={}，status={}",
                role.getId(), role.getRoleCode(), role.getStatus());
    }
}
