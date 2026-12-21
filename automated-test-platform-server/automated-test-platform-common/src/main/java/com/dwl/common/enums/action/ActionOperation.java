package com.dwl.common.enums.action;

import com.dwl.common.enums.base.CodedEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 接口动作操作枚举
 * <p>
 * 统一维护统一动作协议中的通用操作编码与业务含义，枚举直接持有编码值，
 * 作为动作操作编码的唯一权威入口。
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = """
        接口动作操作枚举
        
        统一维护统一动作协议中的通用操作编码与业务含义，枚举直接持有编码值，
        作为动作操作编码的唯一权威入口。
        """)
public enum ActionOperation implements CodedEnum {

    /**
     * 列表查询操作
     */
    LIST("list", "列表查询操作"),
    /**
     * 新增操作
     */
    CREATE("create", "新增操作"),
    /**
     * 更新操作
     */
    UPDATE("update", "更新操作"),
    /**
     * 删除操作
     */
    DELETE("delete", "删除操作"),
    /**
     * 分页查询目标
     */
    PAGE("page", "分页查询目标"),
    /**
     * 详情查询目标
     */
    DETAIL("detail", "详情查询目标"),
    /**
     * 树形查询目标
     */
    TREE("tree", "树形查询目标"),
    /**
     * 重置密码操作
     */
    RESET_PASSWORD("reset_password", "重置密码操作"),
    /**
     * 新增字典数据操作
     */
    ADD_DATA("add_data", "新增字典数据操作"),
    /**
     * 删除字典数据操作
     */
    DELETE_DATA("delete_data", "删除字典数据操作"),
    /**
     * 同步分支操作
     */
    SYNC_BRANCHES("sync_branches", "同步分支操作"),
    /**
     * 步骤排序操作
     */
    REORDER("reorder", "步骤排序操作"),
    /**
     * 状态流转操作
     */
    TRANSITION("transition", "状态流转操作"),
    /**
     * 启停切换操作
     */
    TOGGLE_ENABLED("toggleEnabled", "启停切换操作"),
    /**
     * 启用操作
     */
    ENABLE("enable", "启用操作"),
    /**
     * 停用操作
     */
    DISABLE("disable", "停用操作"),
    /**
     * 取消操作
     */
    CANCEL("cancel", "取消操作"),
    /**
     * 暂停操作
     */
    PAUSE("pause", "暂停操作"),
    /**
     * 恢复操作
     */
    RESUME("resume", "恢复操作"),
    /**
     * 批量绑定操作
     */
    BATCH_BIND("batch_bind", "批量绑定操作"),
    /**
     * 绑定操作
     */
    BIND("bind", "绑定操作"),
    /**
     * 解绑操作
     */
    UNBIND("unbind", "解绑操作"),
    /**
     * 清空关联操作
     */
    CLEAR("clear", "清空关联操作");

    /**
     * 操作编码
     */
    @Schema(description = "操作编码")
    private final String code;

    /**
     * 操作描述
     */
    @Schema(description = "操作描述")
    private final String description;

    /**
     * 根据编码获取枚举
     *
     * @param code 操作编码
     * @return 匹配的枚举，未找到则为 null
     */
    public static ActionOperation fromCode(String code) {
        return CodedEnum.fromCode(ActionOperation.class, code);
    }

    /**
     * 检查编码是否存在
     *
     * @param code 操作编码
     * @return 是否存在
     */
    public static boolean exists(String code) {
        return CodedEnum.exists(ActionOperation.class, code);
    }
}
