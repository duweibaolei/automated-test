package com.dwl.service.system.application.vo.role;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.vo.StatusVO;
import com.dwl.model.domain.system.aggregate.Role;
import com.dwl.service.system.application.vo.permission.PermissionVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;
import java.util.List;


/**
 * 角色视图对象
 * <p>
 * 应用层出参，不暴露领域对象包含角色基本信息和权限列表。
 *
 * @Author ByDWL
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@DynamicFieldSource(value = Role.class, includeSuperclass = false,
        exclude = "permissions")
@Schema(description = """
        角色视图对象
        
        应用层出参，不暴露领域对象包含角色基本信息和权限列表。
        """)
public class RoleVO extends StatusVO {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 权限列表
     */
    @Schema(description = "权限列表")
    private List<PermissionVO> permissions;

    /**
     * 角色聚合根转 VO
     *
     * @param role 角色聚合根
     * @return 角色 VO
     */
    public static RoleVO from(Role role) {
        return BeanCopyUtils.copy(role, RoleVO.class,
                (source, target) -> target.setPermissions(null));
    }
}
