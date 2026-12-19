package com.dwl.service.system.application.handler.role;


import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.system.aggregate.Role;
import com.dwl.model.domain.system.repository.RoleRepository;
import com.dwl.model.domain.system.repository.UserRepository;
import com.dwl.service.system.application.command.role.DeleteRoleCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 删除角色命令处理器
 * <p>
 * 应用层写操作处理器，负责编排领域对象完成删除角色用例
 * 流程：加载聚合根 -> 校验角色未被用户引用 -> 聚合根逻辑删除 -> 仓储保存
 * 跨聚合校验 (User 聚合) 走对方仓储，同域内合法；权限关联由仓储级联清理
 *
 * @Author ByDWL
 */
@Schema(description = """
        删除角色命令处理器
        
        应用层写操作处理器，负责编排领域对象完成删除角色用例
        流程：加载聚合根 -> 校验角色未被用户引用 -> 聚合根逻辑删除 -> 仓储保存
        跨聚合校验 (User 聚合) 走对方仓储，同域内合法；权限关联由仓储级联清理
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class DeleteRoleCommandHandler {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;

    /**
     * 处理删除角色命令 (逻辑删除)
     *
     * @param command 删除角色命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(DeleteRoleCommand command) {
        // 1. 加载聚合根
        Role role = roleRepository.findById(command.getRoleId());
        if (Objects.isNull(role)) {
            throw new BusinessException(ErrorCode.ROLE_NOT_FOUND);
        }

        // 2. 校验角色未被用户引用 (跨聚合校验，走 User 仓储)
        long userCount = userRepository.countByRoleId(role.getId());
        if (userCount > 0) {
            throw new BusinessException(ErrorCode.ROLE_IN_USE);
        }

        // 3. 调用聚合根方法逻辑删除
        role.delete();

        // 4. 仓储保存 (主表逻辑删除 + 权限关联级联清理)
        roleRepository.save(role);
        log.info("角色已删除：id={}，roleCode={}", role.getId(), role.getRoleCode());
    }
}
