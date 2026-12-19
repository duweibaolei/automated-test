package com.dwl.service.system.application.handler.permission;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.system.mapper.permission.PermissionMapper;
import com.dwl.model.domain.system.aggregate.Permission;
import com.dwl.service.system.application.query.permission.PermissionDetailQuery;
import com.dwl.service.system.application.vo.permission.PermissionVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 权限详情查询处理器
 * <p>
 * CQRS 读操作处理器，直接查数据库组装 VO, 不经过领域模型
 *
 * @Author ByDWL
 */
@Schema(description = """
        权限详情查询处理器
        
        CQRS 读操作处理器，直接查数据库组装 VO, 不经过领域模型
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class PermissionDetailQueryHandler {

    private final PermissionMapper permissionMapper;

    /**
     * 处理权限详情查询
     *
     * @param query 权限详情查询
     * @return 权限详情 VO
     */
    public PermissionVO handle(PermissionDetailQuery query) {
        Permission permission = permissionMapper.selectById(query.getPermissionId());
        if (Objects.isNull(permission)) {
            throw new BusinessException(ErrorCode.PERMISSION_NOT_FOUND);
        }
        return PermissionVO.from(permission);
    }
}
