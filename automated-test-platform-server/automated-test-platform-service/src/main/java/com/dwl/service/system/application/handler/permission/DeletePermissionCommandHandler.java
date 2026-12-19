package com.dwl.service.system.application.handler.permission;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.system.aggregate.Permission;
import com.dwl.model.domain.system.repository.PermissionRepository;
import com.dwl.service.system.application.command.permission.DeletePermissionCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 删除权限命令处理器
 * <p>
 * 应用层写操作处理器，负责编排领域对象完成删除权限用例
 * 流程：加载聚合根 -> 校验无子权限 -> 聚合根逻辑删除 -> 仓储保存
 * 角色权限关联由仓储级联清理
 *
 * @Author ByDWL
 */
@Schema(description = """
        删除权限命令处理器
        
        应用层写操作处理器，负责编排领域对象完成删除权限用例
        流程：加载聚合根 -> 校验无子权限 -> 聚合根逻辑删除 -> 仓储保存
        角色权限关联由仓储级联清理
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class DeletePermissionCommandHandler {

    private final PermissionRepository permissionRepository;

    /**
     * 处理删除权限命令 (逻辑删除)
     *
     * @param command 删除权限命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(DeletePermissionCommand command) {
        // 1. 加载聚合根
        Permission permission = permissionRepository.findById(command.getPermissionId());
        if (Objects.isNull(permission)) {
            throw new BusinessException(ErrorCode.PERMISSION_NOT_FOUND);
        }

        // 2. 校验是否存在子权限
        if (permissionRepository.existsByParentId(permission.getId())) {
            throw new BusinessException(ErrorCode.CONFLICT, "存在子权限，无法删除");
        }

        // 3. 调用聚合根方法逻辑删除
        permission.delete();

        // 4. 仓储保存 (主表逻辑删除)
        permissionRepository.save(permission);
        log.info("权限已删除：id={}，permissionCode={}",
                permission.getId(), permission.getPermissionCode());
    }
}
