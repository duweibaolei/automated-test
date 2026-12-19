package com.dwl.service.system.application.handler.role;


import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.system.aggregate.Role;
import com.dwl.model.domain.system.repository.RoleRepository;
import com.dwl.service.system.application.command.role.CreateRoleCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 创建角色命令处理器
 * <p>
 * 应用层写操作处理器，负责编排领域对象完成创建角色用例
 * 流程：校验角色编码唯一 -> 聚合根工厂方法 -> 仓储保存
 * 注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
 *
 * @Author ByDWL
 */
@Schema(description = """
        创建角色命令处理器
        
        应用层写操作处理器，负责编排领域对象完成创建角色用例
        流程：校验角色编码唯一 -> 聚合根工厂方法 -> 仓储保存
        注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class CreateRoleCommandHandler {

    private final RoleRepository roleRepository;

    /**
     * 处理创建角色命令
     *
     * @param command 创建角色命令
     * @return 新角色 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long handle(CreateRoleCommand command) {
        // 1. 校验角色编码唯一
        if (roleRepository.existsByRoleCode(command.get(Role::getRoleCode))) {
            throw new BusinessException(ErrorCode.ROLE_CODE_EXISTS);
        }

        // 2. 工厂方法创建聚合根 (含初始权限分配)
        Role role = Role.create(command.get(Role::getRoleCode), command.get(Role::getRoleName),
                command.get(Role::getDescription), command.getPermissionIds());

        // 3. 仓储保存 (主表 + 权限关联)
        roleRepository.save(role);
        log.info("角色已创建：id={}，roleCode={}", role.getId(), role.getRoleCode());
        return role.getId();
    }
}
