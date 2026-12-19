package com.dwl.service.system.application.handler.permission;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.system.ResourceType;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.system.aggregate.Permission;
import com.dwl.model.domain.system.repository.PermissionRepository;
import com.dwl.service.system.application.command.permission.CreatePermissionCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 创建权限命令处理器
 * <p>
 * 应用层写操作处理器，负责编排领域对象完成创建权限用例
 * 流程：校验权限编码唯一 -> 聚合根工厂方法 -> 仓储保存
 * 注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
 *
 * @Author ByDWL
 */
@Schema(description = """
        创建权限命令处理器
        
        应用层写操作处理器，负责编排领域对象完成创建权限用例
        流程：校验权限编码唯一 -> 聚合根工厂方法 -> 仓储保存
        注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class CreatePermissionCommandHandler {

    private final PermissionRepository permissionRepository;

    /**
     * 处理创建权限命令
     *
     * @param command 创建权限命令
     * @return 新权限 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long handle(CreatePermissionCommand command) {
        // 1. 校验权限编码唯一
        if (permissionRepository.existsByPermissionCode(command.get(Permission::getPermissionCode))) {
            throw new BusinessException(ErrorCode.PERMISSION_CODE_EXISTS);
        }

        // 2. 资源类型为空时默认菜单类型
        String resourceType = StringUtils.isNotNull(command.get(Permission::getResourceType))
                ? command.get(Permission::getResourceType)
                : ResourceType.MENU.getCode();

        // 3. 工厂方法创建聚合根
        Permission permission = Permission.create(command.get(Permission::getPermissionCode),
                command.get(Permission::getPermissionName), resourceType,
                command.get(Permission::getParentId), command.get(Permission::getSortOrder));

        // 4. 仓储保存
        permissionRepository.save(permission);
        log.info("权限已创建：id={}，permissionCode={}",
                permission.getId(), permission.getPermissionCode());
        return permission.getId();
    }
}
