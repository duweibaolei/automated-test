package com.dwl.model.domain.system.aggregate;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.StatusAggregateRoot;
import com.dwl.common.enums.EnableStatus;
import com.dwl.common.enums.system.ResourceType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 权限聚合根
 * <p>
 * 系统管理域的聚合根，封装权限（菜单、按钮、接口）的业务规则，
 * 权限采用树形结构，通过 parentId 自引用形成层级关系。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_permission")
@Schema(description = """
        权限聚合根
        
        系统管理域的聚合根，封装权限（菜单、按钮、接口）的业务规则，
        权限采用树形结构，通过 parentId 自引用形成层级关系。
        """)
public class Permission extends StatusAggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 权限编码
     */
    @Schema(description = "权限编码",
            example = "system:user:list")
    private String permissionCode;

    /**
     * 权限名称
     */
    @Schema(description = "权限名称",
            example = "用户列表")
    private String permissionName;

    /**
     * 资源类型
     */
    @Schema(description = "资源类型",
            example = "menu",
            implementation = ResourceType.class)
    private String resourceType;

    /**
     * 父权限 ID
     */
    @Schema(description = "父权限 ID",
            example = "1")
    private Long parentId;

    /**
     * 排序顺序
     */
    @Schema(description = "排序顺序",
            example = "1")
    private Integer sortOrder;

    /**
     * 子权限列表
     */
    @Schema(description = "子权限列表")
    @Builder.Default
    @Setter(AccessLevel.NONE)
    private transient List<Permission> children = new ArrayList<>();

    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：创建权限
     *
     * @param permissionCode 权限编码
     * @param permissionName 权限名称
     * @param resourceType   资源类型
     * @param parentId       父权限 ID
     * @param sortOrder      排序顺序
     * @return 新权限聚合根
     * @throws IllegalArgumentException 当资源类型不合法时
     */
    public static Permission create(String permissionCode, String permissionName,
                                    String resourceType, Long parentId, Integer sortOrder) {

        if (!ResourceType.exists(resourceType)) {
            throw new IllegalArgumentException("无效的资源类型：" + resourceType);
        }

        return Permission.builder()
                .permissionCode(permissionCode)
                .permissionName(permissionName)
                .resourceType(resourceType)
                .parentId(parentId)
                .sortOrder(sortOrder)
                .status(EnableStatus.ENABLED.getValue())
                .build();
    }

    /**
     * 添加子权限
     *
     * @param child 子权限
     */
    public void addChild(Permission child) {
        if (Objects.nonNull(child)) {
            this.children.add(child);
        }
    }

    /**
     * 判断是否为根节点
     *
     * @return 是否为根节点
     */
    public boolean isRoot() {
        return Objects.isNull(this.parentId) || this.parentId == 0L;
    }

    /**
     * 获取不可变的子权限列表
     *
     * @return 不可被子权限列表
     */
    public List<Permission> getChildren() {
        return Collections.unmodifiableList(this.children);
    }

}
