package com.dwl.model.domain.system.aggregate;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.StatusAggregateRoot;
import com.dwl.common.enums.EnableStatus;
import com.dwl.model.domain.system.entity.RolePermission;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 角色聚合根
 * <p>
 * 统管理域的聚合根，封装角色的业务规则，
 * 外部只能通过 Role 聚合根操作角色及其权限关联，不能直接操作 RolePermission 实体。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_role")
@Schema(description = """
        角色聚合根
        
        统管理域的聚合根，封装角色的业务规则，
        外部只能通过 Role 聚合根操作角色及其权限关联，不能直接操作 RolePermission 实体。
        """)
public class Role extends StatusAggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 角色编码
     */
    @Schema(description = "角色编码",
            example = "ADMIN")
    private String roleCode;

    /**
     * 角色名称
     */
    @Schema(description = "角色名称",
            example = "管理员")
    private String roleName;

    /**
     * 描述
     */
    @Schema(description = "描述",
            example = "系统管理员")
    private String description;

    /**
     * 角色权限关联列表
     */
    @Schema(description = "角色权限关联列表")
    @Builder.Default
    private transient List<RolePermission> permissions = new ArrayList<>();

    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：创建角色
     *
     * @param roleCode      角色编码
     * @param roleName      角色名称
     * @param description   描述
     * @param permissionIds 初始权限 ID 列表
     * @return 新角色聚合根
     */
    public static Role create(String roleCode, String roleName, String description,
                              List<Long> permissionIds) {
        Role role = Role.builder()
                .roleCode(roleCode)
                .roleName(roleName)
                .description(description)
                .status(EnableStatus.ENABLED.getValue())
                .build();

        if (Objects.nonNull(permissionIds) && !permissionIds.isEmpty()) {
            role.assignPermissions(permissionIds);
        }
        return role;
    }

    /**
     * 更新角色信息（名称、描述）
     * 业务规则：仅更新非空字段（部分更新语义），角色编码、状态、权限各有独立业务方法
     *
     * @param roleName    角色名
     * @param description 描述
     */
    public void updateInfo(String roleName, String description) {
        if (Objects.nonNull(roleName)) {
            this.roleName = roleName;
        }
        if (Objects.nonNull(description)) {
            this.description = description;
        }
    }

    /**
     * 分配权限（先清空再分配，保证幂等）
     *
     * @param permissionIds 权限 ID 列表
     */
    public void assignPermissions(List<Long> permissionIds) {
        this.permissions.clear();
        if (Objects.nonNull(permissionIds)) {
            permissionIds.forEach(pid -> this.permissions.add(RolePermission.create(this.id, pid)));
        }
    }

    /**
     * 获取不可变的权限关联列表
     *
     * @return 不可变权限列表
     */
    public List<RolePermission> getPermissions() {
        return Collections.unmodifiableList(this.permissions);
    }

}
