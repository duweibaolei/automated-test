package com.dwl.model.domain.system.entity;


import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.Entity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 角色权限关联实体
 * <p>
 * Role 聚合根内的实体，表示角色与权限的多对多关联，
 * 外部不能直接操作此实体，必须通过 Role 聚合根的方法。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_role_permission")
@Schema(description = """
        角色权限关联实体
        
        Role 聚合根内的实体，表示角色与权限的多对多关联，
        外部不能直接操作此实体，必须通过 Role 聚合根的方法。
        """)
public class RolePermission extends Entity<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 角色 ID
     */
    @Schema(description = "角色 ID",
            example = "1")
    private Long roleId;

    /**
     * 权限 ID
     */
    @Schema(description = "权限 ID",
            example = "1")
    private Long permissionId;

    /**
     * 工厂方法：创建角色权限关联
     *
     * @param roleId       角色 ID
     * @param permissionId 权限 ID
     * @return 新角色权限关联
     */
    public static RolePermission create(Long roleId, Long permissionId) {
        return RolePermission.builder()
                .roleId(roleId)
                .permissionId(permissionId)
                .build();
    }
}
