package com.dwl.service.system.application.service.permission;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.service.system.application.handler.permission.query.UserPermissionQueryHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 用户权限查询应用服务
 * <p>
 * 系统管理域用户权限读取的应用服务入口。按 用户→角色→权限 关联链
 * 装载用户拥有的权限编码，供 JWT 认证过滤器写入 SecurityContext 授权。
 *
 * @Author ByDWL
 */
@Schema(description = """
        用户权限查询应用服务
        
        系统管理域用户权限读取的应用服务入口。按 用户→角色→权限 关联链
        装载用户拥有的权限编码，供 JWT 认证过滤器写入 SecurityContext 授权。
        """)
@Slf4j
@Service
@RequiredArgsConstructor
public class UserPermissionQueryService implements ApplicationService {

    /** 协作依赖：{@link UserPermissionQueryHandler} */
    private final UserPermissionQueryHandler userPermissionQueryHandler;

    /**
     * 查询用户拥有的全部有效权限编码
     *
     * @param userId 用户 ID
     * @return 权限编码列表（去重），无权限时返回空列表
     */
    public List<String> queryPermissionCodes(Long userId) {
        return userPermissionQueryHandler.handle(userId);
    }
}
