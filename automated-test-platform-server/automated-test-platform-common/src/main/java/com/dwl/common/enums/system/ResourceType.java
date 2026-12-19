package com.dwl.common.enums.system;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 资源类型枚举
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = "资源类型枚举")
public enum ResourceType implements CodedEnum {


    /**
     * 菜单权限
     */
    MENU("menu", "菜单权限"),

    /**
     * 按钮权限
     */
    BUTTON("button", "按钮权限"),

    /**
     * 接口权限
     */
    API("api", "接口权限"),

    /**
     * 用户资源
     */
    USER("user", "用户资源"),

    /**
     * 角色资源
     */
    ROLE("role", "角色资源"),

    /**
     * 权限资源
     */
    PERMISSION("permission", "权限资源"),

    /**
     * 环境资源
     */
    ENVIRONMENT("environment", "环境资源"),

    /**
     * 凭据资源
     */
    CREDENTIAL("credential", "凭据资源"),

    /**
     * 字典类型
     */
    DICT_TYPE("dict_type", "字典类型"),

    /**
     * 字典数据
     */
    DICT_DATA("dict_data", "字典数据"),

    /**
     * Git 仓库
     */
    GIT_REPOSITORY("git_repository", "Git 仓库"),

    /**
     * 执行节点
     */
    EXEC_NODE("exec_node", "执行节点");

    /**
     * 类型编码
     */
    private final String code;

    /**
     * 描述
     */
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 编码
     * @return ResourceType 枚举，若未找到则为 null
     */
    public static ResourceType fromCode(String code) {
        return CodedEnum.fromCode(ResourceType.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(ResourceType.class, code);
    }

}
