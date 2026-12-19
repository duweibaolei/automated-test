package com.dwl.service.system.application.vo.permission;


import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.vo.StatusVO;
import com.dwl.model.domain.system.aggregate.Permission;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;
import java.util.List;

/**
 * 权限视图对象
 * <p>
 * 应用层出参，不暴露领域对象树形结构，包含子权限列表。
 *
 * @Author ByDWL
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@DynamicFieldSource(value = Permission.class, includeSuperclass = false,
        exclude = {"resourceType", "children"})
@Schema(description = """
        权限视图对象
        
        应用层出参，不暴露领域对象树形结构，包含子权限列表。
        """)
public class PermissionVO extends StatusVO {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 子权限列表
     */
    @Schema(description = "子权限列表")
    private List<PermissionVO> children;

    /**
     * 权限聚合根转 VO
     *
     * @param permission 权限聚合根
     * @return 权限 VO
     */
    public static PermissionVO from(Permission permission) {
        return BeanCopyUtils.copy(permission, PermissionVO.class,
                (source, target) -> target.setChildren(
                        BeanCopyUtils.copyList(source.getChildren(), PermissionVO.class)));
    }
}
