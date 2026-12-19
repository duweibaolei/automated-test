package com.dwl.service.system.application.handler.permission;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.system.aggregate.Permission;
import com.dwl.model.domain.system.repository.PermissionRepository;
import com.dwl.service.system.application.command.permission.UpdatePermissionCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 更新权限命令处理器
 * <p>
 * 应用层写操作处理器，负责编排领域对象完成更新权限用例 (信息 + 状态)
 * 流程：加载聚合根 -> 编码变更时判重并更新 -> 更新其它信息 -> enable()/disable() -> 仓储保存
 * 注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
 *
 * @Author ByDWL
 */
@Schema(description = """
        更新权限命令处理器
        
        应用层写操作处理器，负责编排领域对象完成更新权限用例 (信息 + 状态)
        流程：加载聚合根 -> 编码变更时判重并更新 -> 更新其它信息 -> enable()/disable() -> 仓储保存
        注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class UpdatePermissionCommandHandler {

    private final PermissionRepository permissionRepository;

    /**
     * 处理更新权限命令
     *
     * @param command 更新权限命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(UpdatePermissionCommand command) {
        // 1. 加载聚合根
        Permission permission = permissionRepository.findById(command.getPermissionId());
        if (Objects.isNull(permission)) {
            throw new BusinessException(ErrorCode.PERMISSION_NOT_FOUND);
        }

        // 2. 权限编码变更时判重并更新
        if (StringUtils.isNotNull(command.get(Permission::getPermissionCode))
                && !command.get(Permission::getPermissionCode).equals(permission.getPermissionCode())) {
            if (permissionRepository.existsByPermissionCode(command.get(Permission::getPermissionCode))) {
                throw new BusinessException(ErrorCode.PERMISSION_CODE_EXISTS);
            }
            permission.setPermissionCode(command.get(Permission::getPermissionCode));
        }

        // 3. 更新非空字段 (部分更新语义)
        if (StringUtils.isNotNull(command.get(Permission::getPermissionName))) {
            permission.setPermissionName(command.get(Permission::getPermissionName));
        }
        if (Objects.nonNull(command.get(Permission::getParentId))) {
            permission.setParentId(command.get(Permission::getParentId));
        }
        if (StringUtils.isNotNull(command.get(Permission::getResourceType))) {
            permission.setResourceType(command.get(Permission::getResourceType));
        }
        if (Objects.nonNull(command.get(Permission::getSortOrder))) {
            permission.setSortOrder(command.get(Permission::getSortOrder));
        }

        // 4. 调用聚合根方法变更状态 (规则与幂等由聚合根保证)
        permission.changeStatus(command.get(Permission::getStatus));

        // 5. 仓储保存聚合根
        permissionRepository.save(permission);
        log.info("权限已更新：id={}，permissionCode={}，status={}",
                permission.getId(), permission.getPermissionCode(), permission.getStatus());
    }
}
